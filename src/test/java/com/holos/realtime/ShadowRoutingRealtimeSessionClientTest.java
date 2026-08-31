package com.holos.realtime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.holos.config.AgentProperties;
import com.holos.conversation.TurnCoordinator;
import com.holos.domain.CallSession;
import com.holos.events.OutboxEventRepository;
import com.holos.observability.OperationalMetrics;
import com.holos.service.CustomerAuthService;
import com.holos.service.WorkflowToolRouter;
import com.holos.tenant.market.TenantMarketProfileProperties;
import com.holos.tenant.market.TenantMarketProfileProvider;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * The candidate provider here is real {@code media-runtime}, deliberately pointed at a port nothing
 * is listening on, rather than a fake — this is the same real, unreachable-connection failure path
 * a misconfigured or briefly-down candidate would hit in production, and it is exactly the case the
 * class's own javadoc explains it does not try to paper over.
 */
class ShadowRoutingRealtimeSessionClientTest {

    private static final String OPTED_IN_TENANT = "torrent-power";
    private static final String OTHER_TENANT = "metro-power";

    private SimpleMeterRegistry meterRegistry;
    private OperationalMetrics operationalMetrics;
    private final List<ShadowRoutingRealtimeSessionClient> createdClients = new ArrayList<>();

    @BeforeEach
    void setUp() {
        meterRegistry = new SimpleMeterRegistry();
        operationalMetrics = new OperationalMetrics(meterRegistry, mock(OutboxEventRepository.class),
                mock(com.holos.status.SystemIncidentRepository.class), new AgentProperties());
    }

    @AfterEach
    void tearDown() {
        // Each client owns a real gRPC channel (the candidate targets a real, if unreachable,
        // address) — leaving it open orphans the channel rather than just leaking test memory.
        createdClients.forEach(ShadowRoutingRealtimeSessionClient::close);
        createdClients.clear();
    }

    @Test
    void anOptedInTenantIsRoutedToTheCandidateProvider() {
        ShadowRoutingRealtimeSessionClient client = client(Set.of(OPTED_IN_TENANT));
        CallSession session = new CallSession("call-1", "+15551234567", OPTED_IN_TENANT);

        client.startSession(session, "instructions");

        assertThat(counterValue("bank_voice_agent_shadow_run_selection_total", "provider", "media-runtime"))
                .isEqualTo(1.0);
    }

    @Test
    void aTenantNotOnTheAllowlistIsRoutedToTheFallbackProvider() {
        ShadowRoutingRealtimeSessionClient client = client(Set.of(OPTED_IN_TENANT));
        CallSession session = new CallSession("call-2", "+15551234567", OTHER_TENANT);

        client.startSession(session, "instructions");

        assertThat(counterValue("bank_voice_agent_shadow_run_selection_total", "provider", "mock")).isEqualTo(1.0);
    }

    @Test
    void anEmptyAllowlistRoutesEveryTenantToTheFallback() {
        ShadowRoutingRealtimeSessionClient client = client(Set.of());
        CallSession session = new CallSession("call-3", "+15551234567", OPTED_IN_TENANT);

        client.startSession(session, "instructions");

        assertThat(counterValue("bank_voice_agent_shadow_run_selection_total", "provider", "mock")).isEqualTo(1.0);
        assertThat(counterValue("bank_voice_agent_shadow_run_selection_total", "provider", "media-runtime"))
                .isEqualTo(0.0);
    }

    @Test
    void aCandidateConnectionFailureIsVisibleAsAnErrorEventAndCountedSeparately() throws Exception {
        // startSession before bindOutput, matching the real call order: BankingVoiceAgentService
        // calls RealtimeSessionClient.startSession, and only afterward does BankMediaStreamHandler
        // bind the output sink — see startSessionIfNeeded in that class. MediaRuntimeRealtimeSessionClient
        // now starts sessions on gRPC's async stub specifically so this order is safe: the
        // connection-refused failure arrives on a background gRPC thread, genuinely after this
        // method call returns, not before it.
        ShadowRoutingRealtimeSessionClient client = client(Set.of(OPTED_IN_TENANT));
        CallSession session = new CallSession("call-4", "+15551234567", OPTED_IN_TENANT);
        client.startSession(session, "instructions");

        var received = new java.util.concurrent.CopyOnWriteArrayList<RealtimeOutputEvent>();
        var errorArrived = new java.util.concurrent.CountDownLatch(1);
        client.bindOutput(session.getSessionId(), event -> {
            received.add(event);
            if ("error".equals(event.type())) {
                errorArrived.countDown();
            }
        });

        assertThat(errorArrived.await(5, java.util.concurrent.TimeUnit.SECONDS)).isTrue();
        assertThat(counterValue("bank_voice_agent_shadow_run_candidate_errors_total", "tenant", OPTED_IN_TENANT))
                .isEqualTo(1.0);
    }

    @Test
    void endingASessionRoutesToWhicheverDelegateActuallyServedIt() {
        ShadowRoutingRealtimeSessionClient client = client(Set.of(OTHER_TENANT));
        CallSession session = new CallSession("call-5", "+15551234567", OTHER_TENANT);
        client.startSession(session, "instructions");

        // Must not throw: the fallback (mock) delegate must be the one actually asked to end.
        client.endSession(session);
    }

    private ShadowRoutingRealtimeSessionClient client(Set<String> allowlist) {
        AgentProperties properties = new AgentProperties();
        properties.getRealtime().setMediaRuntimeHost("127.0.0.1");
        properties.getRealtime().setMediaRuntimePort(50099); // deliberately nothing listening here

        ShadowRunProperties shadowRunProperties = new ShadowRunProperties();
        shadowRunProperties.setCandidateProvider("media-runtime");
        shadowRunProperties.setFallbackProvider("mock");
        shadowRunProperties.setTenantAllowlist(allowlist);

        ShadowRoutingRealtimeSessionClient client = new ShadowRoutingRealtimeSessionClient(
                properties,
                shadowRunProperties,
                new ObjectMapper(),
                mock(WorkflowToolRouter.class),
                mock(CustomerAuthService.class),
                operationalMetrics,
                new TurnCoordinator(properties),
                new MarketSttTtsProviderSelector(new TenantMarketProfileProvider(new TenantMarketProfileProperties()))
        );
        createdClients.add(client);
        return client;
    }

    private double counterValue(String name, String tagKey, String tagValue) {
        var counter = meterRegistry.find(name).tag(tagKey, tagValue).counter();
        return counter == null ? 0.0 : counter.count();
    }
}

package com.holos.realtime;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.holos.config.AgentProperties;
import com.holos.conversation.TurnCoordinator;
import com.holos.domain.CallSession;
import com.holos.observability.OperationalMetrics;
import com.holos.service.CustomerAuthService;
import com.holos.service.WorkflowToolRouter;
import jakarta.annotation.PreDestroy;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * Routes each session to exactly one of two concrete providers, per tenant, so a new provider can
 * be tried against real traffic without every tenant being affected by it. Selected with
 * {@code agent.realtime.provider=shadow}; {@code mock}, {@code openai}, and {@code media-runtime}
 * remain available as direct, unwrapped choices and are unaffected by this class existing.
 *
 * <p><b>What this deliberately does not do: silently swap providers mid-session.</b>
 * {@link MediaRuntimeRealtimeSessionClient#startSession} — like {@link OpenAiRealtimeSessionClient}
 * before it — does not throw on a connection failure; it reports one asynchronously as an
 * {@code "error"} {@link RealtimeOutputEvent}, the same way any other provider failure already
 * surfaces. There is therefore no reliable synchronous signal a wrapper could catch to fall back
 * onto the other provider mid-call, and attempting to fake one by racing a timeout would risk the
 * worse failure mode: silently downgrading a live call mid-stream, possibly after audio has already
 * started, in a way nothing downstream expects. A shadow-run's job is to surface problems for
 * review, not to paper over them — so a candidate failure is left visible exactly as it already
 * would be, and counted (see {@link OperationalMetrics#recordShadowRunCandidateError}) rather than
 * hidden. The fallback this class provides is coarser and safer: every tenant not explicitly opted
 * in never touches the candidate at all.
 */
@Component
@EnableConfigurationProperties(ShadowRunProperties.class)
@ConditionalOnProperty(name = "agent.realtime.provider", havingValue = "shadow")
public class ShadowRoutingRealtimeSessionClient implements RealtimeSessionClient {

    private static final Logger log = LoggerFactory.getLogger(ShadowRoutingRealtimeSessionClient.class);

    private final ShadowRunProperties shadowRunProperties;
    private final OperationalMetrics operationalMetrics;
    private final RealtimeSessionClient candidateDelegate;
    private final RealtimeSessionClient fallbackDelegate;
    private final Map<String, SessionRoute> routeBySession = new ConcurrentHashMap<>();

    public ShadowRoutingRealtimeSessionClient(
            AgentProperties properties,
            ShadowRunProperties shadowRunProperties,
            ObjectMapper objectMapper,
            WorkflowToolRouter workflowToolRouter,
            CustomerAuthService customerAuthService,
            OperationalMetrics operationalMetrics,
            TurnCoordinator turnCoordinator,
            MarketSttTtsProviderSelector providerSelector
    ) {
        this.shadowRunProperties = shadowRunProperties;
        this.operationalMetrics = operationalMetrics;
        this.candidateDelegate = buildDelegate(
                shadowRunProperties.getCandidateProvider(), properties, objectMapper,
                workflowToolRouter, customerAuthService, operationalMetrics, turnCoordinator, providerSelector);
        this.fallbackDelegate = buildDelegate(
                shadowRunProperties.getFallbackProvider(), properties, objectMapper,
                workflowToolRouter, customerAuthService, operationalMetrics, turnCoordinator, providerSelector);
    }

    @Override
    public void startSession(CallSession session, String systemInstructions) {
        boolean optedIn = shadowRunProperties.isOptedIn(session.getTenantId());
        RealtimeSessionClient selected = optedIn ? candidateDelegate : fallbackDelegate;
        routeBySession.put(session.getSessionId(), new SessionRoute(selected, session.getTenantId(), optedIn));

        String selectedProviderName = optedIn
                ? shadowRunProperties.getCandidateProvider()
                : shadowRunProperties.getFallbackProvider();
        if (operationalMetrics != null) {
            operationalMetrics.recordShadowRunSelection(session.getTenantId(), selectedProviderName);
        }
        log.info("Shadow-run routed session={} tenantId={} to provider={} (optedIn={})",
                session.getSessionId(), session.getTenantId(), selectedProviderName, optedIn);

        selected.startSession(session, systemInstructions);
    }

    @Override
    public void sendAgentText(CallSession session, String text) {
        routeFor(session.getSessionId()).delegate.sendAgentText(session, text);
    }

    @Override
    public void sendAudio(String sessionId, String base64Audio) {
        routeFor(sessionId).delegate.sendAudio(sessionId, base64Audio);
    }

    @Override
    public void bindOutput(String sessionId, Consumer<RealtimeOutputEvent> outputSink) {
        SessionRoute route = routeFor(sessionId);
        route.delegate.bindOutput(sessionId, event -> {
            if (route.onCandidate && "error".equals(event.type()) && operationalMetrics != null) {
                operationalMetrics.recordShadowRunCandidateError(route.tenantId);
            }
            outputSink.accept(event);
        });
    }

    @Override
    public void unbindOutput(String sessionId) {
        SessionRoute route = routeBySession.get(sessionId);
        if (route != null) {
            route.delegate.unbindOutput(sessionId);
        }
    }

    @Override
    public void endSession(CallSession session) {
        SessionRoute route = routeBySession.remove(session.getSessionId());
        if (route != null) {
            route.delegate.endSession(session);
        }
    }

    /** Closes both delegates this class owns — it constructed them, so it is responsible for them. */
    @PreDestroy
    public void close() {
        candidateDelegate.close();
        fallbackDelegate.close();
    }

    private SessionRoute routeFor(String sessionId) {
        SessionRoute route = routeBySession.get(sessionId);
        if (route == null) {
            // startSession is always the first call in this class's own contract; a session that
            // somehow bypassed it degrades onto the fallback rather than throwing, consistent with
            // how audio/text calls elsewhere in this codebase degrade rather than break a call.
            log.warn("No shadow-run selection recorded for session={}; defaulting to fallback provider", sessionId);
            return new SessionRoute(fallbackDelegate, null, false);
        }
        return route;
    }

    private RealtimeSessionClient buildDelegate(
            String providerName,
            AgentProperties properties,
            ObjectMapper objectMapper,
            WorkflowToolRouter workflowToolRouter,
            CustomerAuthService customerAuthService,
            OperationalMetrics operationalMetrics,
            TurnCoordinator turnCoordinator,
            MarketSttTtsProviderSelector providerSelector
    ) {
        return switch (providerName == null ? "" : providerName.trim().toLowerCase(Locale.ROOT)) {
            case "media-runtime" -> new MediaRuntimeRealtimeSessionClient(properties, turnCoordinator, providerSelector);
            case "openai" -> new OpenAiRealtimeSessionClient(
                    properties, objectMapper, workflowToolRouter, customerAuthService,
                    operationalMetrics, turnCoordinator);
            case "mock" -> new MockRealtimeSessionClient(operationalMetrics);
            default -> throw new IllegalStateException(
                    "Unknown agent.realtime.shadow-run provider '" + providerName
                            + "'. Expected one of: mock, openai, media-runtime.");
        };
    }

    private record SessionRoute(RealtimeSessionClient delegate, String tenantId, boolean onCandidate) {
    }
}

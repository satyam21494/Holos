package com.holos.telephony.routing;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.holos.events.EventPublisher;
import com.holos.provider.telephony.TelephonyCredentialProvider;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class TelephonyRoutingServiceTest {

    private static final String TENANT = "tenant-routing";

    @Mock private TelephonyRouteRepository routeRepository;
    @Mock private TelephonyRouteHealthRepository healthRepository;
    @Mock private TelephonyCallerIdentityRepository identityRepository;
    @Mock private TelephonyGeoPolicyRepository geoPolicyRepository;
    @Mock private TelephonyRouteDecisionRepository decisionRepository;
    @Mock private EventPublisher eventPublisher;

    private TelephonyRoutingService service;

    @BeforeEach
    void setUp() {
        service = new TelephonyRoutingService(
                routeRepository, healthRepository, identityRepository, geoPolicyRepository,
                decisionRepository, eventPublisher);
        when(decisionRepository.save(any(TelephonyRouteDecision.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
        when(geoPolicyRepository.findByTenantIdOrderByDirectionAscCountryIsoAscRegionAsc(TENANT))
                .thenReturn(List.of());
    }

    @Test
    void selectsTheBestHealthyCarrierRouteUsingLatestQuality() {
        TelephonyRoute slow = route("slow", TelephonyCredentialProvider.PLIVO, 0, 250, 30, 3.8);
        TelephonyRoute fast = route("fast", TelephonyCredentialProvider.TWILIO, 5, 60, 5, 4.6);
        when(routeRepository.findByTenantIdOrderByPriorityAscCreatedAtAsc(TENANT)).thenReturn(List.of(slow, fast));
        when(healthRepository.findTopByTenantIdAndRouteIdOrderByMeasuredAtDesc(TENANT, "slow"))
                .thenReturn(Optional.of(new TelephonyRouteHealthSample(TENANT, "slow", 250, 30, 3.8, 2, "cdr", null)));
        when(healthRepository.findTopByTenantIdAndRouteIdOrderByMeasuredAtDesc(TENANT, "fast"))
                .thenReturn(Optional.of(new TelephonyRouteHealthSample(TENANT, "fast", 60, 5, 4.6, 0.2, "cdr", null)));

        TelephonyRoutingDecisionResponse response = service.evaluate(TENANT, request("US", RiskSignals.clean()));

        assertThat(response.status()).isEqualTo(TelephonyRouteDecisionStatus.ALLOWED);
        assertThat(response.selectedRouteId()).isEqualTo("fast");
        assertThat(response.provider()).isEqualTo(TelephonyCredentialProvider.TWILIO);
        assertThat(response.routeQualityScore()).isGreaterThan(80);
    }

    @Test
    void blocksAConfiguredGeoDestinationBeforeRouteSelection() {
        when(geoPolicyRepository.findByTenantIdOrderByDirectionAscCountryIsoAscRegionAsc(TENANT))
                .thenReturn(List.of(new TelephonyGeoPolicy(TENANT, TelephonyRouteDirection.OUTBOUND,
                        "US", null, TelephonyRouteAction.BLOCK, 80, null)));

        TelephonyRoutingDecisionResponse response = service.evaluate(TENANT, request("US", RiskSignals.clean()));

        assertThat(response.status()).isEqualTo(TelephonyRouteDecisionStatus.BLOCKED);
        assertThat(response.reason()).contains("geo permissions");
        assertThat(response.selectedRouteId()).isNull();
        verify(decisionRepository).save(any(TelephonyRouteDecision.class));
    }

    @Test
    void reviewsSuspiciousTrafficAndNeverSelectsACarrier() {
        TelephonyRoutingDecisionResponse response = service.evaluate(TENANT, request("IN",
                new RiskSignals(25, 8, true, false, false, true)));

        assertThat(response.status()).isEqualTo(TelephonyRouteDecisionStatus.REVIEW);
        assertThat(response.riskScore()).isEqualTo(100);
        assertThat(response.selectedRouteId()).isNull();
    }

    @Test
    void requiresProviderVerifiedStirIdentityForUsCalls() {
        TelephonyCallerIdentity identity = new TelephonyCallerIdentity(TENANT, TelephonyCredentialProvider.PLIVO,
                "+14155550100", "US", "Holos", "Holos");
        when(identityRepository.findByTenantIdAndIdentityId(TENANT, identity.getIdentityId()))
                .thenReturn(Optional.of(identity));

        EvaluateTelephonyRouteRequest request = new EvaluateTelephonyRouteRequest(
                "+14155550199", "US", null, null, identity.getIdentityId(), "call-1", RiskSignals.clean());
        TelephonyRoutingDecisionResponse response = service.evaluate(TENANT, request);

        assertThat(response.status()).isEqualTo(TelephonyRouteDecisionStatus.BLOCKED);
        assertThat(response.reason()).contains("provider-verified");
    }

    private TelephonyRoute route(String id, TelephonyCredentialProvider provider, int priority,
                                 Integer maxLatency, Integer maxJitter, Double minMos) {
        TelephonyRoute route = new TelephonyRoute(TENANT, provider, id, "US", null,
                id + " carrier", "trunk-" + id, priority, maxLatency, maxJitter, minMos);
        try {
            var field = TelephonyRoute.class.getDeclaredField("routeId");
            field.setAccessible(true);
            field.set(route, id);
        } catch (ReflectiveOperationException exception) {
            throw new AssertionError(exception);
        }
        return route;
    }

    private EvaluateTelephonyRouteRequest request(String countryIso, RiskSignals signals) {
        return new EvaluateTelephonyRouteRequest("+14155550199", countryIso, null, null, null, "req-1", signals);
    }
}

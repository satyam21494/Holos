package com.holos.telephony.routing;

import com.holos.events.DomainEvent;
import com.holos.events.EventPublisher;
import com.holos.provider.telephony.TelephonyCredentialProvider;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Tenant-scoped call admission and carrier selection.
 *
 * <p>This is intentionally provider-neutral. Providers still own carrier interconnect, STIR/SHAKEN
 * signing, CNAM registration, and their own fraud controls; Holos records those provider results,
 * applies the tenant's policy before a call is admitted, and leaves an explainable decision trail.
 */
@Service
public class TelephonyRoutingService {

    private static final int DEFAULT_RISK_THRESHOLD = 80;

    private final TelephonyRouteRepository routeRepository;
    private final TelephonyRouteHealthRepository healthRepository;
    private final TelephonyCallerIdentityRepository identityRepository;
    private final TelephonyGeoPolicyRepository geoPolicyRepository;
    private final TelephonyRouteDecisionRepository decisionRepository;
    private final EventPublisher eventPublisher;

    public TelephonyRoutingService(
            TelephonyRouteRepository routeRepository,
            TelephonyRouteHealthRepository healthRepository,
            TelephonyCallerIdentityRepository identityRepository,
            TelephonyGeoPolicyRepository geoPolicyRepository,
            TelephonyRouteDecisionRepository decisionRepository,
            EventPublisher eventPublisher
    ) {
        this.routeRepository = routeRepository;
        this.healthRepository = healthRepository;
        this.identityRepository = identityRepository;
        this.geoPolicyRepository = geoPolicyRepository;
        this.decisionRepository = decisionRepository;
        this.eventPublisher = eventPublisher;
    }

    @Transactional
    public TelephonyRoute createRoute(String tenantId, CreateTelephonyRouteRequest request) {
        requireTenant(tenantId);
        Objects.requireNonNull(request, "request");
        TelephonyRoute route = new TelephonyRoute(
                tenantId,
                request.provider(),
                request.name().trim(),
                request.countryIso(),
                request.region(),
                request.carrierName().trim(),
                request.trunkReference(),
                request.priority(),
                request.maxLatencyMs(),
                request.maxJitterMs(),
                request.minMos()
        );
        validateQualityThresholds(route);
        TelephonyRoute saved = routeRepository.save(route);
        eventPublisher.publish(DomainEvent.forTenant(
                "TelephonyRouteCreated", saved.getRouteId(), tenantId,
                Map.of("provider", saved.getProvider().name(), "countryIso", saved.getCountryIso(),
                        "carrier", saved.getCarrierName())
        ));
        return saved;
    }

    public List<TelephonyRoute> listRoutes(String tenantId) {
        requireTenant(tenantId);
        return routeRepository.findByTenantIdOrderByPriorityAscCreatedAtAsc(tenantId);
    }

    @Transactional
    public TelephonyRouteHealthSample recordHealth(String tenantId, String routeId, RecordRouteHealthRequest request) {
        requireTenant(tenantId);
        TelephonyRoute route = route(tenantId, routeId);
        Objects.requireNonNull(request, "request");
        validateHealth(request);
        TelephonyRouteHealthSample sample = healthRepository.save(new TelephonyRouteHealthSample(
                tenantId, route.getRouteId(), request.latencyMs(), request.jitterMs(), request.mos(),
                request.packetLossPct(), request.source(), request.measuredAt()
        ));
        eventPublisher.publish(DomainEvent.forTenant(
                "TelephonyRouteHealthRecorded", sample.getSampleId(), tenantId,
                Map.of("routeId", route.getRouteId(), "latencyMs", Integer.toString(sample.getLatencyMs()),
                        "jitterMs", Integer.toString(sample.getJitterMs()), "mos", Double.toString(sample.getMos()))
        ));
        return sample;
    }

    public Optional<TelephonyRouteHealthSample> latestHealth(String tenantId, String routeId) {
        requireTenant(tenantId);
        route(tenantId, routeId);
        return healthRepository.findTopByTenantIdAndRouteIdOrderByMeasuredAtDesc(tenantId, routeId);
    }

    @Transactional
    public TelephonyRoutingDecisionResponse evaluate(String tenantId, EvaluateTelephonyRouteRequest request) {
        requireTenant(tenantId);
        Objects.requireNonNull(request, "request");
        String countryIso = normalizeCountry(request.countryIso());
        List<TelephonyGeoPolicy> policies = geoPolicyRepository
                .findByTenantIdOrderByDirectionAscCountryIsoAscRegionAsc(tenantId).stream()
                .filter(TelephonyGeoPolicy::isEnabled)
                .filter(policy -> policy.getDirection() == TelephonyRouteDirection.OUTBOUND)
                .toList();
        TelephonyGeoPolicy geoPolicy = bestPolicy(policies, countryIso, request.region());
        RiskEvaluation risk = risk(request.riskSignals(), geoPolicy);

        TelephonyCallerIdentity identity = null;
        if (request.callerIdentityId() != null && !request.callerIdentityId().isBlank()) {
            identity = identityRepository.findByTenantIdAndIdentityId(tenantId, request.callerIdentityId().trim())
                    .orElse(null);
            if (identity == null) {
                return persistDecision(tenantId, request, countryIso, TelephonyRouteDecisionStatus.BLOCKED,
                        null, risk.score(), "Caller identity is not registered for this tenant.", null);
            }
            if (!identity.trustedFor(countryIso)) {
                return persistDecision(tenantId, request, countryIso, TelephonyRouteDecisionStatus.BLOCKED,
                        null, risk.score(), "Caller identity is not provider-verified for this destination.", identity);
            }
        }

        if (geoPolicy != null && geoPolicy.getAction() == TelephonyRouteAction.BLOCK) {
            return persistDecision(tenantId, request, countryIso, TelephonyRouteDecisionStatus.BLOCKED,
                    null, risk.score(), "Destination is blocked by tenant geo permissions.", identity);
        }
        if (request.riskSignals().onDncRegistry()) {
            return persistDecision(tenantId, request, countryIso, TelephonyRouteDecisionStatus.BLOCKED,
                    null, risk.score(), "Destination is on the tenant DNC registry.", identity);
        }
        if (risk.score() >= risk.threshold()) {
            return persistDecision(tenantId, request, countryIso, TelephonyRouteDecisionStatus.REVIEW,
                    null, risk.score(), "Suspicious-call score requires operator review before dialing.", identity);
        }

        List<RouteCandidate> candidates = routeRepository.findByTenantIdOrderByPriorityAscCreatedAtAsc(tenantId).stream()
                .filter(TelephonyRoute::isEnabled)
                .filter(route -> route.getCountryIso().equals(countryIso))
                .filter(route -> regionMatches(route.getRegion(), request.region()))
                .filter(route -> carrierMatches(route.getCarrierName(), request.requestedCarrier()))
                .map(route -> candidate(route, healthRepository
                        .findTopByTenantIdAndRouteIdOrderByMeasuredAtDesc(tenantId, route.getRouteId()).orElse(null)))
                .filter(RouteCandidate::withinConfiguredThresholds)
                .sorted(Comparator.comparingDouble(RouteCandidate::qualityScore).reversed()
                        .thenComparingInt(candidate -> candidate.route().getPriority()))
                .toList();

        if (candidates.isEmpty()) {
            return persistDecision(tenantId, request, countryIso, TelephonyRouteDecisionStatus.BLOCKED,
                    null, risk.score(), "No healthy carrier route is configured for this destination.", identity);
        }
        RouteCandidate selected = candidates.getFirst();
        return persistDecision(tenantId, request, countryIso, TelephonyRouteDecisionStatus.ALLOWED,
                selected, risk.score(), "Route selected by tenant policy and latest quality sample.", identity);
    }

    @Transactional
    public TelephonyCallerIdentity createCallerIdentity(String tenantId, CreateCallerIdentityRequest request) {
        requireTenant(tenantId);
        Objects.requireNonNull(request, "request");
        TelephonyCallerIdentity identity = identityRepository.save(new TelephonyCallerIdentity(
                tenantId, request.provider(), request.phoneNumber().trim(), request.countryIso(),
                request.displayName(), request.brandName()
        ));
        eventPublisher.publish(DomainEvent.forTenant(
                "CallerIdentityRegistrationRequested", identity.getIdentityId(), tenantId,
                Map.of("provider", identity.getProvider().name(), "phoneNumber", maskPhone(identity.getPhoneNumber()))
        ));
        return identity;
    }

    public List<TelephonyCallerIdentity> listCallerIdentities(String tenantId) {
        requireTenant(tenantId);
        return identityRepository.findByTenantIdOrderByCreatedAtDesc(tenantId);
    }

    public TelephonyCallerIdentity callerIdentity(String tenantId, String identityId) {
        requireTenant(tenantId);
        return identityRepository.findByTenantIdAndIdentityId(tenantId, identityId)
                .orElseThrow(() -> new IllegalArgumentException("Caller identity was not found for this tenant."));
    }

    @Transactional
    public TelephonyCallerIdentity applyCallerIdentityStatus(
            String tenantId, String identityId, ApplyCallerIdentityStatusRequest request
    ) {
        TelephonyCallerIdentity identity = callerIdentity(tenantId, identityId);
        Objects.requireNonNull(request, "request");
        identity.applyProviderStatus(request.registrationStatus(), request.stirStatus(), request.attestation(),
                request.cnamStatus(), request.providerReference());
        TelephonyCallerIdentity saved = identityRepository.save(identity);
        Map<String, String> payload = new HashMap<>();
        payload.put("registrationStatus", saved.getRegistrationStatus().name());
        payload.put("stirStatus", saved.getStirStatus().name());
        payload.put("cnamStatus", saved.getCnamStatus().name());
        if (saved.getAttestation() != null) payload.put("attestation", saved.getAttestation());
        eventPublisher.publish(DomainEvent.forTenant("CallerIdentityProviderStatusApplied",
                saved.getIdentityId(), tenantId, payload));
        return saved;
    }

    @Transactional
    public TelephonyGeoPolicy createGeoPolicy(String tenantId, UpsertTelephonyGeoPolicyRequest request) {
        requireTenant(tenantId);
        Objects.requireNonNull(request, "request");
        if (request.suspiciousScoreThreshold() > 100) {
            throw new IllegalArgumentException("suspiciousScoreThreshold must be between 0 and 100");
        }
        TelephonyGeoPolicy policy = geoPolicyRepository.save(new TelephonyGeoPolicy(
                tenantId, request.direction(), request.countryIso(), request.region(), request.action(),
                request.suspiciousScoreThreshold(), request.maxCallsPerHour()
        ));
        eventPublisher.publish(DomainEvent.forTenant(
                "TelephonyGeoPolicyCreated", policy.getPolicyId(), tenantId,
                Map.of("direction", policy.getDirection().name(), "countryIso", policy.getCountryIso(),
                        "action", policy.getAction().name())
        ));
        return policy;
    }

    public List<TelephonyGeoPolicy> listGeoPolicies(String tenantId) {
        requireTenant(tenantId);
        return geoPolicyRepository.findByTenantIdOrderByDirectionAscCountryIsoAscRegionAsc(tenantId);
    }

    public List<TelephonyRouteDecision> decisions(String tenantId) {
        requireTenant(tenantId);
        return decisionRepository.findTop100ByTenantIdOrderByCreatedAtDesc(tenantId);
    }

    private TelephonyRoutingDecisionResponse persistDecision(
            String tenantId,
            EvaluateTelephonyRouteRequest request,
            String countryIso,
            TelephonyRouteDecisionStatus status,
            RouteCandidate candidate,
            int riskScore,
            String reason,
            TelephonyCallerIdentity identity
    ) {
        TelephonyRoute route = candidate == null ? null : candidate.route();
        TelephonyRouteDecision decision = decisionRepository.save(new TelephonyRouteDecision(
                tenantId,
                request.requestReference(),
                TelephonyRouteDirection.OUTBOUND,
                maskPhone(request.destinationNumber()),
                countryIso,
                status,
                route == null ? null : route.getRouteId(),
                route == null ? null : route.getProvider(),
                riskScore,
                reason
        ));
        Map<String, String> payload = new HashMap<>();
        payload.put("status", status.name());
        payload.put("countryIso", countryIso);
        payload.put("riskScore", Integer.toString(riskScore));
        payload.put("reason", reason);
        if (route != null) payload.put("routeId", route.getRouteId());
        eventPublisher.publish(DomainEvent.forTenant("TelephonyRouteEvaluated", decision.getDecisionId(), tenantId, payload));
        return new TelephonyRoutingDecisionResponse(
                decision.getDecisionId(), status, reason, riskScore,
                route == null ? null : route.getRouteId(),
                route == null ? null : route.getProvider(),
                route == null ? null : route.getCarrierName(),
                route == null ? null : route.getTrunkReference(),
                countryIso,
                identity == null ? null : identity.getIdentityId(),
                identity == null ? null : identity.getRegistrationStatus().name(),
                identity == null ? null : identity.getStirStatus(),
                identity == null ? null : identity.getAttestation(),
                candidate == null ? 0 : candidate.qualityScore()
        );
    }

    private RiskEvaluation risk(RiskSignals signals, TelephonyGeoPolicy policy) {
        int score = 0;
        if (signals.highRiskPrefix()) score += 55;
        if (signals.callerIdMismatch()) score += 35;
        if (signals.velocityExceeded()) score += 30;
        if (signals.attemptsLastHour() >= 25) score += 20;
        if (signals.failuresLastHour() >= 5) score += 15;
        if (signals.onDncRegistry()) score = 100;
        int threshold = policy == null ? DEFAULT_RISK_THRESHOLD : policy.getSuspiciousScoreThreshold();
        if (policy != null && policy.getMaxCallsPerHour() != null
                && signals.attemptsLastHour() >= policy.getMaxCallsPerHour()) {
            score = Math.min(100, score + 25);
        }
        return new RiskEvaluation(Math.min(100, score), threshold);
    }

    private TelephonyGeoPolicy bestPolicy(List<TelephonyGeoPolicy> policies, String countryIso, String region) {
        return policies.stream()
                .filter(policy -> policy.getCountryIso().equals(countryIso) || policy.getCountryIso().equals("*"))
                .filter(policy -> regionMatches(policy.getRegion(), region))
                .max(Comparator.comparingInt(policy -> policySpecificity(policy, countryIso, region)))
                .orElse(null);
    }

    private int policySpecificity(TelephonyGeoPolicy policy, String countryIso, String region) {
        return (policy.getCountryIso().equals(countryIso) ? 10 : 0)
                + (policy.getRegion() != null && policy.getRegion().equalsIgnoreCase(nullToEmpty(region)) ? 5 : 0)
                + (policy.getRegion() == null ? 1 : 0);
    }

    private RouteCandidate candidate(TelephonyRoute route, TelephonyRouteHealthSample sample) {
        double score = sample == null ? Math.max(0, 50 - route.getPriority()) : qualityScore(sample);
        return new RouteCandidate(route, sample, score);
    }

    private double qualityScore(TelephonyRouteHealthSample sample) {
        return clamp(100 * sample.getMos() / 5.0
                - sample.getLatencyMs() * 0.10
                - sample.getJitterMs() * 0.25
                - sample.getPacketLossPct() * 2.0, 0, 100);
    }

    private void validateQualityThresholds(TelephonyRoute route) {
        if (route.getMinMos() != null && (route.getMinMos() < 1 || route.getMinMos() > 5)) {
            throw new IllegalArgumentException("minMos must be between 1.0 and 5.0");
        }
    }

    private void validateHealth(RecordRouteHealthRequest request) {
        if (request.mos() < 1 || request.mos() > 5 || request.packetLossPct() < 0 || request.packetLossPct() > 100) {
            throw new IllegalArgumentException("Health values are outside their supported ranges.");
        }
    }

    private boolean withinQualityThresholds(RouteCandidate candidate) {
        TelephonyRoute route = candidate.route();
        TelephonyRouteHealthSample sample = candidate.sample();
        if (sample == null) return true;
        return (route.getMaxLatencyMs() == null || sample.getLatencyMs() <= route.getMaxLatencyMs())
                && (route.getMaxJitterMs() == null || sample.getJitterMs() <= route.getMaxJitterMs())
                && (route.getMinMos() == null || sample.getMos() >= route.getMinMos());
    }

    private boolean regionMatches(String routeRegion, String requestedRegion) {
        return routeRegion == null || requestedRegion == null || routeRegion.equalsIgnoreCase(requestedRegion.trim());
    }

    private boolean carrierMatches(String carrier, String requestedCarrier) {
        return requestedCarrier == null || requestedCarrier.isBlank() || carrier.equalsIgnoreCase(requestedCarrier.trim());
    }

    private TelephonyRoute route(String tenantId, String routeId) {
        return routeRepository.findByTenantIdAndRouteId(tenantId, routeId)
                .orElseThrow(() -> new IllegalArgumentException("Telephony route was not found for this tenant."));
    }

    private String normalizeCountry(String value) {
        String country = value == null ? "" : value.trim().toUpperCase(Locale.ROOT);
        if (!country.matches("[A-Z]{2}")) throw new IllegalArgumentException("countryIso must be an ISO-3166 alpha-2 code");
        return country;
    }

    private String maskPhone(String phone) {
        if (phone == null || phone.length() < 5) return "***";
        return "***" + phone.substring(phone.length() - 4);
    }

    private String nullToEmpty(String value) { return value == null ? "" : value.trim(); }
    private double clamp(double value, double min, double max) { return Math.max(min, Math.min(max, value)); }
    private void requireTenant(String tenantId) { if (tenantId == null || tenantId.isBlank()) throw new IllegalArgumentException("tenantId is required"); }

    private record RiskEvaluation(int score, int threshold) { }
    private record RouteCandidate(TelephonyRoute route, TelephonyRouteHealthSample sample, double qualityScore) {
        boolean withinConfiguredThresholds() {
            TelephonyRouteHealthSample health = sample;
            if (health == null) return true;
            return (route.getMaxLatencyMs() == null || health.getLatencyMs() <= route.getMaxLatencyMs())
                    && (route.getMaxJitterMs() == null || health.getJitterMs() <= route.getMaxJitterMs())
                    && (route.getMinMos() == null || health.getMos() >= route.getMinMos());
        }
    }
}

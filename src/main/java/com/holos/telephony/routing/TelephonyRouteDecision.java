package com.holos.telephony.routing;

import com.holos.provider.telephony.TelephonyCredentialProvider;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/** Immutable decision evidence used to explain why an outbound call was allowed, reviewed, or blocked. */
@Entity
@Table(name = "telephony_route_decision")
public class TelephonyRouteDecision {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "decision_id", nullable = false, unique = true, updatable = false, length = 80)
    private String decisionId;

    @Column(name = "tenant_id", nullable = false, updatable = false, length = 80)
    private String tenantId;

    @Column(name = "request_reference", length = 120)
    private String requestReference;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, updatable = false, length = 20)
    private TelephonyRouteDirection direction;

    @Column(name = "destination_masked", nullable = false, updatable = false, length = 32)
    private String destinationMasked;

    @Column(name = "country_iso", nullable = false, updatable = false, length = 2)
    private String countryIso;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, updatable = false, length = 20)
    private TelephonyRouteDecisionStatus status;

    @Column(name = "route_id", updatable = false, length = 80)
    private String routeId;

    @Enumerated(EnumType.STRING)
    @Column(updatable = false, length = 30)
    private TelephonyCredentialProvider provider;

    @Column(name = "risk_score", nullable = false, updatable = false)
    private int riskScore;

    @Column(nullable = false, updatable = false, length = 500)
    private String reason;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    protected TelephonyRouteDecision() {
    }

    public TelephonyRouteDecision(
            String tenantId,
            String requestReference,
            TelephonyRouteDirection direction,
            String destinationMasked,
            String countryIso,
            TelephonyRouteDecisionStatus status,
            String routeId,
            TelephonyCredentialProvider provider,
            int riskScore,
            String reason
    ) {
        this.decisionId = "decision_" + UUID.randomUUID();
        this.tenantId = Objects.requireNonNull(tenantId, "tenantId");
        this.requestReference = requestReference;
        this.direction = Objects.requireNonNull(direction, "direction");
        this.destinationMasked = Objects.requireNonNull(destinationMasked, "destinationMasked");
        this.countryIso = Objects.requireNonNull(countryIso, "countryIso");
        this.status = Objects.requireNonNull(status, "status");
        this.routeId = routeId;
        this.provider = provider;
        this.riskScore = riskScore;
        this.reason = Objects.requireNonNull(reason, "reason");
    }

    @PrePersist
    void prePersist() { if (createdAt == null) createdAt = Instant.now(); }

    public Long getId() { return id; }
    public String getDecisionId() { return decisionId; }
    public String getTenantId() { return tenantId; }
    public String getRequestReference() { return requestReference; }
    public TelephonyRouteDirection getDirection() { return direction; }
    public String getDestinationMasked() { return destinationMasked; }
    public String getCountryIso() { return countryIso; }
    public TelephonyRouteDecisionStatus getStatus() { return status; }
    public String getRouteId() { return routeId; }
    public TelephonyCredentialProvider getProvider() { return provider; }
    public int getRiskScore() { return riskScore; }
    public String getReason() { return reason; }
    public Instant getCreatedAt() { return createdAt; }
}

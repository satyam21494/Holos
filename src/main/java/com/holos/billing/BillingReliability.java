package com.holos.billing;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import java.time.Instant;

@Entity
@Table(name = "billing_reliability_state")
public class BillingReliability {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "tenant_id", nullable = false, unique = true, updatable = false, length = 80)
    private String tenantId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private BillingReliabilityState state;

    @Column(length = 500)
    private String reason;

    @Column(name = "retry_after")
    private Instant retryAfter;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected BillingReliability() {
    }

    public BillingReliability(String tenantId) {
        this.tenantId = tenantId;
        this.state = BillingReliabilityState.HEALTHY;
    }

    public void update(BillingReliabilityState state, String reason, Instant retryAfter) {
        this.state = state;
        this.reason = reason;
        this.retryAfter = retryAfter;
    }

    @PrePersist
    @PreUpdate
    void touch() { this.updatedAt = Instant.now(); }

    public Long getId() { return id; }
    public String getTenantId() { return tenantId; }
    public BillingReliabilityState getState() { return state; }
    public String getReason() { return reason; }
    public Instant getRetryAfter() { return retryAfter; }
    public Instant getUpdatedAt() { return updatedAt; }
}

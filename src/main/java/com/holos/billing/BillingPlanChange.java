package com.holos.billing;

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

@Entity
@Table(name = "billing_plan_change")
public class BillingPlanChange {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "tenant_id", nullable = false, updatable = false, length = 80)
    private String tenantId;

    @Enumerated(EnumType.STRING)
    @Column(name = "from_plan", length = 20)
    private BillingPlan fromPlan;

    @Enumerated(EnumType.STRING)
    @Column(name = "to_plan", nullable = false, length = 20)
    private BillingPlan toPlan;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private BillingPlanChangeStatus status;

    @Column(length = 500)
    private String reason;

    @Column(name = "effective_at", nullable = false)
    private Instant effectiveAt;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    protected BillingPlanChange() {
    }

    public BillingPlanChange(String tenantId, BillingPlan fromPlan, BillingPlan toPlan, String reason) {
        this.tenantId = tenantId;
        this.fromPlan = fromPlan;
        this.toPlan = toPlan;
        this.reason = reason;
        this.status = BillingPlanChangeStatus.ACTIVE;
        this.effectiveAt = Instant.now();
    }

    @PrePersist
    void prePersist() {
        this.createdAt = this.createdAt == null ? Instant.now() : this.createdAt;
    }

    public Long getId() { return id; }
    public String getTenantId() { return tenantId; }
    public BillingPlan getFromPlan() { return fromPlan; }
    public BillingPlan getToPlan() { return toPlan; }
    public BillingPlanChangeStatus getStatus() { return status; }
    public String getReason() { return reason; }
    public Instant getEffectiveAt() { return effectiveAt; }
    public Instant getCreatedAt() { return createdAt; }
}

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
import java.util.Objects;

/**
 * One Razorpay customer per tenant. {@link #razorpayCustomerId} is {@code null} under the default
 * {@code MockRazorpayGatewayPort} (no real customer exists anywhere) and only ever populated once a
 * real Razorpay gateway creates one — a caller can distinguish "no billing account yet" from "a
 * billing account exists but is not connected to a real payment gateway" by checking this field,
 * not by inferring it from {@link #plan}.
 */
@Entity
@Table(name = "tenant_billing_account")
public class TenantBillingAccount {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "tenant_id", nullable = false, updatable = false, unique = true, length = 80)
    private String tenantId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private BillingPlan plan;

    @Column(name = "razorpay_customer_id", length = 80)
    private String razorpayCustomerId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private BillingAccountStatus status;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected TenantBillingAccount() {
    }

    public TenantBillingAccount(String tenantId, BillingPlan plan, String razorpayCustomerId) {
        this.tenantId = Objects.requireNonNull(tenantId, "tenantId");
        this.plan = Objects.requireNonNull(plan, "plan");
        this.razorpayCustomerId = razorpayCustomerId;
        this.status = BillingAccountStatus.ACTIVE;
    }

    @PrePersist
    void prePersist() {
        Instant now = Instant.now();
        this.createdAt = now;
        this.updatedAt = now;
    }

    @PreUpdate
    void preUpdate() {
        this.updatedAt = Instant.now();
    }

    public void changePlan(BillingPlan plan) {
        this.plan = Objects.requireNonNull(plan, "plan");
    }

    public Long getId() {
        return id;
    }

    public String getTenantId() {
        return tenantId;
    }

    public BillingPlan getPlan() {
        return plan;
    }

    public String getRazorpayCustomerId() {
        return razorpayCustomerId;
    }

    public BillingAccountStatus getStatus() {
        return status;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }
}

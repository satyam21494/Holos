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
import java.time.Duration;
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

    /** The tenant's current billing cycle -- {@code null} until {@link #startNewBillingPeriod} is
     * first called (only {@link BillingAccountService#ensureAccount} does, for a real account; a
     * bare {@code new TenantBillingAccount(...)} in a test stays without one on purpose, so
     * existing tests that don't care about proration aren't forced to set it). {@link
     * BillingProrationService} treats a null period, or {@code now} past {@link
     * #currentPeriodEnd}, as "nothing paid for a live period right now" -- full price, no
     * proration. */
    @Column(name = "current_period_start")
    private Instant currentPeriodStart;

    @Column(name = "current_period_end")
    private Instant currentPeriodEnd;

    /** Unused-portion-of-a-downgrade credit ({@link BillingProrationService.DowngradeCredit}),
     * consumed by {@link #useCredit} against a later upgrade's prorated charge. Never negative. */
    @Column(name = "credit_balance_paise", nullable = false)
    private long creditBalancePaise;

    /** Set by {@code POST /billing/account/cancel}; {@code BillingRenewalJob} downgrades to FREE
     * once {@link #currentPeriodEnd} passes rather than cutting the tenant off mid-cycle -- they
     * already paid for the days remaining. */
    @Column(name = "cancel_at_period_end", nullable = false)
    private boolean cancelAtPeriodEnd;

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

    /** Starts (or restarts) a fixed 30-day billing cycle from {@code now} -- called on first
     * account creation, on a successful paid plan-upgrade (a real payment resets "when the next
     * charge is due" to today), and by {@code BillingRenewalJob} rolling a cycle forward. Does
     * NOT reset {@link #creditBalancePaise} -- unused credit survives a renewal until actually
     * consumed by {@link #useCredit}. */
    public void startNewBillingPeriod(Instant now) {
        this.currentPeriodStart = Objects.requireNonNull(now, "now");
        this.currentPeriodEnd = now.plus(Duration.ofDays(30));
    }

    public void addCredit(long amountPaise) {
        if (amountPaise > 0) {
            this.creditBalancePaise += amountPaise;
        }
    }

    /** Applies up to {@code amountPaise} of the available balance and returns exactly how much was
     * actually deducted -- never more than either the requested amount or the balance itself, so a
     * caller can never drive the balance negative by asking for more credit than exists. */
    public long useCredit(long amountPaise) {
        long applied = Math.max(0, Math.min(amountPaise, creditBalancePaise));
        this.creditBalancePaise -= applied;
        return applied;
    }

    public void scheduleCancellation() {
        this.cancelAtPeriodEnd = true;
    }

    public void clearScheduledCancellation() {
        this.cancelAtPeriodEnd = false;
    }

    /** Called only by {@link BillingDunningService} once a tenant's unresolved payment failures
     * escalate to {@link BillingReliabilityState#SUSPENDED} -- the account-level lock, distinct
     * from (but driven by) the reliability state that {@link com.holos.billing.BillingLimitService}
     * checks per-request. */
    public void suspend() {
        this.status = BillingAccountStatus.SUSPENDED;
    }

    /** Called only by {@link BillingDunningService} once every outstanding failure for this tenant
     * resolves (a later invoice.paid, or an admin manually resolving the payment event). */
    public void reactivate() {
        this.status = BillingAccountStatus.ACTIVE;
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

    public Instant getCurrentPeriodStart() {
        return currentPeriodStart;
    }

    public Instant getCurrentPeriodEnd() {
        return currentPeriodEnd;
    }

    public long getCreditBalancePaise() {
        return creditBalancePaise;
    }

    public boolean isCancelAtPeriodEnd() {
        return cancelAtPeriodEnd;
    }
}

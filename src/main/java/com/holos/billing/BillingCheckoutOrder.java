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

/**
 * One row per plan-upgrade checkout {@link BillingPlanUpgradeService#createOrder} creates — the
 * record that makes plan-upgrade checkout both idempotent and verifiable. Idempotent: a caller
 * that supplies the same {@code idempotencyKey} for the same tenant on a retried request (a
 * network blip, a double-clicked button) gets this exact same row back instead of a second real
 * Razorpay order — or a second credit consumption — happening for the same intent. Verifiable:
 * {@link BillingPlanUpgradeService#verifyAndApply} looks the order up by {@code razorpayOrderId}
 * rather than trusting a client-supplied plan/amount at verify time — the plan actually applied,
 * and the credit actually consumed, are exactly what this row recorded when the order was
 * created, not whatever the verify request claims.
 *
 * <p>{@code razorpayOrderId} is {@code null} and {@code requiresPayment} is {@code false} when an
 * upgrade was fully covered by the tenant's account credit — no real Razorpay order exists for
 * that case, and the plan change already happened synchronously inside {@code createOrder}
 * (see its own javadoc); the row still exists so a retried request with the same idempotency key
 * doesn't re-consume the credit or restart the billing cycle a second time.
 */
@Entity
@Table(name = "billing_checkout_order")
public class BillingCheckoutOrder {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "tenant_id", nullable = false, updatable = false, length = 80)
    private String tenantId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, updatable = false, length = 20)
    private BillingPlan plan;

    @Column(name = "idempotency_key", updatable = false, length = 120)
    private String idempotencyKey;

    @Column(name = "razorpay_order_id", updatable = false, length = 80)
    private String razorpayOrderId;

    @Column(name = "requires_payment", nullable = false, updatable = false)
    private boolean requiresPayment;

    @Column(name = "base_amount_paise", nullable = false, updatable = false)
    private long baseAmountPaise;

    @Column(name = "tax_paise", nullable = false, updatable = false)
    private long taxPaise;

    @Column(name = "total_amount_paise", nullable = false, updatable = false)
    private long totalAmountPaise;

    /** The credit consumed (if {@code requiresPayment} is {@code false}) or earmarked-but-not-yet-
     * consumed (if {@code true} — actually applied only once {@link
     * BillingPlanUpgradeService#verifyAndApply} confirms real payment) against the account. */
    @Column(name = "credit_applied_paise", nullable = false, updatable = false)
    private long creditAppliedPaise;

    @Column(nullable = false, updatable = false, length = 3)
    private String currency;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private BillingCheckoutOrderStatus status;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    protected BillingCheckoutOrder() {
    }

    public BillingCheckoutOrder(
            String tenantId, BillingPlan plan, String idempotencyKey, String razorpayOrderId,
            boolean requiresPayment, long baseAmountPaise, long taxPaise, long creditAppliedPaise, String currency
    ) {
        this.tenantId = tenantId;
        this.plan = plan;
        this.idempotencyKey = idempotencyKey;
        this.razorpayOrderId = razorpayOrderId;
        this.requiresPayment = requiresPayment;
        this.baseAmountPaise = baseAmountPaise;
        this.taxPaise = taxPaise;
        this.totalAmountPaise = baseAmountPaise + taxPaise;
        this.creditAppliedPaise = creditAppliedPaise;
        this.currency = currency;
        this.status = requiresPayment ? BillingCheckoutOrderStatus.CREATED : BillingCheckoutOrderStatus.CONSUMED;
    }

    @PrePersist
    void prePersist() {
        this.createdAt = Instant.now();
    }

    public void markConsumed() {
        this.status = BillingCheckoutOrderStatus.CONSUMED;
    }

    public Long getId() { return id; }
    public String getTenantId() { return tenantId; }
    public BillingPlan getPlan() { return plan; }
    public String getIdempotencyKey() { return idempotencyKey; }
    public String getRazorpayOrderId() { return razorpayOrderId; }
    public boolean isRequiresPayment() { return requiresPayment; }
    public long getBaseAmountPaise() { return baseAmountPaise; }
    public long getTaxPaise() { return taxPaise; }
    public long getTotalAmountPaise() { return totalAmountPaise; }
    public long getCreditAppliedPaise() { return creditAppliedPaise; }
    public String getCurrency() { return currency; }
    public BillingCheckoutOrderStatus getStatus() { return status; }
    public Instant getCreatedAt() { return createdAt; }
}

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
@Table(name = "billing_payment_event")
public class BillingPaymentEvent {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "tenant_id", nullable = false, updatable = false, length = 80)
    private String tenantId;

    @Column(name = "invoice_id")
    private Long invoiceId;

    @Column(nullable = false, length = 40)
    private String provider;

    @Column(name = "provider_payment_id", length = 120)
    private String providerPaymentId;

    /** {@code null} for every payment event recorded before this field existed (dunning-recorded
     * failures never carried an amount, nor did the admin-facing record endpoint) -- only
     * populated by {@link BillingPlanUpgradeService}, which is exactly what {@link
     * BillingRefundService} needs to know how much a given real payment moved before refunding it. */
    @Column(name = "amount_paise")
    private Long amountPaise;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private BillingPaymentStatus status;

    @Column(name = "failure_code", length = 120)
    private String failureCode;

    @Column(name = "failure_message", length = 500)
    private String failureMessage;

    @Column(name = "attempt_count", nullable = false)
    private int attemptCount;

    @Column(name = "next_retry_at")
    private Instant nextRetryAt;

    @Column(name = "occurred_at", nullable = false, updatable = false)
    private Instant occurredAt;

    @Column(name = "resolved_at")
    private Instant resolvedAt;

    protected BillingPaymentEvent() {
    }

    public BillingPaymentEvent(
            String tenantId, Long invoiceId, String provider, String providerPaymentId,
            BillingPaymentStatus status, String failureCode, String failureMessage
    ) {
        this(tenantId, invoiceId, provider, providerPaymentId, null, status, failureCode, failureMessage);
    }

    public BillingPaymentEvent(
            String tenantId, Long invoiceId, String provider, String providerPaymentId, Long amountPaise,
            BillingPaymentStatus status, String failureCode, String failureMessage
    ) {
        this.tenantId = tenantId;
        this.invoiceId = invoiceId;
        this.provider = provider;
        this.providerPaymentId = providerPaymentId;
        this.amountPaise = amountPaise;
        this.status = status;
        this.failureCode = failureCode;
        this.failureMessage = failureMessage;
        this.attemptCount = 1;
        this.nextRetryAt = status == BillingPaymentStatus.FAILED ? Instant.now().plusSeconds(3600) : null;
    }

    @PrePersist
    void prePersist() {
        this.occurredAt = this.occurredAt == null ? Instant.now() : this.occurredAt;
    }

    public void retry() {
        this.status = BillingPaymentStatus.RETRYING;
        this.attemptCount += 1;
        this.nextRetryAt = Instant.now().plusSeconds(3600);
    }

    public void resolve() {
        this.status = BillingPaymentStatus.RESOLVED;
        this.resolvedAt = Instant.now();
        this.nextRetryAt = null;
    }

    public Long getId() { return id; }
    public String getTenantId() { return tenantId; }
    public Long getInvoiceId() { return invoiceId; }
    public String getProvider() { return provider; }
    public String getProviderPaymentId() { return providerPaymentId; }
    public Long getAmountPaise() { return amountPaise; }
    public BillingPaymentStatus getStatus() { return status; }
    public String getFailureCode() { return failureCode; }
    public String getFailureMessage() { return failureMessage; }
    public int getAttemptCount() { return attemptCount; }
    public Instant getNextRetryAt() { return nextRetryAt; }
    public Instant getOccurredAt() { return occurredAt; }
    public Instant getResolvedAt() { return resolvedAt; }
}

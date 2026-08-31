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
import java.util.Objects;

/**
 * One generated invoice for one billing period. {@link #amountPaise} is always supplied by the
 * caller generating the invoice — see {@link BillingPlan}'s javadoc for why this codebase does not
 * derive an amount from usage quantities itself.
 */
@Entity
@Table(name = "billing_invoice")
public class BillingInvoice {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "tenant_id", nullable = false, updatable = false, length = 80)
    private String tenantId;

    @Column(name = "period_start", nullable = false, updatable = false)
    private Instant periodStart;

    @Column(name = "period_end", nullable = false, updatable = false)
    private Instant periodEnd;

    /** The pre-tax base amount -- for a subscription invoice, the plan price plus any billed
     * overage; for an ad-hoc invoice, whatever the caller supplied. {@link #getTaxPaise()} is GST
     * on top of this ({@link BillingTaxPolicy}); the amount actually charged via Razorpay is the
     * sum of the two. */
    @Column(name = "amount_paise", nullable = false, updatable = false)
    private long amountPaise;

    @Column(name = "tax_paise", nullable = false, updatable = false)
    private long taxPaise;

    @Column(nullable = false, updatable = false, length = 3)
    private String currency;

    @Column(name = "razorpay_invoice_id", length = 80)
    private String razorpayInvoiceId;

    @Column(name = "razorpay_short_url", length = 500)
    private String razorpayShortUrl;

    /** Set only by {@link #markPaid}, i.e. only once a real Razorpay webhook confirms payment. */
    @Column(name = "razorpay_payment_id", length = 80)
    private String razorpayPaymentId;

    @Column(name = "paid_at")
    private Instant paidAt;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private BillingInvoiceStatus status;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    protected BillingInvoice() {
    }

    public BillingInvoice(
            String tenantId,
            Instant periodStart,
            Instant periodEnd,
            long amountPaise,
            long taxPaise,
            String currency,
            String razorpayInvoiceId,
            String razorpayShortUrl,
            BillingInvoiceStatus status
    ) {
        this.tenantId = Objects.requireNonNull(tenantId, "tenantId");
        this.periodStart = Objects.requireNonNull(periodStart, "periodStart");
        this.periodEnd = Objects.requireNonNull(periodEnd, "periodEnd");
        this.amountPaise = amountPaise;
        this.taxPaise = taxPaise;
        this.currency = Objects.requireNonNull(currency, "currency");
        this.razorpayInvoiceId = razorpayInvoiceId;
        this.razorpayShortUrl = razorpayShortUrl;
        this.status = Objects.requireNonNull(status, "status");
    }

    @PrePersist
    void prePersist() {
        this.createdAt = Instant.now();
    }

    public Long getId() {
        return id;
    }

    public String getTenantId() {
        return tenantId;
    }

    public Instant getPeriodStart() {
        return periodStart;
    }

    public Instant getPeriodEnd() {
        return periodEnd;
    }

    public long getAmountPaise() {
        return amountPaise;
    }

    public long getTaxPaise() {
        return taxPaise;
    }

    public long getTotalAmountPaise() {
        return amountPaise + taxPaise;
    }

    public String getCurrency() {
        return currency;
    }

    public String getRazorpayInvoiceId() {
        return razorpayInvoiceId;
    }

    public String getRazorpayShortUrl() {
        return razorpayShortUrl;
    }

    public String getRazorpayPaymentId() {
        return razorpayPaymentId;
    }

    public Instant getPaidAt() {
        return paidAt;
    }

    public BillingInvoiceStatus getStatus() {
        return status;
    }

    public void markIssued(String razorpayInvoiceId, String razorpayShortUrl) {
        this.razorpayInvoiceId = razorpayInvoiceId;
        this.razorpayShortUrl = razorpayShortUrl;
        this.status = BillingInvoiceStatus.ISSUED;
    }

    public void markFailed() {
        this.status = BillingInvoiceStatus.FAILED;
    }

    /** Idempotent: a re-delivered webhook (Razorpay retries on any non-2xx, and can deliver more
     * than once even on success) calling this a second time for the same invoice is a no-op, not an
     * error -- {@code paidAt} stays the first-seen timestamp rather than sliding forward. */
    public void markPaid(String razorpayPaymentId) {
        if (this.status == BillingInvoiceStatus.PAID) {
            return;
        }
        this.razorpayPaymentId = razorpayPaymentId;
        this.paidAt = Instant.now();
        this.status = BillingInvoiceStatus.PAID;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}

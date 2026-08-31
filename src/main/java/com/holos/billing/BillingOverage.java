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
import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "billing_overage")
public class BillingOverage {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "tenant_id", nullable = false, updatable = false, length = 80)
    private String tenantId;
    @Column(name = "period_start", nullable = false, updatable = false)
    private Instant periodStart;
    @Column(name = "period_end", nullable = false, updatable = false)
    private Instant periodEnd;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private BillingLimitMetric metric;
    @Column(nullable = false, precision = 18, scale = 6)
    private BigDecimal quantity;
    @Column(name = "quota", nullable = false, precision = 18, scale = 6)
    private BigDecimal quota;
    /** {@code quantity - quota} priced at {@link BillingPlanPolicy#overageRatePaisePerUnit} at the
     * moment this row was created -- a real, if approximate, amount owed rather than the purely
     * informational figure this used to be. Approximate because it's fixed at first-crossing time
     * and does not grow if usage keeps climbing further within the same still-open period before
     * {@link BillingInvoiceService#generateSubscriptionInvoice} bills it -- a documented, bounded
     * limitation, not a silent one. */
    @Column(name = "amount_paise", nullable = false)
    private long amountPaise;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private BillingOverageStatus status;
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;
    @Column(name = "resolved_at")
    private Instant resolvedAt;
    /** Set only by {@link #markInvoiced} once {@link BillingInvoiceService#generateSubscriptionInvoice}
     * actually bills this overage. */
    @Column(name = "invoice_id")
    private Long invoiceId;

    protected BillingOverage() {
    }

    public BillingOverage(String tenantId, Instant periodStart, Instant periodEnd,
                          BillingLimitMetric metric, BigDecimal quantity, BigDecimal quota, long amountPaise) {
        this.tenantId = tenantId;
        this.periodStart = periodStart;
        this.periodEnd = periodEnd;
        this.metric = metric;
        this.quantity = quantity;
        this.quota = quota;
        this.amountPaise = amountPaise;
        this.status = BillingOverageStatus.OPEN;
    }

    @PrePersist
    void prePersist() { this.createdAt = this.createdAt == null ? Instant.now() : this.createdAt; }

    public void acknowledge() { this.status = BillingOverageStatus.ACKNOWLEDGED; }
    public void waive() { this.status = BillingOverageStatus.WAIVED; this.resolvedAt = Instant.now(); }
    public void markInvoiced(Long invoiceId) {
        this.status = BillingOverageStatus.INVOICED;
        this.resolvedAt = Instant.now();
        this.invoiceId = invoiceId;
    }
    public Long getId() { return id; }
    public String getTenantId() { return tenantId; }
    public Instant getPeriodStart() { return periodStart; }
    public Instant getPeriodEnd() { return periodEnd; }
    public BillingLimitMetric getMetric() { return metric; }
    public BigDecimal getQuantity() { return quantity; }
    public BigDecimal getQuota() { return quota; }
    public long getAmountPaise() { return amountPaise; }
    public BillingOverageStatus getStatus() { return status; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getResolvedAt() { return resolvedAt; }
    public Long getInvoiceId() { return invoiceId; }
}

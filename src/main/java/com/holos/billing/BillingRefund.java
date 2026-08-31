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

/** One real (or attempted) refund against a previously SUCCEEDED {@link BillingPaymentEvent} —
 * see {@link BillingRefundService}. Recorded even on a failed attempt, so a refund that Razorpay
 * itself rejected still shows up in the tenant's billing audit trail, not silently swallowed. */
@Entity
@Table(name = "billing_refund")
public class BillingRefund {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "tenant_id", nullable = false, updatable = false, length = 80)
    private String tenantId;

    @Column(name = "payment_event_id", updatable = false)
    private Long paymentEventId;

    @Column(name = "razorpay_payment_id", nullable = false, updatable = false, length = 120)
    private String razorpayPaymentId;

    @Column(name = "razorpay_refund_id", length = 80)
    private String razorpayRefundId;

    @Column(name = "amount_paise", nullable = false, updatable = false)
    private long amountPaise;

    @Column(length = 500)
    private String reason;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private BillingRefundStatus status;

    @Column(name = "requested_by", length = 160)
    private String requestedBy;

    @Column(name = "occurred_at", nullable = false, updatable = false)
    private Instant occurredAt;

    protected BillingRefund() {
    }

    public BillingRefund(
            String tenantId, Long paymentEventId, String razorpayPaymentId, String razorpayRefundId,
            long amountPaise, String reason, BillingRefundStatus status, String requestedBy
    ) {
        this.tenantId = tenantId;
        this.paymentEventId = paymentEventId;
        this.razorpayPaymentId = razorpayPaymentId;
        this.razorpayRefundId = razorpayRefundId;
        this.amountPaise = amountPaise;
        this.reason = reason;
        this.status = status;
        this.requestedBy = requestedBy;
    }

    @PrePersist
    void prePersist() {
        this.occurredAt = Instant.now();
    }

    public Long getId() { return id; }
    public String getTenantId() { return tenantId; }
    public Long getPaymentEventId() { return paymentEventId; }
    public String getRazorpayPaymentId() { return razorpayPaymentId; }
    public String getRazorpayRefundId() { return razorpayRefundId; }
    public long getAmountPaise() { return amountPaise; }
    public String getReason() { return reason; }
    public BillingRefundStatus getStatus() { return status; }
    public String getRequestedBy() { return requestedBy; }
    public Instant getOccurredAt() { return occurredAt; }
}

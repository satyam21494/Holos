package com.holos.billing;

import java.time.Instant;

public record BillingRefundResponse(
        Long id,
        Long paymentEventId,
        String razorpayPaymentId,
        String razorpayRefundId,
        long amountPaise,
        String reason,
        BillingRefundStatus status,
        String requestedBy,
        Instant occurredAt
) {
    public static BillingRefundResponse from(BillingRefund refund) {
        return new BillingRefundResponse(refund.getId(), refund.getPaymentEventId(), refund.getRazorpayPaymentId(),
                refund.getRazorpayRefundId(), refund.getAmountPaise(), refund.getReason(), refund.getStatus(),
                refund.getRequestedBy(), refund.getOccurredAt());
    }
}

package com.holos.billing;

import java.time.Instant;

/** The fields {@link BillingReconciliationService} needs off Razorpay's real payment entity
 * (confirmed against Razorpay's own Payments API docs, not assumed) — {@code orderId}/{@code
 * invoiceId} are {@code null} when a payment isn't linked to either (a bare payment link, for
 * instance), the same way {@link RazorpayWebhookService}'s own javadoc already documents for the
 * webhook-payload shape of this same entity. */
public record RazorpayPaymentRecord(
        String paymentId,
        String orderId,
        String invoiceId,
        long amountPaise,
        String currency,
        String status,
        String method,
        long amountRefundedPaise,
        Instant createdAt
) {
}

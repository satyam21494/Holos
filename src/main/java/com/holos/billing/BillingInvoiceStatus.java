package com.holos.billing;

/** {@link #PAID} is only ever reached via {@code RazorpayWebhookService} confirming a real
 * {@code invoice.paid}/{@code payment.captured} event — nothing else in this codebase marks an
 * invoice paid, since only Razorpay itself knows whether the customer actually paid. */
public enum BillingInvoiceStatus {
    ISSUED,
    PAID,
    FAILED
}

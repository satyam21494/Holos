package com.holos.billing;

/** Mirrors {@link RazorpayOrderResult}/{@link RazorpayInvoiceResult}'s shape: the fields a caller
 * actually needs out of a real Razorpay refund response, not the full response body. {@code
 * status} is Razorpay's own value ({@code processed}/{@code pending}/{@code failed}) — {@link
 * BillingRefundService} maps it to {@link BillingRefundStatus}, not this record. */
public record RazorpayRefundResult(String refundId, long amountPaise, String status) {
}

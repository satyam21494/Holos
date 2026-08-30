package com.holos.billing;

/** Mirrors {@link RazorpayInvoiceResult}'s shape for the same reason: the fields a caller actually
 * needs out of a real Razorpay API response, not the full response body. */
public record RazorpayOrderResult(String orderId, long amountPaise, String currency) {
}

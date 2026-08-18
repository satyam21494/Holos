package com.holos.billing;

/** {@code razorpayInvoiceId}/{@code shortUrl} are both {@code null} under the mock gateway. */
public record RazorpayInvoiceResult(String razorpayInvoiceId, String shortUrl) {
}

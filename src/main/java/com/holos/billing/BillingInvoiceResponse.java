package com.holos.billing;

import java.time.Instant;

public record BillingInvoiceResponse(
        Long id,
        Instant periodStart,
        Instant periodEnd,
        long amountPaise,
        long taxPaise,
        long totalAmountPaise,
        String currency,
        String razorpayInvoiceId,
        String razorpayShortUrl,
        String razorpayPaymentId,
        Instant paidAt,
        BillingInvoiceStatus status,
        Instant createdAt
) {

    public static BillingInvoiceResponse from(BillingInvoice invoice) {
        return new BillingInvoiceResponse(
                invoice.getId(), invoice.getPeriodStart(), invoice.getPeriodEnd(), invoice.getAmountPaise(),
                invoice.getTaxPaise(), invoice.getTotalAmountPaise(),
                invoice.getCurrency(), invoice.getRazorpayInvoiceId(), invoice.getRazorpayShortUrl(),
                invoice.getRazorpayPaymentId(), invoice.getPaidAt(), invoice.getStatus(), invoice.getCreatedAt()
        );
    }
}

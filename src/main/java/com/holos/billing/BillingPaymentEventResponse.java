package com.holos.billing;

import java.time.Instant;

public record BillingPaymentEventResponse(
        Long id,
        Long invoiceId,
        String provider,
        String providerPaymentId,
        BillingPaymentStatus status,
        String failureCode,
        String failureMessage,
        int attemptCount,
        Instant nextRetryAt,
        Instant occurredAt,
        Instant resolvedAt
) {
    public static BillingPaymentEventResponse from(BillingPaymentEvent event) {
        return new BillingPaymentEventResponse(event.getId(), event.getInvoiceId(), event.getProvider(),
                event.getProviderPaymentId(), event.getStatus(), event.getFailureCode(), event.getFailureMessage(),
                event.getAttemptCount(), event.getNextRetryAt(), event.getOccurredAt(), event.getResolvedAt());
    }
}

package com.holos.billing;

import java.time.Instant;

public record BillingReliabilityResponse(
        BillingReliabilityState state,
        String reason,
        Instant retryAfter,
        Instant updatedAt
) {
    public static BillingReliabilityResponse from(BillingReliability reliability) {
        return new BillingReliabilityResponse(reliability.getState(), reliability.getReason(),
                reliability.getRetryAfter(), reliability.getUpdatedAt());
    }
}

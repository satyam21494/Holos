package com.holos.billing;

import java.time.Instant;

public record BillingPlanChangeResponse(
        Long id,
        BillingPlan fromPlan,
        BillingPlan toPlan,
        BillingPlanChangeStatus status,
        String reason,
        Instant effectiveAt,
        Instant createdAt
) {
    public static BillingPlanChangeResponse from(BillingPlanChange change) {
        return new BillingPlanChangeResponse(change.getId(), change.getFromPlan(), change.getToPlan(),
                change.getStatus(), change.getReason(), change.getEffectiveAt(), change.getCreatedAt());
    }
}

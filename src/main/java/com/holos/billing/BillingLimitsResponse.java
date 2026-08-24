package com.holos.billing;

import java.time.Instant;
import java.util.List;

public record BillingLimitsResponse(
        BillingPlan plan,
        Instant periodStart,
        Instant periodEnd,
        BillingReliabilityState reliabilityState,
        List<BillingQuotaResponse> quotas
) {
}

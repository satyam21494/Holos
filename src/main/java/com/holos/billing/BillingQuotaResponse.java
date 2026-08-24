package com.holos.billing;

import java.math.BigDecimal;

public record BillingQuotaResponse(
        BillingLimitMetric metric,
        BigDecimal used,
        BigDecimal quota,
        BigDecimal remaining,
        BigDecimal overage,
        boolean allowed
) {
}

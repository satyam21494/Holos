package com.holos.billing;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import java.math.BigDecimal;

public record BillingLimitCheckRequest(
        @NotNull BillingLimitMetric metric,
        @NotNull @Positive BigDecimal quantity
) {
}

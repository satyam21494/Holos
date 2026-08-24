package com.holos.billing;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record BillingPlanChangeRequest(
        @NotNull BillingPlan plan,
        @Size(max = 500) String reason
) {
}

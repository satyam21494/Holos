package com.holos.billing;

import jakarta.validation.constraints.NotNull;

public record SelectBillingPlanRequest(@NotNull BillingPlan plan) {
}

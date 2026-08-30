package com.holos.billing;

import jakarta.validation.constraints.NotNull;

/** The plan the tenant wants to move to. The price charged is never taken from the client — it's
 * looked up server-side from {@link BillingPlanPolicy#monthlyAmountPaise(BillingPlan)}, the same
 * way {@link com.holos.billing.CheckoutController}'s javadoc describes as the missing half of that
 * generic endpoint: "wiring a verified payment into a real business record ... depends on what
 * that payment is actually for." Here, it's always exactly one thing: this tenant's plan. */
public record PlanUpgradeOrderRequest(@NotNull BillingPlan plan) {
}

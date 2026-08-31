package com.holos.billing;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** The plan the tenant wants to move to. The price charged is never taken from the client — it's
 * looked up server-side from {@link BillingPlanPolicy#monthlyAmountPaise(BillingPlan)}, prorated
 * against any active billing cycle by {@link BillingProrationService}, and taxed by {@link
 * BillingTaxPolicy}. {@code idempotencyKey} is optional; when supplied, a retried request with the
 * same key for the same tenant returns the exact same order instead of creating a second real
 * Razorpay order for the same intent (a network retry, a double-clicked upgrade button) — see
 * {@link BillingCheckoutOrder}. */
public record PlanUpgradeOrderRequest(@NotNull BillingPlan plan, @Size(max = 120) String idempotencyKey) {
}

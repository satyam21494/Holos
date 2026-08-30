package com.holos.billing;

/** Same shape as {@link CreateCheckoutOrderResponse} (the browser opens the identical
 * {@code checkout.js} modal against either), plus the {@code plan} the frontend must echo back
 * unchanged to {@code /plan-upgrade/orders/verify} once the modal succeeds. */
public record PlanUpgradeOrderResponse(String orderId, long amountPaise, String currency, String keyId, BillingPlan plan) {
}

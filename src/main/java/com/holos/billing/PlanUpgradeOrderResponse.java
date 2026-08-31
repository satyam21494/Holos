package com.holos.billing;

/** {@code paymentRequired=false} means the upgrade was already fully covered by the tenant's
 * account credit and has already been applied — {@code orderId}/{@code keyId} are {@code null} in
 * that case, there is no checkout modal to open, and {@code /plan-upgrade/orders/verify} should
 * not be called. When {@code paymentRequired} is {@code true}, {@code amountPaise} is the
 * pre-tax charge after any partial credit was applied, {@code taxPaise} is GST on that amount
 * ({@link BillingTaxPolicy}), and {@code totalAmountPaise} (== the real Razorpay order amount) is
 * what the checkout modal actually charges. */
public record PlanUpgradeOrderResponse(
        boolean paymentRequired,
        String orderId,
        long amountPaise,
        long taxPaise,
        long totalAmountPaise,
        String currency,
        String keyId,
        BillingPlan plan
) {
}

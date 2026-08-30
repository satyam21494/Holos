package com.holos.billing;

/**
 * The tier a tenant has self-selected. Quota is enforced per plan ({@link BillingLimitService} via
 * {@link BillingPlanPolicy#quota}), and the monthly rate card ({@link
 * BillingPlanPolicy#monthlyAmountPaise}) is the price a real Razorpay Standard Checkout payment
 * actually charges before {@link BillingPlanUpgradeService} applies a paid upgrade, and the amount
 * {@link BillingInvoiceService#generateSubscriptionInvoice} attaches to an ordinary subscription
 * invoice. What's still not derived from this enum is per-usage-component pricing — {@code
 * UsageComponent} pricing itself does not exist in this codebase ({@link
 * com.holos.metering.UsageLedgerQueryService}'s own javadoc names that gap) — so a metered overage
 * or a custom (e.g. ENTERPRISE) invoice still takes an explicit amount via {@code POST /invoices}.
 */
public enum BillingPlan {
    FREE,
    STARTER,
    GROWTH,
    ENTERPRISE
}

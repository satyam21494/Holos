package com.holos.billing;

import java.math.BigDecimal;

public final class BillingPlanPolicy {

    private BillingPlanPolicy() {
    }

    public static BigDecimal quota(BillingPlan plan, BillingLimitMetric metric) {
        return switch (plan) {
            case FREE -> switch (metric) {
                case VOICE_MINUTES -> BigDecimal.valueOf(100);
                case MESSAGES -> BigDecimal.valueOf(500);
                case TOOL_CALLS -> BigDecimal.valueOf(500);
            };
            case STARTER -> switch (metric) {
                case VOICE_MINUTES -> BigDecimal.valueOf(1_000);
                case MESSAGES -> BigDecimal.valueOf(5_000);
                case TOOL_CALLS -> BigDecimal.valueOf(5_000);
            };
            case GROWTH -> switch (metric) {
                case VOICE_MINUTES -> BigDecimal.valueOf(10_000);
                case MESSAGES -> BigDecimal.valueOf(50_000);
                case TOOL_CALLS -> BigDecimal.valueOf(50_000);
            };
            case ENTERPRISE -> BigDecimal.valueOf(Long.MAX_VALUE);
        };
    }

    /** The real rate card {@link BillingPlanUpgradeService} charges through Razorpay Standard
     * Checkout, and {@link BillingInvoiceService#generateSubscriptionInvoice} attaches to an
     * ordinary monthly invoice. Zero for FREE (no payment) and ENTERPRISE (custom quote, not
     * self-serve) is a deliberate sentinel both those callers check for — see their own javadoc —
     * not an unset/placeholder value. */
    public static long monthlyAmountPaise(BillingPlan plan) {
        return switch (plan) {
            case FREE -> 0;
            case STARTER -> 4_999_00;
            case GROWTH -> 14_999_00;
            case ENTERPRISE -> 0;
        };
    }
}

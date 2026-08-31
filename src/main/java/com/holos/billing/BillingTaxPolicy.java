package com.holos.billing;

import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * GST on Holos's own SaaS subscription fees — HSN 9983/998314, 18% (the standard rate for
 * software-as-a-service in India), confirmed with the business rather than assumed. Applied on top
 * of every real charge that moves money through Razorpay (plan-upgrade checkout, subscription
 * invoices, overage charges); a refund always refunds the exact total this policy produced,
 * including tax, never just the base amount.
 *
 * <p>Deliberately a flat rate, not a configurable-per-tenant one — Holos has no multi-jurisdiction
 * tenants today (see {@code docs/production-launch-roadmap.md}'s Phase 1 India-first scope); this
 * is the honest current scope, not a placeholder for one this codebase doesn't need yet.
 */
public final class BillingTaxPolicy {

    /** Percentage points, not a fraction — kept as a whole number so nothing has to round a
     * repeating decimal (18% is exact; 0.18 as a double is not). */
    public static final int GST_RATE_PERCENT = 18;

    private BillingTaxPolicy() {
    }

    /** Rounds half-up to the nearest paisa — the same rounding Razorpay's own amount fields use
     * (paise are already the smallest unit; there is nothing smaller to round toward). */
    public static long taxPaise(long baseAmountPaise) {
        if (baseAmountPaise <= 0) {
            return 0;
        }
        return BigDecimal.valueOf(baseAmountPaise)
                .multiply(BigDecimal.valueOf(GST_RATE_PERCENT))
                .divide(BigDecimal.valueOf(100), 0, RoundingMode.HALF_UP)
                .longValueExact();
    }

    public static long totalWithTaxPaise(long baseAmountPaise) {
        return baseAmountPaise + taxPaise(baseAmountPaise);
    }
}

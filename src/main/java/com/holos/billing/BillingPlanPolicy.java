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

    public static long monthlyAmountPaise(BillingPlan plan) {
        return switch (plan) {
            case FREE -> 0;
            case STARTER -> 4_999_00;
            case GROWTH -> 14_999_00;
            case ENTERPRISE -> 0;
        };
    }
}

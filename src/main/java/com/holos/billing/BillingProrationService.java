package com.holos.billing;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.time.Instant;
import org.springframework.stereotype.Service;

/**
 * Charges (or credits) only for the value actually changing hands when a tenant moves plans
 * mid-cycle, instead of either charging the new plan's full price again on top of what was already
 * paid for the current cycle, or letting a mid-cycle switch be free. Time remaining in the current
 * billing period is measured against a fixed 30-day cycle length (see {@link
 * TenantBillingAccount#startNewBillingPeriod}) — simple and predictable rather than calendar-month
 * arithmetic, a deliberate choice while Holos has no signed partner yet to demand otherwise (see
 * {@code docs/production-launch-roadmap.md}'s Phase 1 scope).
 */
@Service
public class BillingProrationService {

    /** {@code chargeBaseAmountPaise} is the pre-tax amount still owed after any available account
     * credit is applied — zero means the upgrade needs no real payment (fully covered by credit,
     * or a lateral/no-op move). Callers must check for zero before creating a Razorpay order. */
    public record UpgradeCharge(long chargeBaseAmountPaise, long creditAppliedPaise) {
    }

    /** {@code creditPaise} is the amount to add to {@link TenantBillingAccount#getCreditBalancePaise()}
     * for the unused portion of a mid-cycle downgrade — zero when there's nothing to credit (moving
     * from FREE, no active paid period, or not actually a price decrease). */
    public record DowngradeCredit(long creditPaise) {
    }

    public UpgradeCharge calculateUpgradeCharge(TenantBillingAccount account, BillingPlan newPlan, Instant now) {
        long newPlanPrice = BillingPlanPolicy.monthlyAmountPaise(newPlan);
        if (!hasActivePaidPeriod(account, now)) {
            long credit = Math.min(account.getCreditBalancePaise(), newPlanPrice);
            return new UpgradeCharge(newPlanPrice - credit, credit);
        }

        BigDecimal remainingFraction = remainingFraction(account, now);
        long currentPlanPrice = BillingPlanPolicy.monthlyAmountPaise(account.getPlan());
        long delta = prorate(newPlanPrice - currentPlanPrice, remainingFraction);
        long rawCharge = Math.max(0, delta);
        long credit = Math.min(account.getCreditBalancePaise(), rawCharge);
        return new UpgradeCharge(rawCharge - credit, credit);
    }

    public DowngradeCredit calculateDowngradeCredit(TenantBillingAccount account, BillingPlan newPlan, Instant now) {
        if (!hasActivePaidPeriod(account, now)) {
            return new DowngradeCredit(0);
        }
        long currentPlanPrice = BillingPlanPolicy.monthlyAmountPaise(account.getPlan());
        long newPlanPrice = BillingPlanPolicy.monthlyAmountPaise(newPlan);
        if (newPlanPrice >= currentPlanPrice) {
            // A lateral move or an accidental "upgrade" through the downgrade path — nothing to
            // credit; #calculateUpgradeCharge is the right tool for an actual price increase.
            return new DowngradeCredit(0);
        }
        BigDecimal remainingFraction = remainingFraction(account, now);
        long credit = prorate(currentPlanPrice - newPlanPrice, remainingFraction);
        return new DowngradeCredit(Math.max(0, credit));
    }

    private boolean hasActivePaidPeriod(TenantBillingAccount account, Instant now) {
        return account.getPlan() != BillingPlan.FREE
                && account.getCurrentPeriodStart() != null
                && account.getCurrentPeriodEnd() != null
                && now.isBefore(account.getCurrentPeriodEnd());
    }

    private BigDecimal remainingFraction(TenantBillingAccount account, Instant now) {
        long totalDays = Math.max(1, Duration.between(account.getCurrentPeriodStart(), account.getCurrentPeriodEnd()).toDays());
        long remainingDays = Math.max(0, Duration.between(now, account.getCurrentPeriodEnd()).toDays());
        return BigDecimal.valueOf(remainingDays).divide(BigDecimal.valueOf(totalDays), 10, RoundingMode.HALF_UP);
    }

    private long prorate(long amountPaise, BigDecimal fraction) {
        return BigDecimal.valueOf(amountPaise).multiply(fraction).setScale(0, RoundingMode.HALF_UP).longValueExact();
    }
}

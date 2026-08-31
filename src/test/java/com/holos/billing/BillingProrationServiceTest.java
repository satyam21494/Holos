package com.holos.billing;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;
import org.junit.jupiter.api.Test;

class BillingProrationServiceTest {

    private final BillingProrationService service = new BillingProrationService();

    @Test
    void aBrandNewAccountOnFreeIsChargedTheFullNewPlanPrice() {
        TenantBillingAccount account = new TenantBillingAccount("proration-new", BillingPlan.FREE, null);

        var charge = service.calculateUpgradeCharge(account, BillingPlan.STARTER, Instant.now());

        assertThat(charge.chargeBaseAmountPaise()).isEqualTo(BillingPlanPolicy.monthlyAmountPaise(BillingPlan.STARTER));
        assertThat(charge.creditAppliedPaise()).isZero();
    }

    @Test
    void upgradingExactlyHalfwayThroughACycleChargesRoughlyHalfTheDelta() {
        TenantBillingAccount account = new TenantBillingAccount("proration-halfway", BillingPlan.STARTER, "cust_1");
        Instant start = Instant.parse("2026-01-01T00:00:00Z");
        account.startNewBillingPeriod(start);
        Instant halfway = start.plusSeconds(15L * 86400); // 15 of 30 days elapsed

        var charge = service.calculateUpgradeCharge(account, BillingPlan.GROWTH, halfway);

        long fullDelta = BillingPlanPolicy.monthlyAmountPaise(BillingPlan.GROWTH) - BillingPlanPolicy.monthlyAmountPaise(BillingPlan.STARTER);
        long expectedHalf = Math.round(fullDelta * 0.5);
        // Within a few paise of exactly half -- day-granularity rounding, not exact fractional time.
        assertThat(charge.chargeBaseAmountPaise()).isBetween(expectedHalf - 200, expectedHalf + 200);
        assertThat(charge.chargeBaseAmountPaise()).isLessThan(BillingPlanPolicy.monthlyAmountPaise(BillingPlan.GROWTH));
    }

    @Test
    void availableCreditReducesTheChargeAndIsReportedAsApplied() {
        TenantBillingAccount account = new TenantBillingAccount("proration-credit", BillingPlan.FREE, null);
        account.addCredit(1_000_00);

        var charge = service.calculateUpgradeCharge(account, BillingPlan.STARTER, Instant.now());

        long fullPrice = BillingPlanPolicy.monthlyAmountPaise(BillingPlan.STARTER);
        assertThat(charge.creditAppliedPaise()).isEqualTo(1_000_00);
        assertThat(charge.chargeBaseAmountPaise()).isEqualTo(fullPrice - 1_000_00);
    }

    @Test
    void creditThatFullyCoversTheChargeLeavesNothingOwed() {
        TenantBillingAccount account = new TenantBillingAccount("proration-full-credit", BillingPlan.FREE, null);
        account.addCredit(BillingPlanPolicy.monthlyAmountPaise(BillingPlan.STARTER) + 500_00);

        var charge = service.calculateUpgradeCharge(account, BillingPlan.STARTER, Instant.now());

        assertThat(charge.chargeBaseAmountPaise()).isZero();
        // Never applies more credit than the charge actually needed.
        assertThat(charge.creditAppliedPaise()).isEqualTo(BillingPlanPolicy.monthlyAmountPaise(BillingPlan.STARTER));
    }

    @Test
    void aLateralOrDowngradeMoveThroughTheUpgradePathNeverProducesANegativeCharge() {
        TenantBillingAccount account = new TenantBillingAccount("proration-lateral", BillingPlan.GROWTH, "cust_2");
        account.startNewBillingPeriod(Instant.now());

        var charge = service.calculateUpgradeCharge(account, BillingPlan.STARTER, Instant.now());

        assertThat(charge.chargeBaseAmountPaise()).isZero();
    }

    @Test
    void downgradingMidCycleCreditsTheUnusedPortionOfTheHigherPlan() {
        TenantBillingAccount account = new TenantBillingAccount("proration-downgrade", BillingPlan.GROWTH, "cust_3");
        Instant start = Instant.parse("2026-01-01T00:00:00Z");
        account.startNewBillingPeriod(start);
        Instant halfway = start.plusSeconds(15L * 86400);

        var credit = service.calculateDowngradeCredit(account, BillingPlan.STARTER, halfway);

        long fullDelta = BillingPlanPolicy.monthlyAmountPaise(BillingPlan.GROWTH) - BillingPlanPolicy.monthlyAmountPaise(BillingPlan.STARTER);
        long expectedHalf = Math.round(fullDelta * 0.5);
        assertThat(credit.creditPaise()).isBetween(expectedHalf - 200, expectedHalf + 200);
        assertThat(credit.creditPaise()).isGreaterThan(0);
    }

    @Test
    void downgradingFromFreeCreditsNothing() {
        TenantBillingAccount account = new TenantBillingAccount("proration-from-free", BillingPlan.FREE, null);

        var credit = service.calculateDowngradeCredit(account, BillingPlan.STARTER, Instant.now());

        assertThat(credit.creditPaise()).isZero();
    }

    @Test
    void anUpgradeThroughTheDowngradePathCreditsNothing() {
        TenantBillingAccount account = new TenantBillingAccount("proration-upgrade-via-downgrade-path", BillingPlan.STARTER, "cust_4");
        account.startNewBillingPeriod(Instant.now());

        var credit = service.calculateDowngradeCredit(account, BillingPlan.GROWTH, Instant.now());

        assertThat(credit.creditPaise()).isZero();
    }

    @Test
    void aLapsedCycleIsTreatedAsNoActivePeriodToProrateAgainst() {
        TenantBillingAccount account = new TenantBillingAccount("proration-lapsed", BillingPlan.STARTER, "cust_5");
        account.startNewBillingPeriod(Instant.parse("2020-01-01T00:00:00Z")); // long since ended

        var charge = service.calculateUpgradeCharge(account, BillingPlan.GROWTH, Instant.now());

        assertThat(charge.chargeBaseAmountPaise()).isEqualTo(BillingPlanPolicy.monthlyAmountPaise(BillingPlan.GROWTH));
    }
}

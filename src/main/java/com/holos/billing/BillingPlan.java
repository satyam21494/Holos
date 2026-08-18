package com.holos.billing;

/**
 * The tier a tenant has self-selected. Purely a label today — there is no per-plan rate card or
 * entitlement enforcement wired to it yet (a real, separate, deferred piece of work), the same way
 * {@code UsageComponent} pricing itself does not exist in this codebase
 * ({@link com.holos.metering.UsageLedgerQueryService}'s own javadoc names that gap). The amount on
 * any given {@link BillingInvoice} is supplied explicitly by whoever generates it, not derived from
 * this enum.
 */
public enum BillingPlan {
    FREE,
    STARTER,
    GROWTH,
    ENTERPRISE
}

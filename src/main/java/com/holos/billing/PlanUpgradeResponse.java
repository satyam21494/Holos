package com.holos.billing;

/** {@code account} is {@code null} when {@code verified} is {@code false} — a signature mismatch
 * changes nothing about the tenant's billing account, only records the failed attempt in
 * {@code payment}. */
public record PlanUpgradeResponse(boolean verified, TenantBillingAccountResponse account, BillingPaymentEventResponse payment) {
}

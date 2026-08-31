package com.holos.billing;

/** {@code tenantId} is {@code null} only for {@link BillingReconciliationDiscrepancyType#MISSING_LOCALLY}
 * -- there is no local record to read a tenant id off of. */
public record BillingReconciliationDiscrepancy(
        String razorpayPaymentId,
        String tenantId,
        BillingReconciliationDiscrepancyType type,
        String description,
        long razorpayAmountPaise,
        Long localAmountPaise
) {
}

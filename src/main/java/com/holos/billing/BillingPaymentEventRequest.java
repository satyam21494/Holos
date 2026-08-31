package com.holos.billing;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

/** {@code amountPaise} is optional -- {@code null} for the admin-facing manual record path (which
 * predates tracking an amount at all) and for a signature-mismatch failure (no real payment
 * happened), populated by {@link BillingPlanUpgradeService} for a real succeeded payment so {@link
 * BillingRefundService} has something to refund against. */
public record BillingPaymentEventRequest(
        Long invoiceId,
        @NotBlank @Size(max = 40) String provider,
        @Size(max = 120) String providerPaymentId,
        @PositiveOrZero Long amountPaise,
        @NotNull BillingPaymentStatus status,
        @Size(max = 120) String failureCode,
        @Size(max = 500) String failureMessage
) {
}

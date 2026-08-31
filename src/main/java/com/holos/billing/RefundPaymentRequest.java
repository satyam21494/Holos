package com.holos.billing;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** {@code amountPaise} is optional — {@code null} refunds the payment's full recorded amount; a
 * value refunds only part of it (a genuine partial refund, which Razorpay itself supports). {@code
 * reason} is required — a refund with no reason on record is exactly the kind of gap {@link
 * BillingRefund} exists to close for the tenant's billing audit trail. */
public record RefundPaymentRequest(
        @NotNull Long paymentEventId,
        @Min(1) Long amountPaise,
        @NotBlank @Size(max = 500) String reason
) {
}

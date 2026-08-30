package com.holos.billing;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

/** The three fields Razorpay's checkout modal hands back on success (same as {@link
 * VerifyCheckoutPaymentRequest}), plus the {@code plan} the order was created for — the plan
 * actually applied on a verified signature is this field, not re-derived from the order, so it
 * must match what {@code /plan-upgrade/orders} returned or the tenant ends up on the wrong plan
 * despite a genuine payment. */
public record VerifyPlanUpgradeRequest(
        @NotNull BillingPlan plan,
        @NotBlank String razorpayOrderId,
        @NotBlank String razorpayPaymentId,
        @NotBlank String razorpaySignature
) {
}

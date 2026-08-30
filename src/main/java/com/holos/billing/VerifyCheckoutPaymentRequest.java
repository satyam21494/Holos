package com.holos.billing;

import jakarta.validation.constraints.NotBlank;

/** The three fields Razorpay's checkout modal hands back to the browser on a successful payment
 * (see {@code checkout.js}'s {@code handler} callback) — a missing one fails {@code @Valid}
 * validation before this ever reaches {@link CheckoutService}. */
public record VerifyCheckoutPaymentRequest(
        @NotBlank String razorpayOrderId,
        @NotBlank String razorpayPaymentId,
        @NotBlank String razorpaySignature
) {
}

package com.holos.billing;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

/** {@code amountPaise} floor of 100 is Razorpay's own minimum order amount (₹1), not an arbitrary
 * choice here. {@code currency} defaults to {@code INR} in {@link CheckoutService} when blank —
 * optional here since most callers of a standard checkout button only ever charge one currency.
 * {@code receipt} is genuinely optional on Razorpay's side too; passed through only if present. */
public record CreateCheckoutOrderRequest(
        @NotNull @Min(100) Long amountPaise,
        String currency,
        String receipt
) {
}

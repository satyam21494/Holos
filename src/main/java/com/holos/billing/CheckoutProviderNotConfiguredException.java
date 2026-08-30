package com.holos.billing;

/** Thrown when {@code agent.provider.billing} isn't {@code razorpay} — {@link
 * MockRazorpayGatewayPort} deliberately fabricates no order id, so there is nothing real for a
 * checkout modal to open against. See {@link CheckoutService#createOrder}. */
public class CheckoutProviderNotConfiguredException extends RuntimeException {

    public CheckoutProviderNotConfiguredException() {
        super("Razorpay is not configured (agent.provider.billing != razorpay) — no real order can be created");
    }
}

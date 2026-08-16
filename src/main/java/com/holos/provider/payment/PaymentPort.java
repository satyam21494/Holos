package com.holos.provider.payment;

/**
 * Charges or collects a payment. India default is Razorpay + BBPS (the utility bill-payment rail,
 * not a card processor); Global default is Stripe.
 */
public interface PaymentPort {

    PaymentResult charge(PaymentRequest request);
}

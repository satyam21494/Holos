package com.holos.billing;

public enum BillingCheckoutOrderStatus {
    /** Order created against Razorpay; not yet paid. */
    CREATED,
    /** A verified payment consumed this order to actually apply the plan change. */
    CONSUMED
}

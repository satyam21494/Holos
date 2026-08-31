package com.holos.billing;

public enum BillingReconciliationDiscrepancyType {
    /** A captured/refunded Razorpay payment with no matching local record at all -- real money
     * moved and Holos has no idea why (a missed webhook, a bug in the recording path). */
    MISSING_LOCALLY,
    /** Found locally, but the recorded amount doesn't match what Razorpay actually charged. */
    AMOUNT_MISMATCH,
    /** Razorpay shows a real refund against this payment that no local {@link BillingRefund} row
     * accounts for -- likely a refund issued by hand in the Razorpay dashboard rather than
     * through {@link BillingRefundService}. */
    UNRECORDED_REFUND
}

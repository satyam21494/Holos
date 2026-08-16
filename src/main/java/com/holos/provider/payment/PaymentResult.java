package com.holos.provider.payment;

public record PaymentResult(boolean success, String providerReference, String failureReason) {

    public static PaymentResult success(String providerReference) {
        return new PaymentResult(true, providerReference, null);
    }

    public static PaymentResult failure(String reason) {
        return new PaymentResult(false, null, reason);
    }
}

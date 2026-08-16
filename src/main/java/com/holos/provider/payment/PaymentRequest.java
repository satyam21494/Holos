package com.holos.provider.payment;

import java.math.BigDecimal;
import java.util.Objects;

public record PaymentRequest(String tenantId, String customerReference, BigDecimal amount, String currency) {

    public PaymentRequest {
        Objects.requireNonNull(tenantId, "tenantId");
        Objects.requireNonNull(customerReference, "customerReference");
        Objects.requireNonNull(amount, "amount");
        Objects.requireNonNull(currency, "currency");
        if (amount.signum() <= 0) {
            throw new IllegalArgumentException("Payment amount must be positive: " + amount);
        }
    }
}

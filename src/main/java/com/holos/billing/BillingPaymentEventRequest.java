package com.holos.billing;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record BillingPaymentEventRequest(
        Long invoiceId,
        @NotBlank @Size(max = 40) String provider,
        @Size(max = 120) String providerPaymentId,
        @NotNull BillingPaymentStatus status,
        @Size(max = 120) String failureCode,
        @Size(max = 500) String failureMessage
) {
}

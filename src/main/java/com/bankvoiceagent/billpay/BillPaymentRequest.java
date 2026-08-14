package com.bankvoiceagent.billpay;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record BillPaymentRequest(
        @NotBlank
        String customerId,

        @NotBlank
        @Size(max = 80)
        String authenticationSessionId,

        String callSessionId,

        @NotBlank
        String category,

        @Size(max = 60)
        String consumerReference
) {
}

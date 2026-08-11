package com.bankvoiceagent.balance;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record BalanceInquiryRequest(
        @NotBlank
        String customerId,

        @NotBlank
        @Size(max = 80)
        String authenticationSessionId,

        String callSessionId,

        @NotBlank
        @Size(max = 40)
        String accountType
) {
}

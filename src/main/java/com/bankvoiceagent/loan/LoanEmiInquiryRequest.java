package com.bankvoiceagent.loan;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record LoanEmiInquiryRequest(
        @NotBlank
        String customerId,

        @NotBlank
        @Size(max = 80)
        String authenticationSessionId,

        String callSessionId,

        @NotBlank
        @Size(max = 40)
        String loanType
) {
}

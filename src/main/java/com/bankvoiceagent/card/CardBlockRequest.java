package com.bankvoiceagent.card;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CardBlockRequest(
        @NotBlank
        String customerId,

        @NotBlank
        @Size(max = 80)
        String authenticationSessionId,

        String callSessionId,

        @NotBlank
        @Size(max = 280)
        String reason
) {
}

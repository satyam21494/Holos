package com.bankvoiceagent.industry.consumer;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record ConsumerServiceRequestRequest(
        @NotBlank
        @Size(max = 120)
        String customerReference,

        @NotNull
        ConsumerRequestType type,

        @NotBlank
        @Size(max = 1000)
        String summary,

        @Size(max = 160)
        String externalReference
) {
}

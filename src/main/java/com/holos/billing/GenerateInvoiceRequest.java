package com.holos.billing;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import java.time.Instant;

public record GenerateInvoiceRequest(
        @NotNull Instant periodStart,
        @NotNull Instant periodEnd,
        @PositiveOrZero long amountPaise,
        @NotBlank @Size(min = 3, max = 3) String currency,
        @NotBlank @Size(max = 300) String description
) {
}

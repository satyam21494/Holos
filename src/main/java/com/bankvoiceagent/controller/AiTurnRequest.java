package com.bankvoiceagent.controller;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record AiTurnRequest(
        @NotBlank
        @Size(max = 1000)
        String text
) {
}

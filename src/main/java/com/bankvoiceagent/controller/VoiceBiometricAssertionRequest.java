package com.bankvoiceagent.controller;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record VoiceBiometricAssertionRequest(
        @NotBlank
        @Size(max = 4096)
        String assertionToken
) {
}

package com.bankvoiceagent.controller;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

public record SecureOtpRequest(
        @NotBlank
        @Pattern(regexp = "\\d{6}", message = "otpCode must contain exactly six digits")
        String otpCode
) {
}

package com.bankvoiceagent.auth;

public record VoiceBiometricResult(
        boolean matched,
        String resultCode
) {
}

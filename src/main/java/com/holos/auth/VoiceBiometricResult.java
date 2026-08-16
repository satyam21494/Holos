package com.holos.auth;

public record VoiceBiometricResult(
        boolean matched,
        String resultCode
) {
}

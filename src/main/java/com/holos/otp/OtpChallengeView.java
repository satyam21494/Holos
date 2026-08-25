package com.holos.otp;

import java.time.Instant;
import java.util.List;

public record OtpChallengeView(
        String challengeId,
        String purpose,
        String maskedDestination,
        OtpChallengeStatus status,
        Instant expiresAt,
        int attempts,
        int maxAttempts,
        OtpAutofillMetadata autofill,
        List<OtpDeliveryView> deliveries
) {
    public record OtpDeliveryView(OtpChannel channel, String maskedDestination, OtpDeliveryStatus status, String providerMessageId, String errorCode) { }
}

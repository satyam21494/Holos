package com.bankvoiceagent.auth;

import java.time.Instant;

public record OtpChallenge(
        String challengeId,
        String maskedDestination,
        Instant expiresAt
) {
}

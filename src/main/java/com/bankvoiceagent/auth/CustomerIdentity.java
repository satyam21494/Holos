package com.bankvoiceagent.auth;

public record CustomerIdentity(
        String customerId,
        KycStatus kycStatus,
        String maskedOtpDestination,
        boolean active
) {
}

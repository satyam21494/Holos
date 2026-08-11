package com.bankvoiceagent.auth;

import java.time.Instant;

public record CustomerAuthenticationView(
        String authenticationId,
        String callSessionId,
        String customerId,
        KycStatus kycStatus,
        RiskLevel riskLevel,
        AuthenticationMethod requiredMethod,
        AuthenticationMethod verifiedMethod,
        AuthenticationStatus status,
        String maskedOtpDestination,
        int failedAttempts,
        int remainingAttempts,
        Instant expiresAt
) {

    public static CustomerAuthenticationView from(
            CustomerAuthenticationSession session,
            int maxAttempts
    ) {
        return new CustomerAuthenticationView(
                session.getAuthenticationId(),
                session.getCallSessionId(),
                session.getCustomerId(),
                session.getKycStatus(),
                session.getRiskLevel(),
                session.getRequiredMethod(),
                session.getVerifiedMethod(),
                session.getStatus(),
                session.getMaskedOtpDestination(),
                session.getFailedAttempts(),
                Math.max(0, maxAttempts - session.getFailedAttempts()),
                session.getExpiresAt()
        );
    }
}

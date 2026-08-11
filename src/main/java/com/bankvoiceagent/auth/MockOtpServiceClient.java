package com.bankvoiceagent.auth;

import com.bankvoiceagent.config.CustomerAuthProperties;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(name = "agent.customer-auth.provider", havingValue = "mock", matchIfMissing = true)
public class MockOtpServiceClient implements OtpServiceClient {

    private final CustomerAuthProperties properties;
    private final Map<String, Instant> challenges = new ConcurrentHashMap<>();

    public MockOtpServiceClient(CustomerAuthProperties properties) {
        this.properties = properties;
    }

    @Override
    public OtpChallenge sendOtp(String customerId, String purpose) {
        String challengeId = "otp_" + UUID.randomUUID();
        Instant expiresAt = Instant.now().plus(properties.getOtpTtl());
        challenges.put(challengeId, expiresAt);
        return new OtpChallenge(challengeId, "******4567", expiresAt);
    }

    @Override
    public boolean verifyOtp(String challengeId, String otpCode) {
        Instant expiresAt = challenges.get(challengeId);
        if (expiresAt == null || !Instant.now().isBefore(expiresAt)) {
            return false;
        }
        boolean verified = properties.getMockOtpCode().equals(otpCode);
        if (verified) {
            challenges.remove(challengeId);
        }
        return verified;
    }
}

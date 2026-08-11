package com.bankvoiceagent.auth;

import static com.bankvoiceagent.bankapi.BankApiJsonReader.requiredBoolean;
import static com.bankvoiceagent.bankapi.BankApiJsonReader.requiredInstant;
import static com.bankvoiceagent.bankapi.BankApiJsonReader.requiredText;

import com.bankvoiceagent.bankapi.CoreBankingHttpGateway;
import com.bankvoiceagent.config.BankApiProperties;
import com.fasterxml.jackson.databind.JsonNode;
import java.util.Map;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(name = "agent.customer-auth.provider", havingValue = "http")
public class HttpOtpServiceClient implements OtpServiceClient {

    private static final String SEND_OPERATION = "otp_send";
    private static final String VERIFY_OPERATION = "otp_verify";

    private final CoreBankingHttpGateway gateway;
    private final BankApiProperties properties;

    public HttpOtpServiceClient(CoreBankingHttpGateway gateway, BankApiProperties properties) {
        this.gateway = gateway;
        this.properties = properties;
    }

    @Override
    public OtpChallenge sendOtp(String customerId, String purpose) {
        JsonNode response = gateway.post(
                SEND_OPERATION,
                properties.getEndpoints().getOtpChallengePath(),
                Map.of("customerId", customerId),
                new OtpSendRequest(purpose, properties.getChannel()),
                Map.of()
        );
        BankApiProperties.Authentication mapping = properties.getResponseMapping().getAuthentication();
        return new OtpChallenge(
                requiredText(response, mapping.getOtpChallengeId(), SEND_OPERATION),
                requiredText(response, mapping.getOtpMaskedDestination(), SEND_OPERATION),
                requiredInstant(response, mapping.getOtpExpiresAt(), SEND_OPERATION)
        );
    }

    @Override
    public boolean verifyOtp(String challengeId, String otpCode) {
        JsonNode response = gateway.post(
                VERIFY_OPERATION,
                properties.getEndpoints().getOtpVerificationPath(),
                Map.of("challengeId", challengeId),
                new OtpVerificationRequest(otpCode, properties.getChannel()),
                Map.of()
        );
        return requiredBoolean(
                response,
                properties.getResponseMapping().getAuthentication().getOtpVerified(),
                VERIFY_OPERATION
        );
    }

    private record OtpSendRequest(String purpose, String channel) {
    }

    private record OtpVerificationRequest(String otpCode, String channel) {
    }
}

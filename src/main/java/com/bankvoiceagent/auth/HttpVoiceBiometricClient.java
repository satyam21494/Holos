package com.bankvoiceagent.auth;

import static com.bankvoiceagent.bankapi.BankApiJsonReader.requiredBoolean;
import static com.bankvoiceagent.bankapi.BankApiJsonReader.requiredText;

import com.bankvoiceagent.bankapi.CoreBankingHttpGateway;
import com.bankvoiceagent.config.BankApiProperties;
import com.fasterxml.jackson.databind.JsonNode;
import java.util.Map;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(name = "agent.customer-auth.provider", havingValue = "http")
public class HttpVoiceBiometricClient implements VoiceBiometricClient {

    private static final String OPERATION = "voice_biometric_verification";

    private final CoreBankingHttpGateway gateway;
    private final BankApiProperties properties;

    public HttpVoiceBiometricClient(CoreBankingHttpGateway gateway, BankApiProperties properties) {
        this.gateway = gateway;
        this.properties = properties;
    }

    @Override
    public VoiceBiometricResult verify(
            String customerId,
            String callSessionId,
            String assertionToken
    ) {
        JsonNode response = gateway.post(
                OPERATION,
                properties.getEndpoints().getVoiceBiometricPath(),
                Map.of("customerId", customerId),
                new VoiceBiometricRequest(callSessionId, assertionToken, properties.getChannel()),
                Map.of()
        );
        BankApiProperties.Authentication mapping = properties.getResponseMapping().getAuthentication();
        return new VoiceBiometricResult(
                requiredBoolean(response, mapping.getBiometricMatched(), OPERATION),
                requiredText(response, mapping.getBiometricResultCode(), OPERATION)
        );
    }

    private record VoiceBiometricRequest(
            String callSessionId,
            String assertionToken,
            String channel
    ) {
    }
}

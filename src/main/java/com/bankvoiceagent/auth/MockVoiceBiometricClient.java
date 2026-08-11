package com.bankvoiceagent.auth;

import com.bankvoiceagent.config.CustomerAuthProperties;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(name = "agent.customer-auth.provider", havingValue = "mock", matchIfMissing = true)
public class MockVoiceBiometricClient implements VoiceBiometricClient {

    private final CustomerAuthProperties properties;

    public MockVoiceBiometricClient(CustomerAuthProperties properties) {
        this.properties = properties;
    }

    @Override
    public VoiceBiometricResult verify(
            String customerId,
            String callSessionId,
            String assertionToken
    ) {
        boolean matched = properties.getMockVoiceBiometricAssertion().equals(assertionToken);
        return new VoiceBiometricResult(matched, matched ? "MATCHED" : "NOT_MATCHED");
    }
}

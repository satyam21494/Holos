package com.bankvoiceagent.auth;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(name = "agent.customer-auth.provider", havingValue = "mock", matchIfMissing = true)
public class MockDeviceRiskClient implements DeviceRiskClient {

    @Override
    public RiskAssessment assess(
            String customerId,
            String callSessionId,
            String deviceId,
            String channel
    ) {
        return new RiskAssessment(RiskLevel.LOW, "MOCK_LOW_RISK");
    }
}

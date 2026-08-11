package com.bankvoiceagent.auth;

import static com.bankvoiceagent.bankapi.BankApiJsonReader.requiredEnum;
import static com.bankvoiceagent.bankapi.BankApiJsonReader.requiredText;

import com.bankvoiceagent.bankapi.CoreBankingHttpGateway;
import com.bankvoiceagent.config.BankApiProperties;
import com.fasterxml.jackson.databind.JsonNode;
import java.util.Map;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(name = "agent.customer-auth.provider", havingValue = "http")
public class HttpDeviceRiskClient implements DeviceRiskClient {

    private static final String OPERATION = "device_risk_assessment";

    private final CoreBankingHttpGateway gateway;
    private final BankApiProperties properties;

    public HttpDeviceRiskClient(CoreBankingHttpGateway gateway, BankApiProperties properties) {
        this.gateway = gateway;
        this.properties = properties;
    }

    @Override
    public RiskAssessment assess(
            String customerId,
            String callSessionId,
            String deviceId,
            String channel
    ) {
        JsonNode response = gateway.post(
                OPERATION,
                properties.getEndpoints().getRiskAssessmentPath(),
                Map.of("customerId", customerId),
                new RiskRequest(callSessionId, deviceId, channel),
                Map.of()
        );
        BankApiProperties.Authentication mapping = properties.getResponseMapping().getAuthentication();
        return new RiskAssessment(
                requiredEnum(response, mapping.getRiskLevel(), RiskLevel.class, OPERATION),
                requiredText(response, mapping.getRiskReasonCode(), OPERATION)
        );
    }

    private record RiskRequest(String callSessionId, String deviceId, String channel) {
    }
}

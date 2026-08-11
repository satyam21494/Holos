package com.bankvoiceagent.card;

import static com.bankvoiceagent.bankapi.BankApiJsonReader.maskedReference;

import com.bankvoiceagent.bankapi.CoreBankingHttpGateway;
import com.bankvoiceagent.config.BankApiProperties;
import com.fasterxml.jackson.databind.JsonNode;
import java.util.Map;
import java.util.UUID;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(name = "agent.bank-api.provider", havingValue = "http")
public class HttpBankCardClient implements BankCardClient {

    private static final String OPERATION = "block_card";

    private final CoreBankingHttpGateway gateway;
    private final BankApiProperties properties;

    public HttpBankCardClient(CoreBankingHttpGateway gateway, BankApiProperties properties) {
        this.gateway = gateway;
        this.properties = properties;
    }

    @Override
    public String blockPrimaryCard(String customerId, String reason) {
        String operationReference = UUID.randomUUID().toString();
        CardBlockBankRequest request = new CardBlockBankRequest(
                reason,
                properties.getChannel(),
                operationReference
        );
        JsonNode response = gateway.post(
                OPERATION,
                properties.getEndpoints().getCardBlockPath(),
                Map.of("customerId", customerId),
                request,
                Map.of("Idempotency-Key", operationReference)
        );
        return maskedReference(
                response,
                properties.getResponseMapping().getCard().getMaskedCardReference(),
                OPERATION
        );
    }

    private record CardBlockBankRequest(
            String reason,
            String channel,
            String operationReference
    ) {
    }
}

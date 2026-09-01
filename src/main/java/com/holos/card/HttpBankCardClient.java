package com.holos.card;

import static com.holos.bankapi.BankApiJsonReader.maskedReference;

import com.holos.bankapi.CoreBankingHttpGateway;
import com.holos.config.BankApiProperties;
import com.fasterxml.jackson.databind.JsonNode;
import java.util.Map;
import java.util.UUID;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(name = "agent.bank-api.provider", havingValue = "http")
public class HttpBankCardClient implements BankCardClient {

    private static final String OPERATION = "block_card";
    private static final String UNBLOCK_OPERATION = "unblock_card";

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

    @Override
    public void unblockPrimaryCard(String customerId) {
        String operationReference = UUID.randomUUID().toString();
        CardUnblockBankRequest request = new CardUnblockBankRequest(properties.getChannel(), operationReference);
        gateway.post(
                UNBLOCK_OPERATION,
                properties.getEndpoints().getCardUnblockPath(),
                Map.of("customerId", customerId),
                request,
                Map.of("Idempotency-Key", operationReference)
        );
    }

    private record CardBlockBankRequest(
            String reason,
            String channel,
            String operationReference
    ) {
    }

    private record CardUnblockBankRequest(
            String channel,
            String operationReference
    ) {
    }
}

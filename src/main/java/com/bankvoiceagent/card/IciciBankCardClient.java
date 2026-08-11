package com.bankvoiceagent.card;

import static com.bankvoiceagent.bankapi.BankApiJsonReader.maskReference;
import static com.bankvoiceagent.bankapi.BankApiJsonReader.requiredBoolean;

import com.bankvoiceagent.bankapi.BankApiException;
import com.bankvoiceagent.bankapi.BankApiFailure;
import com.bankvoiceagent.bankapi.icici.IciciApiGateway;
import com.bankvoiceagent.bankapi.icici.IciciCustomerReference;
import com.bankvoiceagent.bankapi.icici.IciciCustomerReferenceResolver;
import com.bankvoiceagent.config.BankApiProperties;
import com.bankvoiceagent.config.IciciBankApiProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.databind.JsonNode;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Component;

@Primary
@Component
@ConditionalOnProperty(name = "agent.bank-api.vendor", havingValue = "icici")
public class IciciBankCardClient implements BankCardClient {

    private static final String OPERATION = "block_card";

    private final IciciApiGateway gateway;
    private final BankApiProperties bankApiProperties;
    private final IciciBankApiProperties iciciProperties;
    private final IciciCustomerReferenceResolver referenceResolver;

    public IciciBankCardClient(
            IciciApiGateway gateway,
            BankApiProperties bankApiProperties,
            IciciBankApiProperties iciciProperties,
            IciciCustomerReferenceResolver referenceResolver
    ) {
        this.gateway = gateway;
        this.bankApiProperties = bankApiProperties;
        this.iciciProperties = iciciProperties;
        this.referenceResolver = referenceResolver;
    }

    @Override
    public String blockPrimaryCard(String customerId, String reason) {
        IciciCustomerReference reference = referenceResolver.resolve(customerId, OPERATION);
        String cardNumber = reference.requiredCardNumber(OPERATION);
        JsonNode response = gateway.post(
                OPERATION,
                bankApiProperties.getEndpoints().getCardBlockPath(),
                iciciProperties.getServices().getCardBlock(),
                new BlockCardRequest(
                        cardNumber,
                        reference.requiredMobileNumber(OPERATION),
                        iciciProperties.getDefaults().getCardBlockMode(),
                        reference.requiredCardType(OPERATION)
                ),
                true
        );
        IciciBankApiProperties.Card mapping = iciciProperties.getResponseMapping().getCard();
        if (!requiredBoolean(response, mapping.getSuccess(), OPERATION)) {
            throw rejected(response, mapping);
        }
        return maskReference(cardNumber);
    }

    private BankApiException rejected(JsonNode response, IciciBankApiProperties.Card mapping) {
        Integer providerStatus = integerOrNull(response.at(mapping.getCode()));
        String providerMessage = textOrDefault(
                response.at(mapping.getMessage()),
                "ICICI rejected the card block request."
        );
        return new BankApiException(
                BankApiFailure.REJECTED,
                OPERATION,
                providerStatus,
                providerMessage,
                null
        );
    }

    private Integer integerOrNull(JsonNode value) {
        if (value.isIntegralNumber()) {
            return value.intValue();
        }
        if (value.isTextual()) {
            try {
                return Integer.valueOf(value.asText());
            } catch (NumberFormatException ignored) {
                return null;
            }
        }
        return null;
    }

    private String textOrDefault(JsonNode value, String fallback) {
        return value.isValueNode() && !value.asText().isBlank() ? value.asText() : fallback;
    }

    private record BlockCardRequest(
            @JsonProperty("cardNumber") String cardNumber,
            @JsonProperty("MobileNumber") String mobileNumber,
            @JsonProperty("block") String block,
            @JsonProperty("type") String type
    ) {
    }
}

package com.bankvoiceagent.auth;

import static com.bankvoiceagent.bankapi.BankApiJsonReader.requiredBoolean;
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
public class HttpCustomerIdentityClient implements CustomerIdentityClient {

    private static final String OPERATION = "customer_identity_lookup";

    private final CoreBankingHttpGateway gateway;
    private final BankApiProperties properties;

    public HttpCustomerIdentityClient(CoreBankingHttpGateway gateway, BankApiProperties properties) {
        this.gateway = gateway;
        this.properties = properties;
    }

    @Override
    public CustomerIdentity lookupByCaller(String callerPhoneNumber) {
        JsonNode response = gateway.get(
                OPERATION,
                properties.getEndpoints().getCustomerLookupPath(),
                Map.of(),
                Map.of(
                        properties.getEndpoints().getCustomerLookupCallerParameter(),
                        callerPhoneNumber
                )
        );
        BankApiProperties.Authentication mapping = properties.getResponseMapping().getAuthentication();
        return new CustomerIdentity(
                requiredText(response, mapping.getCustomerId(), OPERATION),
                requiredEnum(response, mapping.getKycStatus(), KycStatus.class, OPERATION),
                requiredText(response, mapping.getMaskedOtpDestination(), OPERATION),
                requiredBoolean(response, mapping.getActive(), OPERATION)
        );
    }
}

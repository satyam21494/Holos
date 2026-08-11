package com.bankvoiceagent.balance;

import static com.bankvoiceagent.bankapi.BankApiJsonReader.maskedReference;
import static com.bankvoiceagent.bankapi.BankApiJsonReader.requiredDecimal;
import static com.bankvoiceagent.bankapi.BankApiJsonReader.requiredText;

import com.bankvoiceagent.bankapi.CoreBankingHttpGateway;
import com.bankvoiceagent.config.BankApiProperties;
import com.fasterxml.jackson.databind.JsonNode;
import java.util.Map;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(name = "agent.bank-api.provider", havingValue = "http")
public class HttpBankAccountClient implements BankAccountClient {

    private static final String OPERATION = "balance_inquiry";

    private final CoreBankingHttpGateway gateway;
    private final BankApiProperties properties;

    public HttpBankAccountClient(CoreBankingHttpGateway gateway, BankApiProperties properties) {
        this.gateway = gateway;
        this.properties = properties;
    }

    @Override
    public AccountBalance getBalance(String customerId, String accountType) {
        JsonNode response = gateway.get(
                OPERATION,
                properties.getEndpoints().getBalancePath(),
                Map.of("customerId", customerId),
                Map.of(properties.getEndpoints().getBalanceAccountTypeParameter(), accountType)
        );
        BankApiProperties.Balance mapping = properties.getResponseMapping().getBalance();
        return new AccountBalance(
                maskedReference(response, mapping.getMaskedAccountNumber(), OPERATION),
                requiredDecimal(response, mapping.getAvailableBalance(), OPERATION),
                requiredDecimal(response, mapping.getLedgerBalance(), OPERATION),
                requiredText(response, mapping.getCurrency(), OPERATION)
        );
    }
}

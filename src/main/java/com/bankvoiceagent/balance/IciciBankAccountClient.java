package com.bankvoiceagent.balance;

import static com.bankvoiceagent.bankapi.BankApiJsonReader.maskReference;
import static com.bankvoiceagent.bankapi.BankApiJsonReader.requiredDecimal;

import com.bankvoiceagent.bankapi.icici.IciciApiGateway;
import com.bankvoiceagent.bankapi.icici.IciciCustomerReference;
import com.bankvoiceagent.bankapi.icici.IciciCustomerReferenceResolver;
import com.bankvoiceagent.config.BankApiProperties;
import com.bankvoiceagent.config.IciciBankApiProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.databind.JsonNode;
import java.math.BigDecimal;
import java.util.Locale;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Component;

@Primary
@Component
@ConditionalOnProperty(name = "agent.bank-api.vendor", havingValue = "icici")
public class IciciBankAccountClient implements BankAccountClient {

    private static final String OPERATION = "balance_inquiry";

    private final IciciApiGateway gateway;
    private final BankApiProperties bankApiProperties;
    private final IciciBankApiProperties iciciProperties;
    private final IciciCustomerReferenceResolver referenceResolver;

    public IciciBankAccountClient(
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
    public AccountBalance getBalance(String customerId, String accountType) {
        IciciCustomerReference reference = referenceResolver.resolve(customerId, OPERATION);
        String accountNumber = reference.requiredAccountNumber(OPERATION);
        JsonNode response = gateway.post(
                OPERATION,
                bankApiProperties.getEndpoints().getBalancePath(),
                iciciProperties.getServices().getBalance(),
                new CheckBalanceRequest(
                        providerAccountType(accountType),
                        reference.requiredMobileNumber(OPERATION),
                        accountNumber
                ),
                false
        );
        BigDecimal availableBalance = requiredDecimal(
                response,
                iciciProperties.getResponseMapping().getBalance().getAvailableBalance(),
                OPERATION
        );
        return new AccountBalance(
                maskReference(accountNumber),
                availableBalance,
                availableBalance,
                iciciProperties.getDefaults().getCurrency()
        );
    }

    private String providerAccountType(String accountType) {
        String normalized = accountType == null ? "" : accountType.toUpperCase(Locale.ROOT);
        if (normalized.contains("CREDIT") || "CC".equals(normalized)) {
            return "CC";
        }
        return iciciProperties.getDefaults().getDebitAccountType();
    }

    private record CheckBalanceRequest(
            @JsonProperty("Type") String type,
            @JsonProperty("MobileNumber") String mobileNumber,
            @JsonProperty("AccountNumber") String accountNumber
    ) {
    }
}

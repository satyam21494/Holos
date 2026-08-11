package com.bankvoiceagent.loan;

import static com.bankvoiceagent.bankapi.BankApiJsonReader.maskedReference;
import static com.bankvoiceagent.bankapi.BankApiJsonReader.requiredDate;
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
public class HttpBankLoanClient implements BankLoanClient {

    private static final String OPERATION = "loan_emi_inquiry";

    private final CoreBankingHttpGateway gateway;
    private final BankApiProperties properties;

    public HttpBankLoanClient(CoreBankingHttpGateway gateway, BankApiProperties properties) {
        this.gateway = gateway;
        this.properties = properties;
    }

    @Override
    public LoanEmiSnapshot getEmiSnapshot(String customerId, String loanType) {
        JsonNode response = gateway.get(
                OPERATION,
                properties.getEndpoints().getLoanEmiPath(),
                Map.of("customerId", customerId),
                Map.of(properties.getEndpoints().getLoanTypeParameter(), loanType)
        );
        BankApiProperties.Loan mapping = properties.getResponseMapping().getLoan();
        return new LoanEmiSnapshot(
                maskedReference(response, mapping.getMaskedLoanAccountNumber(), OPERATION),
                requiredText(response, mapping.getProductName(), OPERATION),
                requiredDecimal(response, mapping.getOutstandingPrincipal(), OPERATION),
                requiredDecimal(response, mapping.getNextEmiAmount(), OPERATION),
                requiredDate(
                        response,
                        mapping.getNextDueDate(),
                        mapping.getNextDueDateFormat(),
                        OPERATION
                ),
                requiredText(response, mapping.getCurrency(), OPERATION)
        );
    }
}

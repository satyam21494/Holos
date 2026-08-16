package com.holos.loan;

import static com.holos.bankapi.BankApiJsonReader.maskReference;
import static com.holos.bankapi.BankApiJsonReader.requiredDate;
import static com.holos.bankapi.BankApiJsonReader.requiredDecimal;
import static com.holos.bankapi.BankApiJsonReader.requiredText;

import com.holos.bankapi.icici.IciciApiGateway;
import com.holos.bankapi.icici.IciciCustomerReference;
import com.holos.bankapi.icici.IciciCustomerReferenceResolver;
import com.holos.config.BankApiProperties;
import com.holos.config.IciciBankApiProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.databind.JsonNode;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Component;

@Primary
@Component
@ConditionalOnProperty(name = "agent.bank-api.vendor", havingValue = "icici")
public class IciciBankLoanClient implements BankLoanClient {

    private static final String OPERATION = "loan_emi_inquiry";

    private final IciciApiGateway gateway;
    private final BankApiProperties bankApiProperties;
    private final IciciBankApiProperties iciciProperties;
    private final IciciCustomerReferenceResolver referenceResolver;

    public IciciBankLoanClient(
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
    public LoanEmiSnapshot getEmiSnapshot(String customerId, String loanType) {
        IciciCustomerReference reference = referenceResolver.resolve(customerId, OPERATION);
        String loanNumber = reference.requiredLoanNumber(loanType, OPERATION);
        JsonNode response = gateway.post(
                OPERATION,
                bankApiProperties.getEndpoints().getLoanEmiPath(),
                iciciProperties.getServices().getLoanDetails(),
                new LoanDetailsRequest(
                        reference.requiredLoanFsid(loanType, OPERATION),
                        loanNumber
                ),
                false
        );
        IciciBankApiProperties.Loan mapping = iciciProperties.getResponseMapping().getLoan();
        return new LoanEmiSnapshot(
                maskReference(loanNumber),
                requiredText(response, mapping.getProductName(), OPERATION),
                requiredDecimal(response, mapping.getOutstandingPrincipal(), OPERATION),
                requiredDecimal(response, mapping.getNextEmiAmount(), OPERATION),
                requiredDate(
                        response,
                        mapping.getNextDueDate(),
                        mapping.getNextDueDateFormat(),
                        OPERATION
                ),
                iciciProperties.getDefaults().getCurrency()
        );
    }

    private record LoanDetailsRequest(
            @JsonProperty("FSID") int fsid,
            @JsonProperty("LoanNumber") String loanNumber
    ) {
    }
}

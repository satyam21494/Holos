package com.bankvoiceagent.bankapi.icici;

import com.bankvoiceagent.bankapi.BankApiException;
import com.bankvoiceagent.bankapi.BankApiFailure;
import com.bankvoiceagent.config.IciciBankApiProperties;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(name = "agent.bank-api.vendor", havingValue = "icici")
public class ConfiguredIciciCustomerReferenceResolver implements IciciCustomerReferenceResolver {

    private final IciciBankApiProperties properties;

    public ConfiguredIciciCustomerReferenceResolver(IciciBankApiProperties properties) {
        this.properties = properties;
    }

    @Override
    public IciciCustomerReference resolve(String customerId, String operation) {
        IciciBankApiProperties.SandboxCustomer customer = properties.getSandboxCustomer();
        if (!customer.matches(customerId)) {
            throw new BankApiException(
                    BankApiFailure.CONFIGURATION,
                    operation,
                    "No ICICI sandbox customer reference is configured for this authenticated customer."
            );
        }
        return new IciciCustomerReference(
                customer.getMobileNumber(),
                customer.getAccountNumber(),
                customer.getCardNumber(),
                customer.getCardType(),
                customer.normalizedLoanType(),
                customer.getLoanFsid(),
                customer.getLoanNumber()
        );
    }
}

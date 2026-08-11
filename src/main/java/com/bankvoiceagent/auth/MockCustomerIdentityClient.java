package com.bankvoiceagent.auth;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(name = "agent.customer-auth.provider", havingValue = "mock", matchIfMissing = true)
public class MockCustomerIdentityClient implements CustomerIdentityClient {

    @Override
    public CustomerIdentity lookupByCaller(String callerPhoneNumber) {
        if (callerPhoneNumber == null
                || callerPhoneNumber.isBlank()
                || "unknown".equalsIgnoreCase(callerPhoneNumber)) {
            return new CustomerIdentity("unknown", KycStatus.UNKNOWN, "unavailable", false);
        }
        String digits = callerPhoneNumber.replaceAll("\\D", "");
        if (digits.length() < 4) {
            return new CustomerIdentity("unknown", KycStatus.UNKNOWN, "unavailable", false);
        }
        String suffix = digits.substring(Math.max(0, digits.length() - 10));
        String destinationSuffix = digits.substring(Math.max(0, digits.length() - 4));
        return new CustomerIdentity(
                "cust-" + suffix,
                KycStatus.VERIFIED,
                "******" + destinationSuffix,
                true
        );
    }
}

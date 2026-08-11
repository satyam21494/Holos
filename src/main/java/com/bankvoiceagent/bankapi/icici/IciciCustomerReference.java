package com.bankvoiceagent.bankapi.icici;

import com.bankvoiceagent.bankapi.BankApiException;
import com.bankvoiceagent.bankapi.BankApiFailure;

public record IciciCustomerReference(
        String mobileNumber,
        String accountNumber,
        String cardNumber,
        String cardType,
        String loanType,
        int loanFsid,
        String loanNumber
) {

    public String requiredMobileNumber(String operation) {
        return required(mobileNumber, "ICICI_SANDBOX_MOBILE_NUMBER", operation);
    }

    public String requiredAccountNumber(String operation) {
        return required(accountNumber, "ICICI_SANDBOX_ACCOUNT_NUMBER", operation);
    }

    public String requiredCardNumber(String operation) {
        return required(cardNumber, "ICICI_SANDBOX_CARD_NUMBER", operation);
    }

    public String requiredCardType(String operation) {
        return required(cardType, "ICICI_SANDBOX_CARD_TYPE", operation);
    }

    public String requiredLoanNumber(String requestedLoanType, String operation) {
        if (loanType == null || !loanType.equalsIgnoreCase(requestedLoanType)) {
            throw configuration(
                    operation,
                    "No ICICI sandbox loan reference is configured for loan type " + requestedLoanType + "."
            );
        }
        return required(loanNumber, "ICICI_SANDBOX_LOAN_NUMBER", operation);
    }

    public int requiredLoanFsid(String requestedLoanType, String operation) {
        requiredLoanNumber(requestedLoanType, operation);
        if (loanFsid < 1) {
            throw configuration(operation, "ICICI_SANDBOX_LOAN_FSID must be greater than zero.");
        }
        return loanFsid;
    }

    private static String required(String value, String propertyName, String operation) {
        if (value == null || value.isBlank()) {
            throw configuration(operation, propertyName + " is required for the ICICI sandbox adapter.");
        }
        return value;
    }

    private static BankApiException configuration(String operation, String message) {
        return new BankApiException(BankApiFailure.CONFIGURATION, operation, message);
    }
}

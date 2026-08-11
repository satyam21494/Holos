package com.bankvoiceagent.bankapi;

public class BankApiException extends RuntimeException {

    private final BankApiFailure failure;
    private final String operation;
    private final Integer providerStatus;

    public BankApiException(
            BankApiFailure failure,
            String operation,
            Integer providerStatus,
            String message,
            Throwable cause
    ) {
        super(message, cause);
        this.failure = failure;
        this.operation = operation;
        this.providerStatus = providerStatus;
    }

    public BankApiException(BankApiFailure failure, String operation, String message) {
        this(failure, operation, null, message, null);
    }

    public BankApiFailure getFailure() {
        return failure;
    }

    public String getOperation() {
        return operation;
    }

    public Integer getProviderStatus() {
        return providerStatus;
    }
}

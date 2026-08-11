package com.bankvoiceagent.auth;

public class CustomerAuthenticationException extends RuntimeException {

    private final String code;

    public CustomerAuthenticationException(String code, String message) {
        super(message);
        this.code = code;
    }

    public String getCode() {
        return code;
    }
}

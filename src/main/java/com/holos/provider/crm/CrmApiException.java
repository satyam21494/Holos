package com.holos.provider.crm;

public class CrmApiException extends RuntimeException {

    private final int statusCode;

    public CrmApiException(int statusCode, String message) {
        super(message);
        this.statusCode = statusCode;
    }

    public int getStatusCode() {
        return statusCode;
    }
}

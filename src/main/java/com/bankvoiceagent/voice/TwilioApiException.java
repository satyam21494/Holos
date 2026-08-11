package com.bankvoiceagent.voice;

public class TwilioApiException extends RuntimeException {

    private final int statusCode;

    public TwilioApiException(int statusCode, String message) {
        super(message);
        this.statusCode = statusCode;
    }

    public int getStatusCode() {
        return statusCode;
    }
}

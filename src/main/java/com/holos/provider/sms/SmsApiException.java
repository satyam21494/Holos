package com.holos.provider.sms;

public class SmsApiException extends RuntimeException {

    private final int statusCode;

    public SmsApiException(int statusCode, String message) {
        super(message);
        this.statusCode = statusCode;
    }

    public int getStatusCode() {
        return statusCode;
    }
}

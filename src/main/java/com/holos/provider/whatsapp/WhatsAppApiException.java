package com.holos.provider.whatsapp;

public class WhatsAppApiException extends RuntimeException {

    private final int statusCode;

    public WhatsAppApiException(int statusCode, String message) {
        super(message);
        this.statusCode = statusCode;
    }

    public int getStatusCode() {
        return statusCode;
    }
}

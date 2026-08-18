package com.holos.billing;

public class RazorpayApiException extends RuntimeException {

    private final int statusCode;

    public RazorpayApiException(int statusCode, String message) {
        super(message);
        this.statusCode = statusCode;
    }

    public int getStatusCode() {
        return statusCode;
    }
}

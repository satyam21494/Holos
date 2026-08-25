package com.holos.provider.plivo;

public class PlivoApiException extends RuntimeException {

    private final int statusCode;

    public PlivoApiException(int statusCode, String message) {
        super(message);
        this.statusCode = statusCode;
    }

    public PlivoApiException(String message, Throwable cause) {
        super(message, cause);
        this.statusCode = 0;
    }

    public int statusCode() {
        return statusCode;
    }
}

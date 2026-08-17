package com.holos.telephony;

public class ExotelApiException extends RuntimeException {

    private final int statusCode;

    public ExotelApiException(int statusCode, String message) {
        super(message);
        this.statusCode = statusCode;
    }

    public int getStatusCode() {
        return statusCode;
    }
}

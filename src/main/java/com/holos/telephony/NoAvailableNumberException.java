package com.holos.telephony;

public class NoAvailableNumberException extends RuntimeException {

    public NoAvailableNumberException(PhoneNumberSeries series) {
        super("No available number found in series " + series);
    }
}

package com.holos.provider.telephony;

/** Thrown when a step is attempted out of order -- e.g. submitting a sender id before the
 * Principal Entity is approved. */
public class DltRegistrationStateException extends RuntimeException {

    public DltRegistrationStateException(String message) {
        super(message);
    }
}

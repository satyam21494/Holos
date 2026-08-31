package com.holos.billing;

/** Wraps a real {@code jakarta.mail.MessagingException} from {@link SmtpEmailPort} -- a checked
 * exception has no business propagating through an interface ({@link EmailPort}) that doesn't
 * declare it. */
public class EmailDeliveryException extends RuntimeException {

    public EmailDeliveryException(String message, Throwable cause) {
        super(message, cause);
    }
}

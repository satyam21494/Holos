package com.bankvoiceagent.integration;

/**
 * Outbound notification boundary (SMS, email, push) for confirmations and follow-ups.
 *
 * <p>Implementations send template references and named parameters rather than free text, so a
 * model can never compose the body of a message that leaves the platform.
 */
public interface NotificationPort {

    NotificationResult send(NotificationRequest request);

    String providerName();
}

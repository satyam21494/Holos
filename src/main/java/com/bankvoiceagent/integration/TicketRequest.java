package com.bankvoiceagent.integration;

/**
 * @param description already-redacted; never the raw transcript
 * @param priority    LOW, NORMAL, HIGH, or URGENT
 */
public record TicketRequest(
        String tenantId,
        String customerReference,
        String sessionId,
        String subject,
        String description,
        String priority
) {
}

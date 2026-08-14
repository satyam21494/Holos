package com.bankvoiceagent.integration;

import java.time.Instant;

/**
 * @param summary already-redacted conversation summary; never the raw transcript
 */
public record CrmInteraction(
        String tenantId,
        String customerReference,
        String sessionId,
        String channel,
        String outcome,
        String summary,
        Instant occurredAt
) {
}

package com.bankvoiceagent.dashboard;

import com.bankvoiceagent.events.OutboxEvent;
import com.bankvoiceagent.events.OutboxEventStatus;
import java.time.Instant;

public record AuditLogRow(
        String eventId,
        String type,
        String aggregateId,
        OutboxEventStatus status,
        Instant occurredAt,
        Instant createdAt,
        String payloadJson
) {

    static AuditLogRow from(OutboxEvent event) {
        return new AuditLogRow(
                event.getEventId(),
                event.getType(),
                event.getAggregateId(),
                event.getStatus(),
                event.getOccurredAt(),
                event.getCreatedAt(),
                truncate(event.getPayloadJson(), 700)
        );
    }

    private static String truncate(String value, int limit) {
        if (value == null || value.length() <= limit) {
            return value;
        }
        return value.substring(0, limit - 3) + "...";
    }
}

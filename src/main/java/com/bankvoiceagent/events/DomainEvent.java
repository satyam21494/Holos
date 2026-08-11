package com.bankvoiceagent.events;

import java.time.Instant;
import java.util.Map;

public record DomainEvent(
        String type,
        String aggregateId,
        Instant occurredAt,
        Map<String, String> payload
) {

    public static DomainEvent now(String type, String aggregateId, Map<String, String> payload) {
        return new DomainEvent(type, aggregateId, Instant.now(), Map.copyOf(payload));
    }
}

package com.holos.events;

import java.time.Instant;

/**
 * One row bound for {@code holos_analytics.call_events} (see
 * {@code infra/analytics/clickhouse-init/001_call_events.sql}) — deliberately not {@link OutboxEvent}
 * itself, so {@link ClickHouseSinkClient} depends on a shape scoped to what ClickHouse actually
 * needs, not the full outbox row (its Kafka-delivery bookkeeping has no business crossing this
 * boundary).
 */
public record CallEventRow(
        String eventId,
        String tenantId,
        String callId,
        String eventType,
        Instant occurredAt,
        String payloadJson
) {

    static CallEventRow from(OutboxEvent event) {
        return new CallEventRow(
                event.getEventId(),
                event.getTenantId(),
                event.getAggregateId(),
                event.getType(),
                event.getOccurredAt(),
                event.getPayloadJson()
        );
    }
}

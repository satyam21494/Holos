package com.bankvoiceagent.conversation;

import java.time.Instant;
import java.util.Map;
import java.util.Objects;

/**
 * One normalised conversation event.
 *
 * @param eventId         platform-assigned id
 * @param tenantId        owning tenant; every event is tenant-scoped
 * @param sessionId       call session this belongs to
 * @param type            normalised type
 * @param sequence        monotonic per session, used to drop late and out-of-order provider events
 * @param providerEventId the provider's own id, retained for correlation and deduplication
 * @param occurredAt      provider-reported time of the event
 * @param attributes      small, already-redacted key/values; never raw audio or sensitive data
 */
public record ConversationEvent(
        String eventId,
        String tenantId,
        String sessionId,
        ConversationEventType type,
        long sequence,
        String providerEventId,
        Instant occurredAt,
        Map<String, String> attributes
) {

    public ConversationEvent {
        Objects.requireNonNull(tenantId, "tenantId");
        Objects.requireNonNull(sessionId, "sessionId");
        Objects.requireNonNull(type, "type");
        attributes = attributes == null ? Map.of() : Map.copyOf(attributes);
    }
}

package com.bankvoiceagent.conversation;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class ConversationEventDeduplicatorTest {

    private ConversationEventDeduplicator deduplicator;

    @BeforeEach
    void setUp() {
        deduplicator = new ConversationEventDeduplicator();
    }

    @Test
    void processesNewInOrderEvents() {
        assertThat(deduplicator.shouldProcess(event("call-1", 1, "p-1"))).isTrue();
        assertThat(deduplicator.shouldProcess(event("call-1", 2, "p-2"))).isTrue();
    }

    @Test
    void dropsARedeliveredProviderEvent() {
        assertThat(deduplicator.shouldProcess(event("call-1", 1, "p-1"))).isTrue();
        assertThat(deduplicator.shouldProcess(event("call-1", 2, "p-1"))).isFalse();
    }

    @Test
    void dropsLateAndOutOfOrderEventsAfterAReconnect() {
        assertThat(deduplicator.shouldProcess(event("call-1", 5, "p-5"))).isTrue();

        // A replay burst must not walk conversation state backwards.
        assertThat(deduplicator.shouldProcess(event("call-1", 3, "p-3"))).isFalse();
        assertThat(deduplicator.shouldProcess(event("call-1", 5, "p-5b"))).isFalse();
        assertThat(deduplicator.shouldProcess(event("call-1", 6, "p-6"))).isTrue();
    }

    @Test
    void tracksSessionsIndependently() {
        assertThat(deduplicator.shouldProcess(event("call-1", 9, "p-9"))).isTrue();

        // A different call starting at a lower sequence is unaffected.
        assertThat(deduplicator.shouldProcess(event("call-2", 1, "p-a"))).isTrue();
    }

    @Test
    void toleratesEventsWithNoProviderId() {
        assertThat(deduplicator.shouldProcess(event("call-1", 1, null))).isTrue();
        assertThat(deduplicator.shouldProcess(event("call-1", 2, ""))).isTrue();
        assertThat(deduplicator.shouldProcess(event("call-1", 2, ""))).isFalse();
    }

    @Test
    void releasingASessionForgetsIt() {
        assertThat(deduplicator.shouldProcess(event("call-1", 5, "p-5"))).isTrue();

        deduplicator.release("call-1");

        assertThat(deduplicator.shouldProcess(event("call-1", 1, "p-1"))).isTrue();
    }

    private ConversationEvent event(String sessionId, long sequence, String providerEventId) {
        return new ConversationEvent(
                "evt-" + sequence,
                "acme-bank",
                sessionId,
                ConversationEventType.MEDIA_RECEIVED,
                sequence,
                providerEventId,
                Instant.now(),
                Map.of()
        );
    }
}

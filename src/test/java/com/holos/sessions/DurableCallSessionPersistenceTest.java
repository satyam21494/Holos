package com.holos.sessions;

import static org.assertj.core.api.Assertions.assertThat;

import com.holos.domain.CallSession;
import java.time.Instant;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest
class DurableCallSessionPersistenceTest {

    @Autowired
    private DurableCallSessionPersistence persistence;

    @Autowired
    private CallSessionRepository sessionRepository;

    @Autowired
    private CallTranscriptEntryRepository transcriptEntryRepository;

    @BeforeEach
    void setUp() {
        transcriptEntryRepository.deleteAll();
        sessionRepository.deleteAll();
    }

    @Test
    void persistsActiveSessionTranscriptAndCompletedSnapshot() {
        CallSession session = new CallSession("durable-call-1", "+15551234567");
        session.appendRedactedTranscript("customer", "Please block my card");
        session.appendRedactedTranscript("agent", "I sent a one-time code.");

        persistence.saveActive(session);

        assertThat(sessionRepository.findBySessionId("durable-call-1")).isPresent();
        assertThat(transcriptEntryRepository.findBySessionIdOrderBySequenceNumberAsc("durable-call-1"))
                .hasSize(2);
        assertThat(persistence.findActive("durable-call-1"))
                .isPresent()
                .get()
                .satisfies(restored -> assertThat(restored.getRedactedTranscript()).hasSize(2));

        persistence.complete(session, Instant.now());

        assertThat(persistence.completedSnapshots(10))
                .extracting("sessionId")
                .contains("durable-call-1");
        assertThat(persistence.activeSnapshots())
                .extracting("sessionId")
                .doesNotContain("durable-call-1");
    }

    /** Proves the real wiring, not just {@link RedactedTextEncryptionConverter}'s own unit tests:
     * {@code saveMissingTranscriptEntries} calls {@code ensureConfigured()} before writing any
     * line, so a missing key surfaces here, at the service boundary, not as an opaque 500 from
     * inside Hibernate. */
    @Test
    void savingATranscriptWithoutAConfiguredEncryptionKeyFailsClosed() {
        String previousKey = System.getProperty("TRANSCRIPT_ENCRYPTION_KEY");
        System.clearProperty("TRANSCRIPT_ENCRYPTION_KEY");
        try {
            CallSession session = new CallSession("durable-call-no-key", "+15551234567");
            session.appendRedactedTranscript("customer", "Please block my card");

            assertThat(org.assertj.core.api.Assertions.catchThrowable(() -> persistence.saveActive(session)))
                    .isInstanceOf(TranscriptEncryptionUnavailableException.class);
            assertThat(transcriptEntryRepository.findBySessionIdOrderBySequenceNumberAsc("durable-call-no-key"))
                    .isEmpty();
        } finally {
            if (previousKey != null) {
                System.setProperty("TRANSCRIPT_ENCRYPTION_KEY", previousKey);
            }
        }
    }
}

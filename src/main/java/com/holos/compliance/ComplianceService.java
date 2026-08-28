package com.holos.compliance;

import com.holos.events.OutboxEventRepository;
import com.holos.sessions.CallRecordingMetadataRepository;
import com.holos.sessions.CallSessionRecord;
import com.holos.sessions.CallSessionRepository;
import com.holos.sessions.CallTranscriptEntryRepository;
import jakarta.persistence.EntityNotFoundException;
import java.time.Instant;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ComplianceService {

    private final CallSessionRepository callSessionRepository;
    private final CallTranscriptEntryRepository transcriptEntryRepository;
    private final CallRecordingMetadataRepository recordingMetadataRepository;
    private final OutboxEventRepository outboxEventRepository;

    public ComplianceService(
            CallSessionRepository callSessionRepository,
            CallTranscriptEntryRepository transcriptEntryRepository,
            CallRecordingMetadataRepository recordingMetadataRepository,
            OutboxEventRepository outboxEventRepository
    ) {
        this.callSessionRepository = callSessionRepository;
        this.transcriptEntryRepository = transcriptEntryRepository;
        this.recordingMetadataRepository = recordingMetadataRepository;
        this.outboxEventRepository = outboxEventRepository;
    }

    public ComplianceReport report() {
        return new ComplianceReport(
                Instant.now(),
                callSessionRepository.count(),
                callSessionRepository.countByRecordingConsentCaptured(true),
                callSessionRepository.countByEscalationRequired(true),
                callSessionRepository.countByLegalHold(true),
                callSessionRepository.countExpiredRetentionWithoutLegalHold(),
                transcriptEntryRepository.count(),
                transcriptEntryRepository.countByEncryptedStorage(true),
                transcriptEntryRepository.countExpiredRetention(),
                recordingMetadataRepository.count(),
                recordingMetadataRepository.countByConsentCaptured(true),
                recordingMetadataRepository.countByEncryptedStorage(true),
                CALL_RECORDING_CAPTURE_IMPLEMENTED,
                outboxEventRepository.countByImmutableHashIsNotNull(),
                outboxEventRepository.count()
        );
    }

    /**
     * Hardcoded {@code false}, not derived from any table: no code path today tells a telephony
     * provider to actually record a call, so there is no "captured this many, of a real total"
     * ratio to compute. Flip this to {@code true} only once real call recording is built (D4 in
     * {@code docs/production-launch-roadmap.md}) -- until then it exists purely so
     * {@link ComplianceReport#recordingMetadataEntries()} reading {@code 0} can't be misread as "no
     * recordings happened" instead of "recording isn't built."
     */
    private static final boolean CALL_RECORDING_CAPTURE_IMPLEMENTED = false;

    /**
     * Actually fulfills the export, not just timestamps that one was requested — the previously
     * open half of D2 in {@code docs/production-launch-roadmap.md}. Synchronous: DPDP requires
     * fulfillment within an SLA window, not that fulfillment be deferred, and there is no real
     * reason one call session's already-indexed data needs a background job to assemble. Still
     * marks {@code exportRequestedAt} on every row touched, same as before this fix, so the
     * compliance report's own counters and any future SLA-timing audit keep working unchanged.
     */
    @Transactional
    public DataSubjectExportResponse requestExport(String sessionId) {
        CallSessionRecord session = callSessionRepository.findBySessionId(sessionId)
                .orElseThrow(() -> new EntityNotFoundException("No call session for id: " + sessionId));

        Instant requestedAt = Instant.now();
        session.markExportRequested(requestedAt);

        var transcript = transcriptEntryRepository.findBySessionIdOrderBySequenceNumberAsc(sessionId);
        transcript.forEach(entry -> entry.markExportRequested(requestedAt));

        var recordings = recordingMetadataRepository.findBySessionIdOrderByCreatedAtDesc(sessionId);
        recordings.forEach(recording -> recording.markExportRequested(requestedAt));

        return DataSubjectExportResponse.from(session, transcript, recordings);
    }

    /**
     * Actually erases the personal data, not just timestamps that a request was received — the
     * other previously open half of D2. Refuses (via {@code markDeletionRequested} returning
     * {@code false}, unchanged from before this fix) when the session is under legal hold. On a
     * genuine deletion, every row's own {@code redact()} overwrites its real personal-data fields
     * with a fixed tombstone rather than deleting the row outright, the same "erase the content,
     * keep the audit trail" shape this codebase already uses for {@code OutboxEvent}'s own
     * immutability guarantee — see each entity's own {@code redact()}/{@code redactPii()} javadoc
     * for exactly what each one does and doesn't cover (recording deletion in particular: this
     * clears the pointer to the recording, not the underlying stored object, since no
     * storage-provider deletion client exists in this codebase).
     */
    @Transactional
    public int requestDeletion(String sessionId) {
        Instant requestedAt = Instant.now();
        int affected = 0;
        boolean sessionMarked = callSessionRepository.findBySessionId(sessionId)
                .map(session -> {
                    boolean accepted = session.markDeletionRequested(requestedAt);
                    if (accepted) {
                        session.redactPii();
                    }
                    return accepted;
                })
                .orElse(false);
        affected += sessionMarked ? 1 : 0;
        if (!sessionMarked) {
            return affected;
        }
        for (var entry : transcriptEntryRepository.findBySessionIdOrderBySequenceNumberAsc(sessionId)) {
            entry.markDeletionRequested(requestedAt);
            entry.redact();
            affected++;
        }
        for (var recording : recordingMetadataRepository.findBySessionIdOrderByCreatedAtDesc(sessionId)) {
            recording.markDeletionRequested(requestedAt);
            recording.redact();
            affected++;
        }
        return affected;
    }

    /** The other, previously-missing half of a real legal hold: a way to actually place one.
     * {@code actor} is resolved by {@code ComplianceController} via {@code AuthenticatedActor} —
     * this method trusts whatever string it's handed, the same "the caller enforces the
     * authenticity, the service trusts the call" split this codebase already uses elsewhere. */
    @Transactional
    public CallSessionRecord placeLegalHold(String sessionId, String reason, String actor) {
        CallSessionRecord session = callSessionRepository.findBySessionId(sessionId)
                .orElseThrow(() -> new EntityNotFoundException("No call session for id: " + sessionId));
        session.placeLegalHold(reason, actor, Instant.now());
        return session;
    }

    @Transactional
    public CallSessionRecord releaseLegalHold(String sessionId, String actor) {
        CallSessionRecord session = callSessionRepository.findBySessionId(sessionId)
                .orElseThrow(() -> new EntityNotFoundException("No call session for id: " + sessionId));
        session.releaseLegalHold(actor, Instant.now());
        return session;
    }
}

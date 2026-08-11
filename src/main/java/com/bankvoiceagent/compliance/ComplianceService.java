package com.bankvoiceagent.compliance;

import com.bankvoiceagent.events.OutboxEventRepository;
import com.bankvoiceagent.sessions.CallRecordingMetadataRepository;
import com.bankvoiceagent.sessions.CallSessionRepository;
import com.bankvoiceagent.sessions.CallTranscriptEntryRepository;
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
                outboxEventRepository.countByImmutableHashIsNotNull(),
                outboxEventRepository.count()
        );
    }

    @Transactional
    public int requestExport(String sessionId) {
        Instant requestedAt = Instant.now();
        int affected = 0;
        var session = callSessionRepository.findBySessionId(sessionId);
        session.ifPresent(value -> value.markExportRequested(requestedAt));
        affected += session.isPresent() ? 1 : 0;
        for (var entry : transcriptEntryRepository.findBySessionIdOrderBySequenceNumberAsc(sessionId)) {
            entry.markExportRequested(requestedAt);
            affected++;
        }
        for (var recording : recordingMetadataRepository.findBySessionIdOrderByCreatedAtDesc(sessionId)) {
            recording.markExportRequested(requestedAt);
            affected++;
        }
        return affected;
    }

    @Transactional
    public int requestDeletion(String sessionId) {
        Instant requestedAt = Instant.now();
        int affected = 0;
        boolean sessionMarked = callSessionRepository.findBySessionId(sessionId)
                .map(session -> session.markDeletionRequested(requestedAt))
                .orElse(false);
        affected += sessionMarked ? 1 : 0;
        if (!sessionMarked) {
            return affected;
        }
        for (var entry : transcriptEntryRepository.findBySessionIdOrderBySequenceNumberAsc(sessionId)) {
            entry.markDeletionRequested(requestedAt);
            affected++;
        }
        for (var recording : recordingMetadataRepository.findBySessionIdOrderByCreatedAtDesc(sessionId)) {
            recording.markDeletionRequested(requestedAt);
            affected++;
        }
        return affected;
    }
}

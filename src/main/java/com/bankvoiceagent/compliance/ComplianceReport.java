package com.bankvoiceagent.compliance;

import java.time.Instant;

public record ComplianceReport(
        Instant generatedAt,
        long totalCallSessions,
        long sessionsWithRecordingConsent,
        long escalatedSessions,
        long legalHoldSessions,
        long expiredRetentionSessions,
        long transcriptEntries,
        long encryptedTranscriptEntries,
        long expiredTranscriptEntries,
        long recordingMetadataEntries,
        long recordingsWithConsent,
        long encryptedRecordings,
        long immutableAuditEvents,
        long totalAuditEvents
) {
}

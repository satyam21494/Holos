package com.holos.compliance;

import java.time.Instant;

/**
 * {@code recordingMetadataEntries} and its siblings count rows in {@code CallRecordingMetadata} --
 * which only ever exist here because something called {@code CallRecordingService.ingest}, i.e. a
 * provider recording-complete webhook fired. Nothing in this codebase today tells Twilio/Exotel to
 * actually record a call (no {@code <Record>} TwiML verb, no Exotel recording flag on call setup),
 * so on a fresh deployment {@code recordingMetadataEntries} reads {@code 0} for the same reason a
 * disconnected sensor reads zero: not because nothing happened, but because nothing is watching.
 * {@code callRecordingCaptureImplemented} makes that distinction explicit rather than letting a
 * {@code 0} be misread as "clean baseline, no recordings occurred." See D4 in
 * {@code docs/production-launch-roadmap.md} for the real fix (build call recording) this field is
 * deliberately not standing in for.
 */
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
        boolean callRecordingCaptureImplemented,
        long immutableAuditEvents,
        long totalAuditEvents
) {
}

package com.holos.compliance;

import com.holos.sessions.CallListRowResponse;
import com.holos.sessions.CallRecordingMetadata;
import com.holos.sessions.CallTranscriptEntry;
import com.holos.sessions.TranscriptEntryResponse;
import java.time.Instant;
import java.util.List;

/**
 * The real payload behind a DPDP data-subject export request — before this existed,
 * {@code ComplianceService.requestExport} only timestamped that a request was received and
 * returned an affected-row count, with nothing anywhere that actually produced the data a data
 * principal is entitled to see (D2 in {@code docs/production-launch-roadmap.md}). This is that
 * data: everything Holos holds about one call session, in one response, fulfilled synchronously
 * at request time rather than deferred to a background job — DPDP requires fulfillment within an
 * SLA window, not that fulfillment be delayed, and there is no reason a single call session's data
 * (already indexed by {@code sessionId}) needs asynchronous processing to assemble.
 *
 * <p>{@code session}/{@code transcript} reuse {@link CallListRowResponse}/{@link TranscriptEntryResponse}
 * rather than duplicating those field mappings a second time — the same data a support operator
 * already sees on the call-history/transcript pages, not a separate export-only view of it.
 */
public record DataSubjectExportResponse(
        String sessionId,
        Instant exportedAt,
        CallListRowResponse session,
        List<TranscriptEntryResponse> transcript,
        List<RecordingSummary> recordings
) {

    public record RecordingSummary(
            String provider,
            String providerRecordingId,
            String storageUri,
            Long durationSeconds,
            boolean consentCaptured
    ) {
        public static RecordingSummary from(CallRecordingMetadata metadata) {
            return new RecordingSummary(
                    metadata.getProvider(),
                    metadata.getProviderRecordingId(),
                    metadata.getStorageUri(),
                    metadata.getDurationSeconds(),
                    metadata.isConsentCaptured()
            );
        }
    }

    public static DataSubjectExportResponse from(
            com.holos.sessions.CallSessionRecord session,
            List<CallTranscriptEntry> transcript,
            List<CallRecordingMetadata> recordings
    ) {
        return new DataSubjectExportResponse(
                session.getSessionId(),
                Instant.now(),
                CallListRowResponse.from(session),
                transcript.stream().map(TranscriptEntryResponse::from).toList(),
                recordings.stream().map(RecordingSummary::from).toList()
        );
    }
}

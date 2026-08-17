package com.holos.sessions;

import java.util.List;

/**
 * {@code text} is already redacted — {@link CallTranscriptEntry#getRedactedText()} is the only
 * form of a call's transcript this codebase ever persists; there is no raw-text column to
 * accidentally expose here.
 */
public record TranscriptResponse(String sessionId, String tenantId, List<TranscriptEntryResponse> entries) {

    public static TranscriptResponse from(String tenantId, String sessionId, List<CallTranscriptEntry> entries) {
        return new TranscriptResponse(sessionId, tenantId, entries.stream().map(TranscriptEntryResponse::from).toList());
    }
}

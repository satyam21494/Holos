package com.holos.sessions;

import java.time.Instant;

public record TranscriptEntryResponse(int sequenceNumber, String speaker, String text, Instant occurredAt) {

    public static TranscriptEntryResponse from(CallTranscriptEntry entry) {
        return new TranscriptEntryResponse(
                entry.getSequenceNumber(), entry.getSpeaker(), entry.getRedactedText(), entry.getCreatedAt());
    }
}

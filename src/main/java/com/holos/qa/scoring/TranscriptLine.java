package com.holos.qa.scoring;

import java.util.Objects;

/**
 * One numbered transcript line, the anchor "evidence linked to transcript offsets" cites against.
 * {@code sequenceNumber} is the same stable, per-session number
 * {@code CallTranscriptEntry.sequenceNumber} already assigns — not re-derived here, just carried
 * through, so an evidence citation can be checked against a real row rather than an opaque index.
 */
public record TranscriptLine(int sequenceNumber, String speaker, String text) {

    public TranscriptLine {
        Objects.requireNonNull(speaker, "speaker");
        Objects.requireNonNull(text, "text");
        if (sequenceNumber < 1) {
            throw new IllegalArgumentException("sequenceNumber must be at least 1.");
        }
        if (speaker.isBlank()) {
            throw new IllegalArgumentException("speaker must not be blank.");
        }
    }
}

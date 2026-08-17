package com.holos.qa.scoring;

import com.holos.qa.RubricCriterion;
import java.util.List;

/**
 * Bounded input for one scoring call.
 *
 * <p>{@code transcript} is already redacted (built from {@code call_transcript_entries}, which only
 * ever holds redacted text) and the gateway truncates it — by whole line, never mid-line, so a kept
 * line's own {@code sequenceNumber} always stays a valid evidence citation — before it leaves the
 * process, the same discipline {@code ExtractionEvaluationRequest} already applies to a plain
 * transcript string.
 *
 * @param transcript numbered transcript lines, in order
 * @param criteria   the closed set of criteria the provider must score against
 */
public record QaScoringRequest(List<TranscriptLine> transcript, List<RubricCriterion> criteria) {

    public QaScoringRequest {
        transcript = transcript == null ? List.of() : List.copyOf(transcript);
        criteria = criteria == null ? List.of() : List.copyOf(criteria);
    }
}

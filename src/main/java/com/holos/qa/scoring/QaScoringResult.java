package com.holos.qa.scoring;

import java.util.Map;

/**
 * The validated outcome of one scoring call: only criterion keys that were declared in the rubric,
 * each holding a score that both parsed within its own range and cited a real transcript line. A
 * criterion the provider did not answer, answered with an out-of-range score, or grounded in a
 * transcript line that doesn't exist simply has no entry here — a partial result, not a failure,
 * the same "discard, don't guess" handling {@code ExtractionResult} already applies to a
 * type-mismatched field value.
 */
public record QaScoringResult(Map<String, CriterionResult> criterionResults) {

    public QaScoringResult {
        criterionResults = criterionResults == null ? Map.of() : Map.copyOf(criterionResults);
    }

    public static QaScoringResult empty() {
        return new QaScoringResult(Map.of());
    }
}

package com.holos.qa;

import java.util.Objects;

/**
 * One tenant-declared, weighted scoring criterion within a {@link ScoringRubric}.
 *
 * @param key      stable identifier for this criterion, referenced in a stored score
 * @param label    human-readable prompt, e.g. "Did the agent verify the customer's identity?"
 * @param weight   relative importance versus this rubric's other criteria; strictly positive.
 *                 Not required to sum to any particular total — the overall score is a weighted
 *                 average, so relative weight is all that matters, the same "closed vocabulary,
 *                 not a magic total" reasoning that keeps {@code SELECTOR} options an open list
 *                 rather than a fixed count
 * @param maxScore the top of this criterion's own scoring scale (e.g. 5 for a 0–5 scale); a scored
 *                 result must fall within {@code [0, maxScore]}
 */
public record RubricCriterion(String key, String label, double weight, int maxScore) {

    public RubricCriterion {
        Objects.requireNonNull(key, "key");
        Objects.requireNonNull(label, "label");
        if (key.isBlank()) {
            throw new IllegalArgumentException("Rubric criterion key must not be blank.");
        }
        if (label.isBlank()) {
            throw new IllegalArgumentException("Rubric criterion label must not be blank.");
        }
        if (weight <= 0) {
            throw new IllegalArgumentException("Criterion " + key + " weight must be positive.");
        }
        if (maxScore < 1) {
            throw new IllegalArgumentException("Criterion " + key + " maxScore must be at least 1.");
        }
    }
}

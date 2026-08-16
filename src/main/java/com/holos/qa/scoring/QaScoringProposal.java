package com.holos.qa.scoring;

import java.util.Map;

/**
 * A model's proposal for a whole rubric's worth of criteria at once — untrusted, unvalidated, keyed
 * by {@link com.holos.qa.RubricCriterion#key()}. {@link QaScoringGateway} is the only path by which
 * this may become a stored score.
 */
public record QaScoringProposal(Map<String, RawCriterionScore> scores) {

    public QaScoringProposal {
        scores = scores == null ? Map.of() : Map.copyOf(scores);
    }
}

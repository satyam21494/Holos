package com.holos.qa;

import java.util.HashSet;
import java.util.Set;
import org.springframework.stereotype.Component;

/**
 * Cross-criterion invariants a {@link ScoringRubric} must satisfy. Everything a single
 * {@link RubricCriterion} can check about itself — blank key/label, non-positive weight, a
 * sub-one max score — is already enforced at construction on that record; what is left here is
 * exactly the part that needs to see the whole criterion list at once, the same split
 * {@code ExtractionSchemaValidator} already draws against {@code AnalysisField}.
 */
@Component
public class RubricValidator {

    public void validate(ScoringRubric rubric) {
        if (rubric.criteria().isEmpty()) {
            throw new RubricValidationException("A rubric must declare at least one criterion.");
        }
        Set<String> seenKeys = new HashSet<>();
        for (RubricCriterion criterion : rubric.criteria()) {
            if (!seenKeys.add(criterion.key())) {
                throw new RubricValidationException("Duplicate criterion key: " + criterion.key());
            }
        }
    }
}

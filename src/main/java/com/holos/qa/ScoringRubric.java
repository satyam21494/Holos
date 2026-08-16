package com.holos.qa;

import java.util.List;

/**
 * The authored, JSON-serialized unit for a tenant's AI QA rubric — stored as
 * {@code qa_rubric.criteria_json} and run through {@link RubricValidator} before it is ever
 * persisted, the same "validate before a row is written" discipline
 * {@code PostCallAnalysisSchemaService} already applies to an {@code ExtractionSchema}.
 */
public record ScoringRubric(List<RubricCriterion> criteria) {

    public ScoringRubric {
        criteria = criteria == null ? List.of() : List.copyOf(criteria);
    }
}

package com.holos.qa;

import java.time.Instant;
import java.util.List;

public record QaRubricResponse(
        String rubricId,
        String name,
        String description,
        boolean enabled,
        List<RubricCriterion> criteria,
        Integer sampleRatePercent,
        Integer minDurationSeconds,
        Instant samplingEffectiveFrom,
        Instant samplingEffectiveUntil,
        Instant createdAt
) {

    public static QaRubricResponse from(QaRubric rubric, List<RubricCriterion> criteria) {
        return new QaRubricResponse(
                rubric.getRubricId(),
                rubric.getName(),
                rubric.getDescription(),
                rubric.isEnabled(),
                criteria,
                rubric.getSampleRatePercent(),
                rubric.getMinDurationSeconds(),
                rubric.getSamplingEffectiveFrom(),
                rubric.getSamplingEffectiveUntil(),
                rubric.getCreatedAt()
        );
    }
}

package com.holos.qa;

import com.holos.qa.scoring.CriterionResult;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.Map;

public record QaResultResponse(
        String resultId,
        String sessionId,
        String rubricId,
        Map<String, CriterionResult> criterionResults,
        BigDecimal overallScore,
        Instant evaluatedAt
) {

    public static QaResultResponse from(QaResult result, Map<String, CriterionResult> criterionResults) {
        return new QaResultResponse(
                result.getResultId(),
                result.getSessionId(),
                result.getRubricId(),
                criterionResults,
                result.getOverallScore(),
                result.getEvaluatedAt()
        );
    }
}

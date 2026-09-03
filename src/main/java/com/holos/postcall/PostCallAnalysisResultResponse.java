package com.holos.postcall;

import java.time.Instant;
import java.util.Map;

public record PostCallAnalysisResultResponse(
        String resultId,
        String sessionId,
        String schemaId,
        Map<String, String> fieldValues,
        Instant evaluatedAt,
        boolean validationPassed
) {

    public static PostCallAnalysisResultResponse from(PostCallAnalysisResult result, Map<String, String> fieldValues) {
        return new PostCallAnalysisResultResponse(
                result.getResultId(),
                result.getSessionId(),
                result.getSchemaId(),
                fieldValues,
                result.getEvaluatedAt(),
                result.isValidationPassed()
        );
    }
}

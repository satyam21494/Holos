package com.holos.simulation;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.Instant;
import java.util.List;

public record SimulationResultResponse(
        String resultId,
        String runId,
        String testCaseId,
        String candidateVersionId,
        String baselineVersionId,
        boolean passed,
        Boolean baselinePassed,
        boolean regression,
        String expectedStatus,
        String actualStatus,
        String failureReason,
        List<SimulationTranscriptLine> transcript,
        List<SimulationTranscriptLine> baselineTranscript,
        long durationMs,
        Instant createdAt
) {
    public static SimulationResultResponse from(SimulationTestResult result, ObjectMapper objectMapper) {
        try {
            return new SimulationResultResponse(
                    result.getResultId(), result.getRunId(), result.getTestCaseId(), result.getCandidateVersionId(),
                    result.getBaselineVersionId(), result.isPassed(), result.getBaselinePassed(), result.isRegression(),
                    result.getExpectedStatus(), result.getActualStatus(), result.getFailureReason(),
                    objectMapper.readValue(result.getTranscriptJson(), new TypeReference<>() {}),
                    result.getBaselineTranscriptJson() == null ? List.of()
                            : objectMapper.readValue(result.getBaselineTranscriptJson(), new TypeReference<>() {}),
                    result.getDurationMs(), result.getCreatedAt());
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("Stored simulation transcript is invalid JSON", e);
        }
    }
}

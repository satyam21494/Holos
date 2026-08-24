package com.holos.simulation;

import java.time.Instant;

public record SimulationTestRunResponse(
        String runId,
        String tenantId,
        String agentId,
        String candidateVersionId,
        String baselineVersionId,
        SimulationRunStatus status,
        int totalCases,
        int passedCases,
        int failedCases,
        String failureMessage,
        Instant startedAt,
        Instant completedAt
) {
    public static SimulationTestRunResponse from(SimulationTestRun run) {
        return new SimulationTestRunResponse(
                run.getRunId(), run.getTenantId(), run.getAgentId(), run.getCandidateVersionId(),
                run.getBaselineVersionId(), run.getStatus(), run.getTotalCases(), run.getPassedCases(),
                run.getFailedCases(), run.getFailureMessage(), run.getStartedAt(), run.getCompletedAt());
    }
}

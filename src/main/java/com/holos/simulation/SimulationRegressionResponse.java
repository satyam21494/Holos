package com.holos.simulation;

import java.util.List;

public record SimulationRegressionResponse(
        String runId,
        String candidateVersionId,
        String baselineVersionId,
        int regressions,
        List<SimulationRegressionItem> results
) {
    public record SimulationRegressionItem(
            String resultId,
            String testCaseId,
            boolean candidatePassed,
            Boolean baselinePassed,
            boolean regression,
            String failureReason
    ) {
    }
}

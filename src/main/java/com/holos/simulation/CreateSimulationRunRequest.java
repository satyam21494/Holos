package com.holos.simulation;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.util.List;

public record CreateSimulationRunRequest(
        @NotBlank String agentId,
        @NotBlank String candidateVersionId,
        @Size(max = 80) String baselineVersionId,
        List<String> testCaseIds
) {
}

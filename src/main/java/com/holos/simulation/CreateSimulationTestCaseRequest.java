package com.holos.simulation;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;
import java.util.List;

public record CreateSimulationTestCaseRequest(
        @NotBlank String agentId,
        @NotBlank @Size(max = 200) String name,
        @Size(max = 1000) String description,
        @Size(max = 80) String personaId,
        @NotEmpty List<@Valid SimulationTurnSpec> turns
) {
}

package com.holos.simulation;

import java.util.List;

/** One deterministic caller turn and the assertions that make it pass. */
public record SimulationTurnSpec(
        String input,
        String expectedStatus,
        List<String> mustContain,
        List<String> mustNotContain
) {
    public SimulationTurnSpec {
        mustContain = mustContain == null ? List.of() : List.copyOf(mustContain);
        mustNotContain = mustNotContain == null ? List.of() : List.copyOf(mustNotContain);
    }
}

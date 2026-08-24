package com.holos.simulation;

public record SimulationTranscriptLine(
        String speaker,
        String text,
        String status,
        int turn,
        long latencyMs
) {
}

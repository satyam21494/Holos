package com.holos.agent;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Every turn the test session has run so far plus a per-node roll-up of them. The roll-up is
 * arithmetic over the turns above and nothing else: it describes <em>this</em> test session, so a
 * node that has not run yet has no entry rather than an estimated one.
 */
public record FlowTestTraceResponse(String testSessionId, List<FlowTurnTrace> turns, List<NodeSummary> nodes) {

    /**
     * @param runs          how many turns ran this node
     * @param rejected      how many of them ended {@code REJECTED}
     * @param handedOff     how many ended {@code HANDED_OFF}
     * @param averageLatencyMs mean server-side latency over those runs
     * @param maxLatencyMs  slowest single run
     */
    public record NodeSummary(
            String nodeId, String nodeLabel, int runs, int rejected, int handedOff, long averageLatencyMs, long maxLatencyMs
    ) {
    }

    public static FlowTestTraceResponse of(String testSessionId, List<FlowTurnTrace> turns) {
        Map<String, List<FlowTurnTrace>> byNode = new LinkedHashMap<>();
        for (FlowTurnTrace turn : turns) {
            byNode.computeIfAbsent(turn.nodeId(), id -> new java.util.ArrayList<>()).add(turn);
        }
        List<NodeSummary> summaries = byNode.values().stream().map(runs -> {
            long total = runs.stream().mapToLong(FlowTurnTrace::latencyMs).sum();
            return new NodeSummary(
                    runs.get(0).nodeId(),
                    runs.get(runs.size() - 1).nodeLabel(),
                    runs.size(),
                    (int) runs.stream().filter(run -> "REJECTED".equals(run.status())).count(),
                    (int) runs.stream().filter(run -> "HANDED_OFF".equals(run.status())).count(),
                    Math.round((double) total / runs.size()),
                    runs.stream().mapToLong(FlowTurnTrace::latencyMs).max().orElse(0)
            );
        }).toList();
        return new FlowTestTraceResponse(testSessionId, List.copyOf(turns), summaries);
    }
}

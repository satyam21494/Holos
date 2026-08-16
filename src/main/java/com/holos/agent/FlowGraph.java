package com.holos.agent;

import java.util.List;

/**
 * The authored, versioned unit for a {@link AgentType#CONVERSATION_FLOW} agent. Stored as JSON
 * (see {@code agent_version.graph_json}) and validated by {@link FlowGraphValidator} before it is
 * ever persisted — see that class for the phase-ordering invariant this exists to protect.
 */
public record FlowGraph(List<FlowNode> nodes, List<FlowEdge> edges) {

    public FlowGraph {
        nodes = nodes == null ? List.of() : List.copyOf(nodes);
        edges = edges == null ? List.of() : List.copyOf(edges);
    }
}

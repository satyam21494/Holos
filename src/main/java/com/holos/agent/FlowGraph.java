package com.holos.agent;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import java.util.List;

/**
 * The authored, versioned unit for a {@link AgentType#CONVERSATION_FLOW} agent. Stored as JSON
 * (see {@code agent_version.graph_json}) and validated by {@link FlowGraphValidator} before it is
 * ever persisted — see that class for the phase-ordering invariant this exists to protect.
 *
 * <p>{@code contractVersion} names which set of node/edge fields the graph was written against (see
 * {@link FlowNode}). A graph stored before the field existed deserializes to
 * {@value #CURRENT_CONTRACT_VERSION}, the contract those graphs were already written to, so no
 * migration is needed. A version this server does not know is refused by {@link FlowGraphValidator}
 * rather than run with some of its fields ignored.
 */
@JsonIgnoreProperties(ignoreUnknown = false)
public record FlowGraph(List<FlowNode> nodes, List<FlowEdge> edges, Integer contractVersion) {

    public static final int CURRENT_CONTRACT_VERSION = 1;

    public FlowGraph {
        nodes = nodes == null ? List.of() : List.copyOf(nodes);
        edges = edges == null ? List.of() : List.copyOf(edges);
        contractVersion = contractVersion == null ? CURRENT_CONTRACT_VERSION : contractVersion;
    }

    /** A graph written against the current contract. */
    public FlowGraph(List<FlowNode> nodes, List<FlowEdge> edges) {
        this(nodes, edges, CURRENT_CONTRACT_VERSION);
    }
}

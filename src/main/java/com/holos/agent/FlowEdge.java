package com.holos.agent;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.holos.workflow.WorkflowStatus;
import java.util.Objects;

/**
 * A directed transition between two {@link FlowNode} ids in a {@link FlowGraph}, optionally taken
 * only when the source node produced a particular {@link WorkflowStatus}.
 *
 * <p>{@code when} is what makes a graph a flow rather than a pipeline. Before it existed,
 * {@link FlowGraphValidator} capped every node at one outgoing edge, because
 * {@link FlowGraphInterpreter} evaluated no conditions and a second path would have been ambiguous
 * about which one ran — so a graph could not express "if the reading validates, submit it;
 * otherwise hand off to a person," which is the first thing anyone wants from a visual builder.
 *
 * <p>{@code null} means the edge is unconditional: it is taken for any status that advances the
 * flow, and it is the fallback when no status-specific edge matches. That is also what every edge
 * authored before this field existed deserializes to, so stored graphs keep their exact previous
 * behaviour without a migration.
 *
 * @param from the source node id
 * @param to   the target node id
 * @param when the source node's result status this edge is taken on, or {@code null} for "any"
 */
@JsonIgnoreProperties(ignoreUnknown = false)
public record FlowEdge(String from, String to, WorkflowStatus when) {

    public FlowEdge {
        Objects.requireNonNull(from, "from");
        Objects.requireNonNull(to, "to");
        if (from.isBlank() || to.isBlank()) {
            throw new IllegalArgumentException("FlowEdge endpoints must not be blank.");
        }
    }

    /** An unconditional edge — the shape every edge had before conditions existed. */
    public FlowEdge(String from, String to) {
        this(from, to, null);
    }

    /**
     * Whether this edge should be taken for {@code status}. An unconditional edge matches anything;
     * a conditional one matches only its own status.
     */
    public boolean matches(WorkflowStatus status) {
        return when == null || when == status;
    }
}

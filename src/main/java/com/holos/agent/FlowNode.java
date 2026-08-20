package com.holos.agent;

import com.holos.workflow.WorkflowPhase;
import java.util.Objects;

/**
 * One step in a {@link FlowGraph}. Every node names the {@link WorkflowPhase} it belongs to and the
 * built-in {@code LifecycleWorkflow} it invokes — a data-defined graph does not get to invent new
 * behaviour, only sequence existing, already-governed workflows.
 *
 * <p>Deliberately no "custom node" kind here yet. The plan calls for tenant-defined tool/webhook
 * nodes later (Stage 3); adding that placeholder now, before there is a real authorization story for
 * arbitrary tenant-supplied logic, would be exactly the kind of half-built path this codebase avoids
 * elsewhere.
 *
 * <p>{@code x}/{@code y} are the node's position on the authoring canvas. They carry no meaning at
 * run time — {@link FlowGraphInterpreter} never reads them — and exist only so a builder's layout
 * survives a save/load round trip. Before they existed, every load re-laid the graph left to right
 * in array order and silently discarded whatever arrangement the author had made. Both are nullable:
 * a graph authored by API rather than by canvas has no layout, and the editor falls back to the same
 * left-to-right placement it always used.
 *
 * @param id           unique within the graph; referenced by {@link FlowEdge}
 * @param phase        which stage of the pipeline this node belongs to
 * @param workflowKey  the built-in {@code LifecycleWorkflow.workflowKey()} this node invokes
 * @param x            canvas x position, or {@code null} when the graph carries no layout
 * @param y            canvas y position, or {@code null} when the graph carries no layout
 */
public record FlowNode(String id, WorkflowPhase phase, String workflowKey, Double x, Double y) {

    public FlowNode {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(phase, "phase");
        Objects.requireNonNull(workflowKey, "workflowKey");
        if (id.isBlank()) {
            throw new IllegalArgumentException("FlowNode id must not be blank.");
        }
        if (workflowKey.isBlank()) {
            throw new IllegalArgumentException("FlowNode workflowKey must not be blank.");
        }
    }

    /** A node with no stored layout — the shape every node had before positions existed. */
    public FlowNode(String id, WorkflowPhase phase, String workflowKey) {
        this(id, phase, workflowKey, null, null);
    }

    public FlowNode at(double x, double y) {
        return new FlowNode(id, phase, workflowKey, x, y);
    }
}

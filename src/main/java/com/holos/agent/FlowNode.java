package com.holos.agent;

import com.holos.workflow.WorkflowPhase;
import java.util.Objects;

/**
 * One step in a {@link FlowGraph}. Every node names the {@link WorkflowPhase} it belongs to and the
 * built-in {@code LifecycleWorkflow} it invokes — a data-defined graph does not get to invent new
 * behaviour, only sequence existing, already-governed workflows.
 *
 * <p>A node invokes either one registered lifecycle workflow or one governed tool. Tool nodes carry
 * the same phase metadata as workflow nodes so the graph validator can keep ordering and root rules
 * uniform while the runtime applies the tool authorization boundary before execution.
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
 * @param workflowKey  the built-in workflow key this node invokes, or {@code null} for a tool node
 * @param toolName     the registered/custom tool name this node invokes, or {@code null} for a workflow node
 * @param x            canvas x position, or {@code null} when the graph carries no layout
 * @param y            canvas y position, or {@code null} when the graph carries no layout
 */
public record FlowNode(
        String id,
        WorkflowPhase phase,
        String workflowKey,
        String toolName,
        Double x,
        Double y
) {

    public FlowNode {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(phase, "phase");
        if (id.isBlank()) {
            throw new IllegalArgumentException("FlowNode id must not be blank.");
        }
        if ((workflowKey == null || workflowKey.isBlank()) && (toolName == null || toolName.isBlank())) {
            throw new IllegalArgumentException("FlowNode must define a workflowKey or toolName.");
        }
        if (workflowKey != null && !workflowKey.isBlank() && toolName != null && !toolName.isBlank()) {
            throw new IllegalArgumentException("FlowNode cannot define both workflowKey and toolName.");
        }
    }

    /** A workflow node with a stored layout. */
    public FlowNode(String id, WorkflowPhase phase, String workflowKey, Double x, Double y) {
        this(id, phase, workflowKey, null, x, y);
    }

    /** A tool node with no stored layout. */
    public FlowNode(String id, WorkflowPhase phase, String workflowKey, String toolName) {
        this(id, phase, workflowKey, toolName, null, null);
    }

    /** A node with no stored layout — the shape every node had before positions existed. */
    public FlowNode(String id, WorkflowPhase phase, String workflowKey) {
        this(id, phase, workflowKey, null, null, null);
    }

    public FlowNode at(double x, double y) {
        return new FlowNode(id, phase, workflowKey, toolName, x, y);
    }

    public boolean isToolNode() {
        return toolName != null && !toolName.isBlank();
    }
}

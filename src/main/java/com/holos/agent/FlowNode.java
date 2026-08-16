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
 * @param id           unique within the graph; referenced by {@link FlowEdge}
 * @param phase        which stage of the pipeline this node belongs to
 * @param workflowKey  the built-in {@code LifecycleWorkflow.workflowKey()} this node invokes
 */
public record FlowNode(String id, WorkflowPhase phase, String workflowKey) {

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
}

package com.holos.agent;

import com.holos.workflow.WorkflowResult;
import java.util.Objects;

/**
 * What running one turn of a {@link FlowGraph} produced: the underlying node's own
 * {@link WorkflowResult} — exactly what a caller already knows how to speak and log for a
 * hand-coded workflow — plus where the conversation stands in the graph for the turn after this one.
 *
 * @param workflowResult the result of the node that actually ran this turn, unchanged
 * @param nextNodeId     which node a caller should resume at on the next turn; {@code null} once
 *                        {@code flowComplete} is true
 * @param flowComplete    true once there is nothing further for this graph to do — either the last
 *                        node completed with no successor, or the run was handed to a person
 */
public record FlowExecutionResult(WorkflowResult workflowResult, String nextNodeId, boolean flowComplete) {

    public FlowExecutionResult {
        Objects.requireNonNull(workflowResult, "workflowResult");
        if (flowComplete && nextNodeId != null) {
            throw new IllegalArgumentException("A complete flow cannot also carry a next node.");
        }
        if (!flowComplete && nextNodeId == null) {
            throw new IllegalArgumentException("An incomplete flow must carry the node to resume at.");
        }
    }
}

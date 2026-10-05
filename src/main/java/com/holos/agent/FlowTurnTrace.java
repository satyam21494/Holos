package com.holos.agent;

import java.util.List;

/**
 * What one test-session turn actually did, taken from the run itself rather than reconstructed
 * from the graph: which node ran, what it concluded, where the conversation goes next, and how long
 * the node took to run on the server.
 *
 * <p>Deliberately <em>names</em> the slots the node has collected so far and never their values:
 * a slot can be an account number or a meter reading, and a trace is shown in an editor that
 * outlives the call. {@code latencyMs} is wall-clock time around the node's own execution only (for a
 * tool node that includes the tool call); it does not include network time to the browser.
 *
 * @param turn             1-based position in this test session
 * @param nodeId           the node that ran
 * @param nodeLabel        its display name (author's label, else what it runs)
 * @param nodeKind         {@code "workflow"} or {@code "tool"}
 * @param toolName         the governed tool this node called, or {@code null} for a workflow node
 * @param status           the node's {@code WorkflowStatus} name
 * @param nextNodeId       where the next turn resumes, or {@code null} once the flow is complete
 * @param flowComplete     whether the flow finished on this turn
 * @param latencyMs        server-side run time for the node, in milliseconds
 * @param messageOverridden whether the caller heard the author's success/failure wording
 * @param slotNames        names of the slots captured in the session so far (values never exposed)
 */
public record FlowTurnTrace(
        int turn,
        String nodeId,
        String nodeLabel,
        String nodeKind,
        String toolName,
        String status,
        String nextNodeId,
        boolean flowComplete,
        long latencyMs,
        boolean messageOverridden,
        List<String> slotNames
) {

    public FlowTurnTrace {
        slotNames = slotNames == null ? List.of() : List.copyOf(slotNames);
    }
}

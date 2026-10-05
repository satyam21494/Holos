package com.holos.agent;

/** @param status the underlying {@code WorkflowStatus} name — {@code NEEDS_VERIFICATION} shown here
 * means exactly what {@link ConversationFlowRunner}'s own javadoc says: the node is parked waiting
 * for a step-up challenge this test surface does not implement, not that anything is broken.
 * @param trace what this turn actually ran; see {@link FlowTurnTrace}. */
public record FlowTestTurnResponse(String message, String status, boolean flowComplete, FlowTurnTrace trace) {
    public static FlowTestTurnResponse from(FlowExecutionResult result, FlowTurnTrace trace) {
        return new FlowTestTurnResponse(
                result.workflowResult().spokenMessage(),
                result.workflowResult().status().name(),
                result.flowComplete(),
                trace
        );
    }

    /** For callers that only need the spoken outcome. */
    public static FlowTestTurnResponse from(FlowExecutionResult result) {
        return from(result, null);
    }
}

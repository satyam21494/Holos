package com.holos.agent;

import com.holos.workflow.LifecycleWorkflow;
import com.holos.workflow.LifecycleWorkflowRegistry;
import com.holos.workflow.WorkflowContext;
import com.holos.workflow.WorkflowExecutor;
import com.holos.workflow.WorkflowResult;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.stereotype.Component;

/**
 * Runs one turn of a {@link FlowGraph}, deliberately by composing the existing
 * {@link WorkflowExecutor} rather than reimplementing it — the phase-ordering guarantee for the
 * node that actually runs comes entirely from that class, unchanged. This is the piece that makes
 * "agent as data" real: everything before this (the schema, {@link FlowGraphValidator}) exists to
 * produce a graph safe enough for this class to run without re-checking anything itself.
 *
 * <p><b>One node runs per call, never a silent chain of several.</b> When a node's
 * {@link WorkflowResult} is {@code COMPLETED} and has a successor, the interpreter advances its
 * notion of the current node for the <em>next</em> call — but this call still returns the result
 * the node that actually ran produced, exactly as a caller already knows how to speak and log it for
 * a single hand-coded workflow. Silently running several {@code act()} calls with nothing said to
 * the customer in between would be a UX problem and arguably a safety one; it is not something this
 * interpreter does.
 *
 * <p>{@code NEEDS_INPUT}/{@code NEEDS_VERIFICATION}/{@code NEEDS_CONFIRMATION}/{@code REJECTED} keep
 * the conversation on the same node — the same multi-turn-within-one-workflow pattern that already
 * exists for a single hand-coded run, just tracked one level up. {@code HANDED_OFF} ends the flow:
 * there is nothing left for the interpreter to run once a person has been brought in.
 *
 * <p>Not this class's job, and deliberately not built here: persisting which node a session is
 * currently on across real HTTP/WebSocket turns. That is the same kind of state
 * {@code CallSession.getPendingWorkflowKey()} already tracks for a single workflow, and wiring it in
 * belongs with the live-handler integration, not with proving the interpreter runs a graph correctly
 * in isolation.
 */
@Component
public class FlowGraphInterpreter {

    private final LifecycleWorkflowRegistry workflowRegistry;
    private final WorkflowExecutor workflowExecutor;

    public FlowGraphInterpreter(LifecycleWorkflowRegistry workflowRegistry, WorkflowExecutor workflowExecutor) {
        this.workflowRegistry = workflowRegistry;
        this.workflowExecutor = workflowExecutor;
    }

    /**
     * @param currentNodeId the node to resume at, as previously returned in a
     *                      {@link FlowExecutionResult#nextNodeId()}; {@code null} or blank starts a
     *                      new run at the graph's one validated root
     */
    public FlowExecutionResult run(FlowGraph graph, String currentNodeId, WorkflowContext context) {
        Map<String, FlowNode> nodesById = graph.nodes().stream()
                .collect(Collectors.toMap(FlowNode::id, node -> node));

        String nodeId = (currentNodeId == null || currentNodeId.isBlank()) ? resolveRoot(graph) : currentNodeId;
        FlowNode node = nodesById.get(nodeId);
        if (node == null) {
            throw new IllegalArgumentException("Node '" + nodeId + "' does not exist in this graph.");
        }

        LifecycleWorkflow workflow = workflowRegistry.find(node.workflowKey())
                .orElseThrow(() -> new IllegalStateException(
                        "Node " + nodeId + " references workflow key '" + node.workflowKey() + "', which is not "
                                + "registered. FlowGraphValidator should have refused this graph at save time."));

        WorkflowResult result = workflowExecutor.run(workflow, context);

        return switch (result.status()) {
            case COMPLETED -> {
                String successor = successorOf(graph, nodeId);
                yield successor == null
                        ? new FlowExecutionResult(result, null, true)
                        : new FlowExecutionResult(result, successor, false);
            }
            case HANDED_OFF -> new FlowExecutionResult(result, null, true);
            case NEEDS_INPUT, NEEDS_VERIFICATION, NEEDS_CONFIRMATION, REJECTED ->
                    new FlowExecutionResult(result, nodeId, false);
        };
    }

    private String successorOf(FlowGraph graph, String nodeId) {
        // At most one outgoing edge per node is enforced by FlowGraphValidator — findFirst is safe
        // precisely because a validated graph can never have a second one to find.
        return graph.edges().stream()
                .filter(edge -> edge.from().equals(nodeId))
                .map(FlowEdge::to)
                .findFirst()
                .orElse(null);
    }

    private String resolveRoot(FlowGraph graph) {
        Set<String> hasIncoming = graph.edges().stream().map(FlowEdge::to).collect(Collectors.toSet());
        return graph.nodes().stream()
                .map(FlowNode::id)
                .filter(id -> !hasIncoming.contains(id))
                .findFirst()
                .orElseThrow(() -> new IllegalStateException(
                        "Graph has no root node. FlowGraphValidator should have refused this graph at save time."));
    }
}

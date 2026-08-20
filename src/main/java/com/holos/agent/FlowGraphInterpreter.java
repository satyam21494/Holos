package com.holos.agent;

import com.holos.workflow.LifecycleWorkflow;
import com.holos.workflow.LifecycleWorkflowRegistry;
import com.holos.workflow.WorkflowContext;
import com.holos.workflow.WorkflowExecutor;
import com.holos.workflow.WorkflowResult;
import com.holos.workflow.WorkflowStatus;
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
 * <p><b>Branching.</b> {@link FlowEdge#when()} lets a node fan out by result status, which makes
 * "if it validates, submit; otherwise hand off" expressible — it was not, before.
 *
 * <p>An <em>unconditional</em> edge applies to {@code COMPLETED} only. That is precisely what a
 * plain edge meant before conditions existed, so every stored graph keeps its behaviour exactly.
 * {@code REJECTED} and {@code HANDED_OFF} route only on an edge that names them: letting a plain
 * edge catch those would silently redirect graphs whose author only ever drew the happy path, and
 * for {@code HANDED_OFF} it would quietly break the invariant that the interpreter stops once a
 * person is on the call.
 *
 * <p>{@code NEEDS_INPUT}/{@code NEEDS_VERIFICATION}/{@code NEEDS_CONFIRMATION} ignore edges
 * entirely: they are mid-turn states of a node that has not finished, so routing away would
 * abandon a live conversation.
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
        String explicitTarget = edgeFor(graph, nodeId, result.status());

        return switch (result.status()) {
            // COMPLETED is the only status an unconditional edge applies to. That is exactly what a
            // plain edge has always meant, so every graph authored before conditions existed keeps
            // its behaviour to the letter.
            case COMPLETED -> {
                String target = explicitTarget != null ? explicitTarget : unconditionalEdgeFrom(graph, nodeId);
                yield target == null
                        ? new FlowExecutionResult(result, null, true)
                        : new FlowExecutionResult(result, target, false);
            }

            // Routes only on an edge that names REJECTED. "Validation failed -> offer a callback" is
            // a real flow that could not be expressed before; letting a plain edge catch it instead
            // would silently redirect graphs whose author only ever meant the happy path.
            case REJECTED -> explicitTarget == null
                    ? new FlowExecutionResult(result, nodeId, false)
                    : new FlowExecutionResult(result, explicitTarget, false);

            // Same rule, and here it protects a real invariant rather than just intent: once a
            // person is on the call the interpreter stops. Only an edge explicitly naming
            // HANDED_OFF — an author deliberately modelling post-handoff work such as an AUDIT
            // node — continues, and a plain edge never does.
            case HANDED_OFF -> explicitTarget == null
                    ? new FlowExecutionResult(result, null, true)
                    : new FlowExecutionResult(result, explicitTarget, false);

            // Mid-turn states of the *same* node — still collecting a slot, still waiting on
            // verification, still waiting on a yes. Routing away would abandon a conversation the
            // node has not finished, so these ignore edges entirely.
            case NEEDS_INPUT, NEEDS_VERIFICATION, NEEDS_CONFIRMATION ->
                    new FlowExecutionResult(result, nodeId, false);
        };
    }

    /** The edge out of {@code nodeId} that explicitly names {@code status}, if the author drew one.
     * {@link FlowGraphValidator} guarantees at most one per (node, status), so this never picks
     * arbitrarily from several. */
    private String edgeFor(FlowGraph graph, String nodeId, WorkflowStatus status) {
        return graph.edges().stream()
                .filter(edge -> edge.from().equals(nodeId) && edge.when() == status)
                .map(FlowEdge::to)
                .findFirst()
                .orElse(null);
    }

    private String unconditionalEdgeFrom(FlowGraph graph, String nodeId) {
        return graph.edges().stream()
                .filter(edge -> edge.from().equals(nodeId) && edge.when() == null)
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

package com.holos.agent;

import com.holos.workflow.LifecycleWorkflowRegistry;
import com.holos.workflow.WorkflowPhase;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.springframework.stereotype.Component;

/**
 * The invariant a data-defined graph has to re-earn (see docs/holos-rebuild-plan.md §8).
 *
 * <p>A hand-coded {@code LifecycleWorkflow} cannot express an out-of-order phase transition — its
 * method signatures make that structurally impossible, not merely checked. A JSON-authored
 * {@link FlowGraph} loses that for free the moment a graph becomes data instead of code, so it is
 * re-earned deliberately here, with the same "deterministic gate, not a convention" shape as
 * {@code ToolAuthorizationService}: a graph that violates phase ordering fails to save. It never
 * reaches a call.
 *
 * <p>The rule is narrower than "every edge must strictly advance": an edge may stay within the same
 * phase (several INTAKE nodes collecting different values in sequence, say) but may never move to an
 * earlier one. That alone does <em>not</em> forbid every cycle — two nodes in the same phase pointing
 * at each other never crosses a phase boundary, so it never trips the backward-edge check. A retry
 * ("ask again") is already handled at the {@code WorkflowResult}/{@code NEEDS_INPUT} level one layer
 * down, not by looping the graph itself, so a same-phase cycle is not a legitimate authoring pattern
 * here — it is rejected by a separate, explicit cycle check below, not assumed away.
 *
 * <p>Two further requirements exist specifically because {@link FlowGraphInterpreter} exists: it
 * needs exactly one well-defined place to start, and — since it does not yet evaluate branching
 * conditions on a {@code WorkflowResult}, that being real, unbuilt complexity rather than something
 * to fake — every node must have at most one outgoing edge. The validator and the interpreter must
 * never disagree about what a graph is allowed to look like; accepting a graph shape the interpreter
 * cannot correctly execute would be worse than rejecting it early.
 *
 * <p>Deliberately not validated here yet: unreachable/dead nodes past the first branch, and whether a
 * node's declared phase actually matches what its referenced workflow does internally (workflows do
 * not currently declare that as metadata). Those are real gaps, left for when the builder UI
 * (Stage 5) makes them visible to an author rather than only to a log line.
 */
@Component
public class FlowGraphValidator {

    private final LifecycleWorkflowRegistry workflowRegistry;

    public FlowGraphValidator(LifecycleWorkflowRegistry workflowRegistry) {
        this.workflowRegistry = workflowRegistry;
    }

    public void validate(FlowGraph graph) {
        if (graph.nodes().isEmpty()) {
            throw new FlowGraphValidationException("A conversation flow must have at least one node.");
        }

        Map<String, WorkflowPhase> phaseByNodeId = new HashMap<>();
        Set<String> seenIds = new HashSet<>();
        for (FlowNode node : graph.nodes()) {
            if (!seenIds.add(node.id())) {
                throw new FlowGraphValidationException("Duplicate node id: " + node.id());
            }
            if (workflowRegistry.find(node.workflowKey()).isEmpty()) {
                throw new FlowGraphValidationException(
                        "Node " + node.id() + " references an unknown workflow key '" + node.workflowKey()
                                + "'. Known keys: " + workflowRegistry.registeredKeys());
            }
            phaseByNodeId.put(node.id(), node.phase());
        }

        Map<String, Integer> outgoingCount = new HashMap<>();
        Set<String> hasIncoming = new HashSet<>();
        for (FlowEdge edge : graph.edges()) {
            WorkflowPhase fromPhase = phaseByNodeId.get(edge.from());
            if (fromPhase == null) {
                throw new FlowGraphValidationException("Edge references an unknown source node: " + edge.from());
            }
            WorkflowPhase toPhase = phaseByNodeId.get(edge.to());
            if (toPhase == null) {
                throw new FlowGraphValidationException("Edge references an unknown target node: " + edge.to());
            }
            if (toPhase.ordinal() < fromPhase.ordinal()) {
                throw new FlowGraphValidationException(
                        "Edge from " + edge.from() + " (" + fromPhase + ") to " + edge.to() + " (" + toPhase
                                + ") moves backward in phase order. A conversation flow may only advance "
                                + "through " + Arrays.toString(WorkflowPhase.values())
                                + " — the same order WorkflowExecutor already enforces for hand-coded workflows.");
            }
            int count = outgoingCount.merge(edge.from(), 1, Integer::sum);
            if (count > 1) {
                throw new FlowGraphValidationException(
                        "Node " + edge.from() + " has more than one outgoing edge. Branching is not yet "
                                + "supported — FlowGraphInterpreter does not evaluate conditions on a "
                                + "WorkflowResult, so a graph offering more than one path from a node would be "
                                + "ambiguous about which one runs.");
            }
            hasIncoming.add(edge.to());
        }

        detectCycle(graph);
        requireExactlyOneRoot(graph, hasIncoming);
    }

    /** {@link FlowGraphInterpreter} needs exactly one unambiguous place to start a new run. */
    private void requireExactlyOneRoot(FlowGraph graph, Set<String> hasIncoming) {
        List<String> roots = graph.nodes().stream()
                .map(FlowNode::id)
                .filter(id -> !hasIncoming.contains(id))
                .toList();
        if (roots.isEmpty()) {
            // Only reachable if detectCycle did not already reject the graph, but checked
            // explicitly rather than assumed, since the two checks protect different things.
            throw new FlowGraphValidationException("The graph has no node without an incoming edge, so it has no "
                    + "unambiguous starting point.");
        }
        if (roots.size() > 1) {
            throw new FlowGraphValidationException(
                    "The graph has more than one node with no incoming edge (" + roots
                            + "), so it has no unambiguous starting point. A conversation flow must have exactly "
                            + "one root.");
        }
    }

    /**
     * Same-phase edges pass the ordering check above without ever crossing a phase boundary, so a
     * cycle entirely within one phase needs its own check — plain DFS with the standard
     * white/gray/black colouring, since a graph this size never needs anything cleverer.
     */
    private void detectCycle(FlowGraph graph) {
        Map<String, List<String>> adjacency = new HashMap<>();
        for (FlowNode node : graph.nodes()) {
            adjacency.put(node.id(), new ArrayList<>());
        }
        for (FlowEdge edge : graph.edges()) {
            adjacency.get(edge.from()).add(edge.to());
        }

        Set<String> visiting = new HashSet<>();
        Set<String> done = new HashSet<>();
        for (FlowNode node : graph.nodes()) {
            if (!done.contains(node.id())) {
                detectCycle(node.id(), adjacency, visiting, done);
            }
        }
    }

    private void detectCycle(String nodeId, Map<String, List<String>> adjacency, Set<String> visiting, Set<String> done) {
        visiting.add(nodeId);
        for (String next : adjacency.get(nodeId)) {
            if (visiting.contains(next)) {
                throw new FlowGraphValidationException(
                        "The graph contains a cycle reaching back to node " + next
                                + ". A conversation flow must be acyclic; a retry is expressed as a NEEDS_INPUT "
                                + "result, not a loop in the graph.");
            }
            if (!done.contains(next)) {
                detectCycle(next, adjacency, visiting, done);
            }
        }
        visiting.remove(nodeId);
        done.add(nodeId);
    }
}

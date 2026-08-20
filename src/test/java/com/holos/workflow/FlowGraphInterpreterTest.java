package com.holos.workflow;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.holos.agent.FlowEdge;
import com.holos.agent.FlowExecutionResult;
import com.holos.agent.FlowGraph;
import com.holos.agent.FlowGraphInterpreter;
import com.holos.agent.FlowNode;
import com.holos.domain.CustomerVerification;
import com.holos.industry.IndustryType;
import com.holos.tools.ToolAuthLevel;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.Test;

/**
 * Proves the actual behaviour a graph interpreter needs to get right: one node runs per call, a
 * completed node with a successor hands the conversation to it without silently running that
 * successor too, and every other outcome parks the conversation on the node that produced it.
 *
 * <p>Uses controllable stub workflows rather than real utilities ones — the point here is the
 * interpreter's transition logic, not any particular workflow's own auth/slot requirements, and a
 * stub whose result is fixed makes every scenario exact rather than incidental.
 */
class FlowGraphInterpreterTest {

    @Test
    void aSingleNodeGraphCompletesTheFlowWhenItsNodeCompletes() {
        StubWorkflow node = StubWorkflow.completed("n1");
        FlowGraphInterpreter interpreter = interpreterFor(node);
        FlowGraph graph = graphOf(new FlowNode("n1", WorkflowPhase.ACTION, "n1"));

        FlowExecutionResult result = interpreter.run(graph, null, context());

        assertThat(result.workflowResult()).isSameAs(node.fixedResult);
        assertThat(result.flowComplete()).isTrue();
        assertThat(result.nextNodeId()).isNull();
    }

    @Test
    void aNullCurrentNodeIdStartsAtTheGraphsRoot() {
        StubWorkflow root = StubWorkflow.completed("root");
        StubWorkflow tail = StubWorkflow.completed("tail");
        FlowGraphInterpreter interpreter = interpreterFor(root, tail);
        FlowGraph graph = graphOf(
                List.of(
                        new FlowNode("n1", WorkflowPhase.LOOKUP, "root"),
                        new FlowNode("n2", WorkflowPhase.ACTION, "tail")
                ),
                List.of(new FlowEdge("n1", "n2"))
        );

        FlowExecutionResult result = interpreter.run(graph, null, context());

        assertThat(result.workflowResult()).isSameAs(root.fixedResult);
    }

    @Test
    void aCompletedNodeWithASuccessorAdvancesButStillReturnsItsOwnResultThisTurn() {
        StubWorkflow first = StubWorkflow.completed("first");
        StubWorkflow second = StubWorkflow.completed("second");
        FlowGraphInterpreter interpreter = interpreterFor(first, second);
        FlowGraph graph = graphOf(
                List.of(
                        new FlowNode("n1", WorkflowPhase.LOOKUP, "first"),
                        new FlowNode("n2", WorkflowPhase.ACTION, "second")
                ),
                List.of(new FlowEdge("n1", "n2"))
        );

        FlowExecutionResult turnOne = interpreter.run(graph, null, context());

        // This turn's spoken result belongs to n1 — the interpreter never silently also ran n2.
        assertThat(turnOne.workflowResult()).isSameAs(first.fixedResult);
        assertThat(turnOne.flowComplete()).isFalse();
        assertThat(turnOne.nextNodeId()).isEqualTo("n2");

        FlowExecutionResult turnTwo = interpreter.run(graph, turnOne.nextNodeId(), context());

        assertThat(turnTwo.workflowResult()).isSameAs(second.fixedResult);
        assertThat(turnTwo.flowComplete()).isTrue();
        assertThat(turnTwo.nextNodeId()).isNull();
    }

    @Test
    void needsInputKeepsTheConversationOnTheSameNode() {
        StubWorkflow node = StubWorkflow.needsInput("n1");
        FlowGraphInterpreter interpreter = interpreterFor(node);
        FlowGraph graph = graphOf(new FlowNode("n1", WorkflowPhase.INTAKE, "n1"));

        FlowExecutionResult result = interpreter.run(graph, null, context());

        assertThat(result.flowComplete()).isFalse();
        assertThat(result.nextNodeId()).isEqualTo("n1");
    }

    @Test
    void rejectedKeepsTheConversationOnTheSameNode() {
        StubWorkflow node = StubWorkflow.rejected("n1");
        FlowGraphInterpreter interpreter = interpreterFor(node);
        FlowGraph graph = graphOf(new FlowNode("n1", WorkflowPhase.VALIDATION, "n1"));

        FlowExecutionResult result = interpreter.run(graph, null, context());

        assertThat(result.flowComplete()).isFalse();
        assertThat(result.nextNodeId()).isEqualTo("n1");
    }

    @Test
    void handedOffEndsTheFlowEvenThoughTheNodeHasASuccessor() {
        // A person is now handling this call; there is nothing left for the interpreter to run,
        // successor or not.
        StubWorkflow first = StubWorkflow.handedOff("first");
        StubWorkflow second = StubWorkflow.completed("second");
        FlowGraphInterpreter interpreter = interpreterFor(first, second);
        FlowGraph graph = graphOf(
                List.of(
                        new FlowNode("n1", WorkflowPhase.ACTION, "first"),
                        new FlowNode("n2", WorkflowPhase.RESULT, "second")
                ),
                List.of(new FlowEdge("n1", "n2"))
        );

        FlowExecutionResult result = interpreter.run(graph, null, context());

        assertThat(result.flowComplete()).isTrue();
        assertThat(result.nextNodeId()).isNull();
    }

    @Test
    void resumingAtAnExplicitNodeSkipsTheRoot() {
        StubWorkflow root = StubWorkflow.completed("root");
        StubWorkflow tail = StubWorkflow.needsInput("tail");
        FlowGraphInterpreter interpreter = interpreterFor(root, tail);
        FlowGraph graph = graphOf(
                List.of(
                        new FlowNode("n1", WorkflowPhase.LOOKUP, "root"),
                        new FlowNode("n2", WorkflowPhase.LOOKUP, "tail")
                ),
                List.of(new FlowEdge("n1", "n2"))
        );

        FlowExecutionResult result = interpreter.run(graph, "n2", context());

        // "root" never ran this call — only "tail"'s (NEEDS_INPUT) result came back.
        assertThat(result.workflowResult()).isSameAs(tail.fixedResult);
        assertThat(result.nextNodeId()).isEqualTo("n2");
    }

    @Test
    void anUnknownCurrentNodeIdIsRejected() {
        StubWorkflow node = StubWorkflow.completed("n1");
        FlowGraphInterpreter interpreter = interpreterFor(node);
        FlowGraph graph = graphOf(new FlowNode("n1", WorkflowPhase.ACTION, "n1"));

        assertThatThrownBy(() -> interpreter.run(graph, "does-not-exist", context()))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("does-not-exist");
    }

    // ---------- branching (FlowEdge.when) ----------

    /** The flow the graph could not express before conditions existed: validate, and on failure go
     * somewhere else entirely rather than re-asking the same node forever. */
    @Test
    void aRejectedNodeFollowsItsRejectedEdgeInsteadOfReRunningItself() {
        StubWorkflow check = StubWorkflow.rejected("check");
        StubWorkflow fallback = StubWorkflow.completed("fallback");
        FlowGraphInterpreter interpreter = interpreterFor(check, fallback);
        FlowGraph graph = graphOf(
                List.of(
                        new FlowNode("n1", WorkflowPhase.VALIDATION, "check"),
                        new FlowNode("n2", WorkflowPhase.HANDOFF, "fallback")
                ),
                List.of(new FlowEdge("n1", "n2", WorkflowStatus.REJECTED))
        );

        FlowExecutionResult result = interpreter.run(graph, null, context());

        assertThat(result.workflowResult()).isSameAs(check.fixedResult);
        assertThat(result.nextNodeId()).isEqualTo("n2");
        assertThat(result.flowComplete()).isFalse();
    }

    /** Without a matching edge, REJECTED keeps its pre-conditions behaviour exactly: re-run the
     * same node. This is what makes the change safe for every already-stored graph. */
    @Test
    void aRejectedNodeWithNoMatchingEdgeStillParksOnItself() {
        StubWorkflow check = StubWorkflow.rejected("check");
        StubWorkflow next = StubWorkflow.completed("next");
        FlowGraphInterpreter interpreter = interpreterFor(check, next);
        FlowGraph graph = graphOf(
                List.of(
                        new FlowNode("n1", WorkflowPhase.VALIDATION, "check"),
                        new FlowNode("n2", WorkflowPhase.ACTION, "next")
                ),
                List.of(new FlowEdge("n1", "n2", WorkflowStatus.COMPLETED))
        );

        FlowExecutionResult result = interpreter.run(graph, null, context());

        assertThat(result.nextNodeId()).isEqualTo("n1");
        assertThat(result.flowComplete()).isFalse();
    }

    @Test
    void aCompletedNodeFansOutToItsCompletedEdgeNotTheRejectedOne() {
        StubWorkflow check = StubWorkflow.completed("check");
        StubWorkflow happy = StubWorkflow.completed("happy");
        StubWorkflow sad = StubWorkflow.completed("sad");
        FlowGraphInterpreter interpreter = interpreterFor(check, happy, sad);
        FlowGraph graph = graphOf(
                List.of(
                        new FlowNode("n1", WorkflowPhase.VALIDATION, "check"),
                        new FlowNode("n2", WorkflowPhase.ACTION, "happy"),
                        new FlowNode("n3", WorkflowPhase.HANDOFF, "sad")
                ),
                List.of(
                        new FlowEdge("n1", "n2", WorkflowStatus.COMPLETED),
                        new FlowEdge("n1", "n3", WorkflowStatus.REJECTED)
                )
        );

        FlowExecutionResult result = interpreter.run(graph, null, context());

        assertThat(result.nextNodeId()).isEqualTo("n2");
    }

    /** A status-specific edge beats an unconditional one — an author writing both means the
     * specific edge for that case and the fallback for everything else. */
    @Test
    void aStatusSpecificEdgeWinsOverAnUnconditionalFallback() {
        StubWorkflow check = StubWorkflow.rejected("check");
        StubWorkflow fallback = StubWorkflow.completed("fallback");
        StubWorkflow specific = StubWorkflow.completed("specific");
        FlowGraphInterpreter interpreter = interpreterFor(check, fallback, specific);
        FlowGraph graph = graphOf(
                List.of(
                        new FlowNode("n1", WorkflowPhase.VALIDATION, "check"),
                        new FlowNode("n2", WorkflowPhase.ACTION, "fallback"),
                        new FlowNode("n3", WorkflowPhase.HANDOFF, "specific")
                ),
                List.of(
                        new FlowEdge("n1", "n2"),
                        new FlowEdge("n1", "n3", WorkflowStatus.REJECTED)
                )
        );

        FlowExecutionResult result = interpreter.run(graph, null, context());

        assertThat(result.nextNodeId()).isEqualTo("n3");
    }

    /** NEEDS_INPUT is a mid-turn state of a node still collecting a slot. Routing away on it would
     * abandon a live conversation, so edges are ignored entirely for it. */
    @Test
    void needsInputIgnoresEdgesEvenWhenOneMatchesTheStatus() {
        StubWorkflow collecting = StubWorkflow.needsInput("collecting");
        StubWorkflow elsewhere = StubWorkflow.completed("elsewhere");
        FlowGraphInterpreter interpreter = interpreterFor(collecting, elsewhere);
        FlowGraph graph = graphOf(
                List.of(
                        new FlowNode("n1", WorkflowPhase.INTAKE, "collecting"),
                        new FlowNode("n2", WorkflowPhase.ACTION, "elsewhere")
                ),
                List.of(new FlowEdge("n1", "n2", WorkflowStatus.NEEDS_INPUT))
        );

        FlowExecutionResult result = interpreter.run(graph, null, context());

        assertThat(result.nextNodeId()).isEqualTo("n1");
    }

    @Test
    void aHandedOffNodeCanRouteOnwardWhenAnEdgeSaysSoAndOtherwiseEndsTheFlow() {
        StubWorkflow handoff = StubWorkflow.handedOff("handoff");
        StubWorkflow audit = StubWorkflow.completed("audit");
        FlowGraphInterpreter routed = interpreterFor(handoff, audit);
        FlowGraph withEdge = graphOf(
                List.of(
                        new FlowNode("n1", WorkflowPhase.ACTION, "handoff"),
                        new FlowNode("n2", WorkflowPhase.AUDIT, "audit")
                ),
                List.of(new FlowEdge("n1", "n2", WorkflowStatus.HANDED_OFF))
        );

        FlowExecutionResult routedResult = routed.run(withEdge, null, context());
        assertThat(routedResult.nextNodeId()).isEqualTo("n2");
        assertThat(routedResult.flowComplete()).isFalse();

        FlowGraph withoutEdge = graphOf(new FlowNode("n1", WorkflowPhase.ACTION, "handoff"));
        FlowExecutionResult endedResult = interpreterFor(handoff).run(withoutEdge, null, context());
        assertThat(endedResult.flowComplete()).isTrue();
        assertThat(endedResult.nextNodeId()).isNull();
    }

    private FlowGraphInterpreter interpreterFor(StubWorkflow... workflows) {
        LifecycleWorkflowRegistry registry = new LifecycleWorkflowRegistry(List.of(workflows));
        registry.index();
        return new FlowGraphInterpreter(registry, new WorkflowExecutor(event -> { }));
    }

    private FlowGraph graphOf(FlowNode singleNode) {
        return new FlowGraph(List.of(singleNode), List.of());
    }

    private FlowGraph graphOf(List<FlowNode> nodes, List<FlowEdge> edges) {
        return new FlowGraph(nodes, edges);
    }

    private WorkflowContext context() {
        return new WorkflowContext("torrent-power", "call-1", "cust-1", CustomerVerification.VERIFIED, true, Map.of());
    }

    /** A workflow whose result is fixed at construction, so a test can assert on it by identity. */
    private static final class StubWorkflow implements LifecycleWorkflow {
        private final String key;
        final WorkflowResult fixedResult;

        private StubWorkflow(String key, WorkflowResult fixedResult) {
            this.key = key;
            this.fixedResult = fixedResult;
        }

        static StubWorkflow completed(String key) {
            return new StubWorkflow(key, WorkflowResult.completed("done", "ref-" + key, Map.of()));
        }

        static StubWorkflow needsInput(String key) {
            return new StubWorkflow(key, WorkflowResult.needsInput("more please", List.of("slot")));
        }

        static StubWorkflow rejected(String key) {
            return new StubWorkflow(key, WorkflowResult.rejected("that did not check out"));
        }

        static StubWorkflow handedOff(String key) {
            return new StubWorkflow(key, WorkflowResult.handedOff("connecting you now", WorkflowPhase.ACTION));
        }

        @Override
        public String workflowKey() {
            return key;
        }

        @Override
        public IndustryType industry() {
            return IndustryType.UTILITIES;
        }

        @Override
        public List<String> requiredSlots() {
            return List.of();
        }

        @Override
        public ToolAuthLevel requiredAuthLevel() {
            return ToolAuthLevel.NONE;
        }

        @Override
        public boolean requiresConfirmation() {
            return false;
        }

        @Override
        public Optional<WorkflowResult> lookup(WorkflowContext context) {
            // act() alone is enough to control every outcome this test needs, including COMPLETED —
            // lookup() is left at its empty default so every stub falls through to act() uniformly.
            return Optional.empty();
        }

        @Override
        public WorkflowResult act(WorkflowContext context) {
            return fixedResult;
        }

        @Override
        public String promptForSlot(String slotName) {
            return "please provide " + slotName;
        }
    }
}

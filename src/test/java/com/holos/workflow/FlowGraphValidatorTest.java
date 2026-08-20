package com.holos.workflow;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.holos.agent.FlowEdge;
import com.holos.agent.FlowGraph;
import com.holos.agent.FlowGraphValidationException;
import com.holos.agent.FlowGraphValidator;
import com.holos.agent.FlowNode;
import com.holos.industry.utilities.MockUtilityAccountClient;
import com.holos.industry.utilities.UtilityAccountClient;
import com.holos.industry.utilities.workflow.BillEnquiryWorkflow;
import com.holos.industry.utilities.workflow.MeterReadingSubmissionWorkflow;
import com.holos.industry.utilities.workflow.OutageReportWorkflow;
import com.holos.tenant.policy.TenantPolicyProperties;
import com.holos.tenant.policy.TenantPolicyProvider;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * The invariant this whole slice exists for: a graph that would run a workflow out of phase order
 * fails to save. Every test here proves something about that boundary — what is rejected, what is
 * allowed, and that the reasons given actually point at the real problem.
 */
class FlowGraphValidatorTest {

    private FlowGraphValidator validator;

    @BeforeEach
    void setUp() {
        UtilityAccountClient client = new MockUtilityAccountClient();
        TenantPolicyProvider policies = new TenantPolicyProvider(new TenantPolicyProperties());
        LifecycleWorkflowRegistry registry = new LifecycleWorkflowRegistry(List.of(
                new MeterReadingSubmissionWorkflow(client, policies),
                new BillEnquiryWorkflow(client, policies),
                new OutageReportWorkflow(client)));
        registry.index();
        validator = new FlowGraphValidator(registry);
    }

    @Test
    void aGraphThatOnlyAdvancesPhasesIsAccepted() {
        FlowGraph graph = new FlowGraph(
                List.of(
                        new FlowNode("n1", WorkflowPhase.INTAKE, "meter_reading_submission"),
                        new FlowNode("n2", WorkflowPhase.VALIDATION, "meter_reading_submission"),
                        new FlowNode("n3", WorkflowPhase.ACTION, "meter_reading_submission")
                ),
                List.of(new FlowEdge("n1", "n2"), new FlowEdge("n2", "n3"))
        );

        assertThatCode(() -> validator.validate(graph)).doesNotThrowAnyException();
    }

    /** The shape the old "at most one outgoing edge" rule made impossible: one node, two targets,
     * disambiguated by the status each edge names. */
    @Test
    void aNodeMayFanOutToADifferentTargetPerResultStatus() {
        FlowGraph graph = new FlowGraph(
                List.of(
                        new FlowNode("check", WorkflowPhase.VALIDATION, "meter_reading_submission"),
                        new FlowNode("submit", WorkflowPhase.ACTION, "meter_reading_submission"),
                        new FlowNode("escalate", WorkflowPhase.HANDOFF, "meter_reading_submission")
                ),
                List.of(
                        new FlowEdge("check", "submit", WorkflowStatus.COMPLETED),
                        new FlowEdge("check", "escalate", WorkflowStatus.REJECTED)
                )
        );

        assertThatCode(() -> validator.validate(graph)).doesNotThrowAnyException();
    }

    /** A conditional edge plus one unconditional fallback is still unambiguous. */
    @Test
    void aConditionalEdgeAlongsideAnUnconditionalFallbackIsAccepted() {
        FlowGraph graph = new FlowGraph(
                List.of(
                        new FlowNode("check", WorkflowPhase.VALIDATION, "meter_reading_submission"),
                        new FlowNode("submit", WorkflowPhase.ACTION, "meter_reading_submission"),
                        new FlowNode("escalate", WorkflowPhase.HANDOFF, "meter_reading_submission")
                ),
                List.of(
                        new FlowEdge("check", "submit"),
                        new FlowEdge("check", "escalate", WorkflowStatus.REJECTED)
                )
        );

        assertThatCode(() -> validator.validate(graph)).doesNotThrowAnyException();
    }

    /** The ambiguity the original one-edge rule existed to prevent, still prevented — now scoped to
     * a single status rather than banning fan-out outright. */
    @Test
    void twoEdgesClaimingTheSameStatusAreStillRejected() {
        FlowGraph graph = new FlowGraph(
                List.of(
                        new FlowNode("check", WorkflowPhase.VALIDATION, "meter_reading_submission"),
                        new FlowNode("a", WorkflowPhase.ACTION, "meter_reading_submission"),
                        new FlowNode("b", WorkflowPhase.ACTION, "meter_reading_submission")
                ),
                List.of(
                        new FlowEdge("check", "a", WorkflowStatus.COMPLETED),
                        new FlowEdge("check", "b", WorkflowStatus.COMPLETED)
                )
        );

        assertThatThrownBy(() -> validator.validate(graph))
                .isInstanceOf(FlowGraphValidationException.class)
                .hasMessageContaining("COMPLETED");
    }

    @Test
    void twoUnconditionalEdgesFromOneNodeAreStillRejected() {
        FlowGraph graph = new FlowGraph(
                List.of(
                        new FlowNode("check", WorkflowPhase.VALIDATION, "meter_reading_submission"),
                        new FlowNode("a", WorkflowPhase.ACTION, "meter_reading_submission"),
                        new FlowNode("b", WorkflowPhase.ACTION, "meter_reading_submission")
                ),
                List.of(new FlowEdge("check", "a"), new FlowEdge("check", "b"))
        );

        assertThatThrownBy(() -> validator.validate(graph))
                .isInstanceOf(FlowGraphValidationException.class)
                .hasMessageContaining("unconditional");
    }

    @Test
    void anEdgeStayingWithinTheSamePhaseIsAccepted() {
        // Two INTAKE nodes collecting different values in sequence is a real, legitimate shape.
        FlowGraph graph = new FlowGraph(
                List.of(
                        new FlowNode("ask-reading", WorkflowPhase.INTAKE, "meter_reading_submission"),
                        new FlowNode("ask-confirm", WorkflowPhase.INTAKE, "meter_reading_submission")
                ),
                List.of(new FlowEdge("ask-reading", "ask-confirm"))
        );

        assertThatCode(() -> validator.validate(graph)).doesNotThrowAnyException();
    }

    @Test
    void anEdgeThatMovesBackwardInPhaseIsRejected() {
        FlowGraph graph = new FlowGraph(
                List.of(
                        new FlowNode("act", WorkflowPhase.ACTION, "meter_reading_submission"),
                        new FlowNode("intake", WorkflowPhase.INTAKE, "meter_reading_submission")
                ),
                List.of(new FlowEdge("act", "intake"))
        );

        assertThatThrownBy(() -> validator.validate(graph))
                .isInstanceOf(FlowGraphValidationException.class)
                .hasMessageContaining("backward")
                .hasMessageContaining("act")
                .hasMessageContaining("intake");
    }

    @Test
    void actingBeforeConfirmingIsRejectedTheSameWayTheHandCodedExecutorWouldRefuseIt() {
        // The concrete case the whole invariant exists to prevent.
        FlowGraph graph = new FlowGraph(
                List.of(
                        new FlowNode("act", WorkflowPhase.ACTION, "meter_reading_submission"),
                        new FlowNode("confirm", WorkflowPhase.CONFIRMATION, "meter_reading_submission")
                ),
                List.of(new FlowEdge("confirm", "act"), new FlowEdge("act", "confirm"))
        );

        assertThatThrownBy(() -> validator.validate(graph))
                .isInstanceOf(FlowGraphValidationException.class)
                .hasMessageContaining("backward");
    }

    @Test
    void anUnknownWorkflowKeyIsRejectedAndTheMessageNamesTheRealOnes() {
        FlowGraph graph = new FlowGraph(
                List.of(new FlowNode("n1", WorkflowPhase.ACTION, "does_not_exist")),
                List.of()
        );

        assertThatThrownBy(() -> validator.validate(graph))
                .isInstanceOf(FlowGraphValidationException.class)
                .hasMessageContaining("does_not_exist")
                .hasMessageContaining("meter_reading_submission");
    }

    @Test
    void aDuplicateNodeIdIsRejected() {
        FlowGraph graph = new FlowGraph(
                List.of(
                        new FlowNode("n1", WorkflowPhase.INTAKE, "meter_reading_submission"),
                        new FlowNode("n1", WorkflowPhase.ACTION, "billing_inquiry")
                ),
                List.of()
        );

        assertThatThrownBy(() -> validator.validate(graph))
                .isInstanceOf(FlowGraphValidationException.class)
                .hasMessageContaining("Duplicate");
    }

    @Test
    void anEdgeToAnUnknownNodeIsRejected() {
        FlowGraph graph = new FlowGraph(
                List.of(new FlowNode("n1", WorkflowPhase.INTAKE, "meter_reading_submission")),
                List.of(new FlowEdge("n1", "does-not-exist"))
        );

        assertThatThrownBy(() -> validator.validate(graph))
                .isInstanceOf(FlowGraphValidationException.class)
                .hasMessageContaining("does-not-exist");
    }

    @Test
    void anEmptyGraphIsRejected() {
        assertThatThrownBy(() -> validator.validate(new FlowGraph(List.of(), List.of())))
                .isInstanceOf(FlowGraphValidationException.class)
                .hasMessageContaining("at least one node");
    }

    @Test
    void aGraphCannotFormACycleBecauseAnyCycleRequiresABackwardEdge() {
        // Not a separate rule — an emergent property of the backward-edge check, pinned explicitly
        // so it stays true if the validator is ever refactored.
        FlowGraph graph = new FlowGraph(
                List.of(
                        new FlowNode("n1", WorkflowPhase.INTAKE, "meter_reading_submission"),
                        new FlowNode("n2", WorkflowPhase.INTAKE, "meter_reading_submission")
                ),
                List.of(new FlowEdge("n1", "n2"), new FlowEdge("n2", "n1"))
        );

        assertThatThrownBy(() -> validator.validate(graph)).isInstanceOf(FlowGraphValidationException.class);
    }
}

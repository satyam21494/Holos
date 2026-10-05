package com.holos.agent;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.holos.domain.CallSession;
import com.holos.domain.CustomerVerification;
import com.holos.service.ConfirmationInterpreter;
import com.holos.workflow.LifecycleWorkflowRegistry;
import com.holos.workflow.WorkflowPhase;
import com.holos.workflow.WorkflowResult;
import com.holos.workflow.WorkflowStatus;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;

/**
 * Proves, with stubbed step outcomes, which statuses an authored message may replace. A real
 * workflow that reaches {@code REJECTED} needs specific customer data, so the routing statuses are
 * driven directly here and the end-to-end {@code COMPLETED} case lives in
 * {@link FlowTestSessionServiceTest}.
 */
class FlowAuthoredMessageTest {

    private static final String TENANT = "authored-message-tenant";

    private FlowExecutionResult run(FlowNode node, WorkflowResult outcome, String next, boolean complete) {
        AgentVersionRepository repository = mock(AgentVersionRepository.class);
        AgentVersionService versions = mock(AgentVersionService.class);
        FlowGraphInterpreter interpreter = mock(FlowGraphInterpreter.class);
        AgentVersion version = mock(AgentVersion.class);
        AgentDefinition definition = mock(AgentDefinition.class);
        when(definition.getTenantId()).thenReturn(TENANT);
        when(version.getAgentDefinition()).thenReturn(definition);
        when(version.getAgentType()).thenReturn(AgentType.CONVERSATION_FLOW);
        when(repository.findByVersionId("v1")).thenReturn(Optional.of(version));
        FlowGraph graph = new FlowGraph(List.of(node), List.of());
        when(versions.readGraph(version)).thenReturn(graph);
        when(interpreter.run(eq(graph), any(), any()))
                .thenReturn(new FlowExecutionResult(outcome, next, complete));

        ConversationFlowRunner runner = new ConversationFlowRunner(
                repository, versions, interpreter, mock(FlowGraphToolNodeExecutor.class),
                mock(LifecycleWorkflowRegistry.class), mock(ConfirmationInterpreter.class));
        CallSession session = new CallSession("call-1", "caller", TENANT);
        session.setVerification(CustomerVerification.VERIFIED);
        return runner.handleUtterance(session, "v1", "hello", "hello");
    }

    private FlowNode node(String success, String failure) {
        return new FlowNode("n", WorkflowPhase.INTAKE, "meter_reading_submission", null, null, null,
                "Step", success, failure);
    }

    @Test
    void aRejectedStepSpeaksTheAuthoredFailureWordingAndStillRoutesOnTheStatus() {
        FlowExecutionResult result = run(node("ok", "That did not look right."),
                WorkflowResult.rejected("The reading is lower than last time."), "n", false);

        assertThat(result.workflowResult().spokenMessage()).isEqualTo("That did not look right.");
        assertThat(result.workflowResult().status()).isEqualTo(WorkflowStatus.REJECTED);
        assertThat(result.messageOverridden()).isTrue();
        assertThat(result.ranNodeId()).isEqualTo("n");
        assertThat(result.nextNodeId()).isEqualTo("n");
    }

    @Test
    void aSuccessMessageIsNotUsedForARejection() {
        FlowExecutionResult result = run(node("All done!", null),
                WorkflowResult.rejected("The reading is lower than last time."), "n", false);

        assertThat(result.workflowResult().spokenMessage()).isEqualTo("The reading is lower than last time.");
        assertThat(result.messageOverridden()).isFalse();
    }

    @Test
    void aHandoffAndAnInputPromptAlwaysKeepTheStepsOwnWords() {
        FlowExecutionResult handoff = run(node("All done!", "Sorry about that."),
                WorkflowResult.handedOff("Connecting you to an agent.", WorkflowPhase.HANDOFF), null, true);
        FlowExecutionResult prompt = run(node("All done!", "Sorry about that."),
                WorkflowResult.needsInput("What is the reading?", List.of("meter_reading")), "n", false);

        assertThat(handoff.workflowResult().spokenMessage()).isEqualTo("Connecting you to an agent.");
        assertThat(handoff.messageOverridden()).isFalse();
        assertThat(prompt.workflowResult().spokenMessage()).isEqualTo("What is the reading?");
        assertThat(prompt.messageOverridden()).isFalse();
    }

    @Test
    void anAuthoredMessageNeverChangesAnythingButTheWording() {
        WorkflowResult original = WorkflowResult.completed("done", "ref-9", java.util.Map.of("k", "v"));
        FlowExecutionResult result = run(node("Custom!", null), original, null, true);

        assertThat(result.workflowResult().spokenMessage()).isEqualTo("Custom!");
        assertThat(result.workflowResult().status()).isEqualTo(original.status());
        assertThat(result.workflowResult().phaseReached()).isEqualTo(original.phaseReached());
        assertThat(result.workflowResult().reference()).isEqualTo("ref-9");
        assertThat(result.workflowResult().safePayload()).containsEntry("k", "v");
        assertThat(result.flowComplete()).isTrue();
    }
}

package com.holos.agent;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.holos.domain.CallSession;
import com.holos.domain.CustomerVerification;
import com.holos.workflow.WorkflowPhase;
import com.holos.workflow.WorkflowStatus;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

/**
 * Runs a real, multi-turn conversation through a genuine utilities workflow
 * ({@code meter_reading_submission}) wrapped in a one-node graph — proving the interpreter and
 * {@link ConversationFlowRunner} correctly drive slot capture and confirmation through real
 * {@link CallSession} state, not just that {@link FlowGraphInterpreter} transitions correctly in
 * isolation (already proved separately, with stubs, in {@code FlowGraphInterpreterTest}).
 */
@SpringBootTest
@Transactional
class ConversationFlowRunnerTest {

    private static final String TENANT = "torrent-power";

    @Autowired
    private ConversationFlowRunner runner;

    @Autowired
    private AgentVersionService agentVersionService;

    @Test
    void aFullMeterReadingConversationRunsThroughIntakeConfirmationAndCompletion() {
        AgentVersion version = meterReadingFlowVersion();
        CallSession session = verifiedSession("call-flow-1");

        // Turn 1: nothing collected yet — the node's own INTAKE check asks for the reading.
        FlowExecutionResult turnOne = runner.handleUtterance(session, version.getVersionId(), "", "");
        assertThat(turnOne.workflowResult().status()).isEqualTo(WorkflowStatus.NEEDS_INPUT);
        assertThat(session.getAwaitingSlot()).isEqualTo("meter_reading");
        assertThat(session.getPendingFlowNodeId()).isEqualTo("submit");

        // Turn 2: the reading is provided — validation passes (no prior reading to compare against
        // for a brand-new customer reference), and the workflow's own confirmation gate kicks in.
        FlowExecutionResult turnTwo = runner.handleUtterance(session, version.getVersionId(), "48900", "48900");
        assertThat(turnTwo.workflowResult().status()).isEqualTo(WorkflowStatus.NEEDS_CONFIRMATION);
        assertThat(session.getAwaitingSlot()).isNull();
        assertThat(session.isAwaitingFlowConfirmation()).isTrue();

        // Turn 3: the customer confirms — the same node re-runs, this time with customerConfirmed
        // true, reaches act(), and the one-node graph has no successor, so the flow completes.
        FlowExecutionResult turnThree = runner.handleUtterance(session, version.getVersionId(), "yes", "yes");
        assertThat(turnThree.workflowResult().status()).isEqualTo(WorkflowStatus.COMPLETED);
        assertThat(turnThree.workflowResult().spokenMessage()).contains("48900");
        assertThat(turnThree.flowComplete()).isTrue();
        assertThat(session.getPendingFlowNodeId()).isNull();
        assertThat(session.isAwaitingFlowConfirmation()).isFalse();
    }

    @Test
    void decliningConfirmationAsksAgainRatherThanActing() {
        AgentVersion version = meterReadingFlowVersion();
        CallSession session = verifiedSession("call-flow-2");
        runner.handleUtterance(session, version.getVersionId(), "", "");
        runner.handleUtterance(session, version.getVersionId(), "48900", "48900");

        FlowExecutionResult result = runner.handleUtterance(session, version.getVersionId(), "no", "no");

        // Declining is not the same as being unclear — but this runner's policy is the same for
        // both: nothing is acted on, and the node asks again rather than abandoning the run.
        assertThat(result.workflowResult().status()).isEqualTo(WorkflowStatus.NEEDS_CONFIRMATION);
        assertThat(result.flowComplete()).isFalse();
        assertThat(session.isAwaitingFlowConfirmation()).isTrue();
    }

    @Test
    void anUnrecognisedConfirmationReplyAsksAgainRatherThanGuessing() {
        AgentVersion version = meterReadingFlowVersion();
        CallSession session = verifiedSession("call-flow-3");
        runner.handleUtterance(session, version.getVersionId(), "", "");
        runner.handleUtterance(session, version.getVersionId(), "48900", "48900");

        FlowExecutionResult result = runner.handleUtterance(
                session, version.getVersionId(), "hmm not sure", "hmm not sure");

        assertThat(result.workflowResult().status()).isEqualTo(WorkflowStatus.NEEDS_CONFIRMATION);
    }

    @Test
    void anUnknownAgentVersionIsRejected() {
        CallSession session = verifiedSession("call-flow-4");

        assertThatThrownBy(() -> runner.handleUtterance(session, "ver_does-not-exist", "hi", "hi"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Unknown agent version");
    }

    @Test
    void aSinglePromptVersionIsRejected() {
        AgentDefinition agent = agentVersionService.createAgent(TENANT, "Prompt-only agent", "utilities");
        AgentVersion promptVersion = agentVersionService.createSinglePromptVersion(agent, "You are helpful.");
        CallSession session = verifiedSession("call-flow-5");

        assertThatThrownBy(() -> runner.handleUtterance(session, promptVersion.getVersionId(), "hi", "hi"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("SINGLE_PROMPT");
    }

    private AgentVersion meterReadingFlowVersion() {
        AgentDefinition agent = agentVersionService.createAgent(TENANT, "Meter reading agent", "utilities");
        FlowGraph graph = new FlowGraph(
                List.of(new FlowNode("submit", WorkflowPhase.INTAKE, "meter_reading_submission")),
                List.of()
        );
        return agentVersionService.createConversationFlowVersion(agent, graph);
    }

    private CallSession verifiedSession(String sessionId) {
        // CallSession's own constructor already derives a non-blank customerId from the phone
        // number/session id, which is all MockUtilityAccountClient needs — no separate
        // authentication round-trip required just to get a verified session for this test.
        CallSession session = new CallSession(sessionId, "+15551234567", TENANT);
        session.setVerification(CustomerVerification.VERIFIED);
        return session;
    }
}

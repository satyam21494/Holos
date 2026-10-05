package com.holos.agent;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.holos.workflow.WorkflowPhase;
import com.holos.workflow.WorkflowStatus;
import jakarta.persistence.EntityNotFoundException;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

/**
 * Exercises the same real, multi-turn conversation {@code ConversationFlowRunnerTest} proves at the
 * runner level, through this service's session-id-scoped surface instead — the thing this test
 * actually needs to prove is that a test session behaves like a real call's {@code CallSession}
 * across turns without ever becoming one.
 */
@SpringBootTest
@Transactional
class FlowTestSessionServiceTest {

    private static final String TENANT = "flow-test-session-tenant";
    private static final String OTHER_TENANT = "flow-test-session-other-tenant";

    @Autowired
    private FlowTestSessionService flowTestSessionService;

    @Autowired
    private AgentVersionService agentVersionService;

    @Test
    void aFullConversationRunsAcrossTurnsUnderOneTestSession() {
        AgentDefinition agent = agentVersionService.createAgent(TENANT, "Meter reading agent", "utilities");
        AgentVersion version = meterReadingFlowVersion(agent);

        String testSessionId = flowTestSessionService.start(TENANT, agent.getAgentId(), version.getVersionId());
        assertThat(testSessionId).startsWith("test_");

        FlowExecutionResult turnOne = flowTestSessionService.turn(TENANT, testSessionId, "start");
        assertThat(turnOne.workflowResult().status()).isEqualTo(WorkflowStatus.NEEDS_INPUT);

        FlowExecutionResult turnTwo = flowTestSessionService.turn(TENANT, testSessionId, "48900");
        assertThat(turnTwo.workflowResult().status()).isEqualTo(WorkflowStatus.NEEDS_CONFIRMATION);

        FlowExecutionResult turnThree = flowTestSessionService.turn(TENANT, testSessionId, "yes");
        assertThat(turnThree.workflowResult().status()).isEqualTo(WorkflowStatus.COMPLETED);
        assertThat(turnThree.flowComplete()).isTrue();
    }

    @Test
    void aSinglePromptVersionCannotBeTestedHere() {
        AgentDefinition agent = agentVersionService.createAgent(TENANT, "Prompt agent", "utilities");
        AgentVersion version = agentVersionService.createSinglePromptVersion(agent, "You are a helpful assistant.");

        assertThatThrownBy(() -> flowTestSessionService.start(TENANT, agent.getAgentId(), version.getVersionId()))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("SINGLE_PROMPT");
    }

    @Test
    void aTurnAgainstAnUnknownSessionIsNotFound() {
        assertThatThrownBy(() -> flowTestSessionService.turn(TENANT, "test_does-not-exist", "hello"))
                .isInstanceOf(EntityNotFoundException.class);
    }

    @Test
    void aTurnFromAnotherTenantCannotReachThisTenantsTestSession() {
        AgentDefinition agent = agentVersionService.createAgent(TENANT, "Meter reading agent", "utilities");
        AgentVersion version = meterReadingFlowVersion(agent);
        String testSessionId = flowTestSessionService.start(TENANT, agent.getAgentId(), version.getVersionId());

        assertThatThrownBy(() -> flowTestSessionService.turn(OTHER_TENANT, testSessionId, "hello"))
                .isInstanceOf(EntityNotFoundException.class);
    }

    @Test
    void endingAnUnknownSessionIsANoOpNotAnError() {
        flowTestSessionService.end(TENANT, "test_never-existed");
    }

    @Test
    void aSessionCannotBeUsedAfterItEnds() {
        AgentDefinition agent = agentVersionService.createAgent(TENANT, "Meter reading agent", "utilities");
        AgentVersion version = meterReadingFlowVersion(agent);
        String testSessionId = flowTestSessionService.start(TENANT, agent.getAgentId(), version.getVersionId());

        flowTestSessionService.end(TENANT, testSessionId);

        assertThatThrownBy(() -> flowTestSessionService.turn(TENANT, testSessionId, "hello"))
                .isInstanceOf(EntityNotFoundException.class);
    }

    @Test
    void blankTextIsRejected() {
        AgentDefinition agent = agentVersionService.createAgent(TENANT, "Meter reading agent", "utilities");
        AgentVersion version = meterReadingFlowVersion(agent);
        String testSessionId = flowTestSessionService.start(TENANT, agent.getAgentId(), version.getVersionId());

        assertThatThrownBy(() -> flowTestSessionService.turn(TENANT, testSessionId, "  "))
                .isInstanceOf(IllegalArgumentException.class);
    }


    @Test
    void everyTurnReportsWhatActuallyRanAndTheTraceIsReadableAfterwards() {
        AgentDefinition agent = agentVersionService.createAgent(TENANT, "Traced agent", "utilities");
        AgentVersion version = agentVersionService.createConversationFlowVersion(agent, new FlowGraph(
                List.of(new FlowNode("submit", WorkflowPhase.INTAKE, "meter_reading_submission", null, null, null,
                        "Take the reading", null, null)),
                List.of()));
        String testSessionId = flowTestSessionService.start(TENANT, agent.getAgentId(), version.getVersionId());

        FlowTestSessionService.TracedTurn one = flowTestSessionService.turnWithTrace(TENANT, testSessionId, "start");
        FlowTestSessionService.TracedTurn two = flowTestSessionService.turnWithTrace(TENANT, testSessionId, "48900");
        FlowTestSessionService.TracedTurn three = flowTestSessionService.turnWithTrace(TENANT, testSessionId, "yes");

        assertThat(one.trace().turn()).isEqualTo(1);
        assertThat(one.trace().nodeId()).isEqualTo("submit");
        assertThat(one.trace().nodeLabel()).isEqualTo("Take the reading");
        assertThat(one.trace().nodeKind()).isEqualTo("workflow");
        assertThat(one.trace().toolName()).isNull();
        assertThat(one.trace().status()).isEqualTo("NEEDS_INPUT");
        assertThat(one.trace().nextNodeId()).isEqualTo("submit");
        assertThat(one.trace().latencyMs()).isGreaterThanOrEqualTo(0);
        assertThat(two.trace().status()).isEqualTo("NEEDS_CONFIRMATION");
        assertThat(three.trace().status()).isEqualTo("COMPLETED");
        assertThat(three.trace().flowComplete()).isTrue();
        assertThat(three.trace().nextNodeId()).isNull();

        FlowTestTraceResponse trace = flowTestSessionService.trace(TENANT, testSessionId);
        assertThat(trace.turns()).extracting(FlowTurnTrace::turn).containsExactly(1, 2, 3);
        assertThat(trace.nodes()).hasSize(1);
        assertThat(trace.nodes().get(0).nodeId()).isEqualTo("submit");
        assertThat(trace.nodes().get(0).runs()).isEqualTo(3);
        assertThat(trace.nodes().get(0).rejected()).isZero();
    }

    @Test
    void aTraceNamesCapturedSlotsButNeverTheirValues() {
        AgentDefinition agent = agentVersionService.createAgent(TENANT, "Redaction agent", "utilities");
        AgentVersion version = meterReadingFlowVersion(agent);
        String testSessionId = flowTestSessionService.start(TENANT, agent.getAgentId(), version.getVersionId());

        flowTestSessionService.turn(TENANT, testSessionId, "start");
        FlowTestSessionService.TracedTurn two = flowTestSessionService.turnWithTrace(TENANT, testSessionId, "48900");

        assertThat(two.trace().slotNames()).isNotEmpty();
        assertThat(two.trace().toString()).doesNotContain("48900");
        assertThat(flowTestSessionService.trace(TENANT, testSessionId).toString()).doesNotContain("48900");
    }

    @Test
    void anotherTenantCannotReadThisTenantsTrace() {
        AgentDefinition agent = agentVersionService.createAgent(TENANT, "Isolated agent", "utilities");
        AgentVersion version = meterReadingFlowVersion(agent);
        String testSessionId = flowTestSessionService.start(TENANT, agent.getAgentId(), version.getVersionId());
        flowTestSessionService.turn(TENANT, testSessionId, "start");

        assertThatThrownBy(() -> flowTestSessionService.trace(OTHER_TENANT, testSessionId))
                .isInstanceOf(EntityNotFoundException.class);
        assertThatThrownBy(() -> flowTestSessionService.trace(TENANT, "test_does-not-exist"))
                .isInstanceOf(EntityNotFoundException.class);
    }

    @Test
    void anAuthoredSuccessMessageReplacesOnlyTheCompletedWording() {
        AgentDefinition agent = agentVersionService.createAgent(TENANT, "Worded agent", "utilities");
        AgentVersion version = agentVersionService.createConversationFlowVersion(agent, new FlowGraph(
                List.of(new FlowNode("submit", WorkflowPhase.INTAKE, "meter_reading_submission", null, null, null,
                        null, "Your reading is in. Thank you!", null)),
                List.of()));
        String testSessionId = flowTestSessionService.start(TENANT, agent.getAgentId(), version.getVersionId());

        FlowTestSessionService.TracedTurn prompt = flowTestSessionService.turnWithTrace(TENANT, testSessionId, "start");
        flowTestSessionService.turn(TENANT, testSessionId, "48900");
        FlowTestSessionService.TracedTurn done = flowTestSessionService.turnWithTrace(TENANT, testSessionId, "yes");

        // A prompt the caller must answer keeps the step's own words, and so does routing.
        assertThat(prompt.result().workflowResult().spokenMessage()).isNotEqualTo("Your reading is in. Thank you!");
        assertThat(prompt.trace().messageOverridden()).isFalse();
        assertThat(done.result().workflowResult().status()).isEqualTo(WorkflowStatus.COMPLETED);
        assertThat(done.result().workflowResult().spokenMessage()).isEqualTo("Your reading is in. Thank you!");
        assertThat(done.trace().messageOverridden()).isTrue();
        assertThat(done.result().flowComplete()).isTrue();
    }

    private AgentVersion meterReadingFlowVersion(AgentDefinition agent) {
        FlowGraph graph = new FlowGraph(
                List.of(new FlowNode("submit", WorkflowPhase.INTAKE, "meter_reading_submission")),
                List.of()
        );
        return agentVersionService.createConversationFlowVersion(agent, graph);
    }
}

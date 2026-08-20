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

    private AgentVersion meterReadingFlowVersion(AgentDefinition agent) {
        FlowGraph graph = new FlowGraph(
                List.of(new FlowNode("submit", WorkflowPhase.INTAKE, "meter_reading_submission")),
                List.of()
        );
        return agentVersionService.createConversationFlowVersion(agent, graph);
    }
}

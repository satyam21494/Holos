package com.holos.simulation;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.holos.agent.AgentDefinition;
import com.holos.agent.AgentVersion;
import com.holos.agent.AgentVersionService;
import com.holos.agent.FlowExecutionResult;
import com.holos.agent.FlowGraph;
import com.holos.agent.FlowNode;
import com.holos.agent.FlowTestSessionService;
import com.holos.workflow.WorkflowPhase;
import com.holos.workflow.WorkflowResult;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;

/**
 * Real Spring context, real transactions — this is the actual regression test for the H4 finding
 * in {@code docs/post-pr60-production-readiness-review.md}. A Mockito-only unit test (see
 * {@code SimulationServiceTest}) can't prove this: {@code REQUIRES_NEW} only does anything through
 * a real transaction-manager-backed proxy, which a bare {@code new SimulationService(...)}
 * construction never has. Before the fix, one case throwing mid-batch rolled back the whole
 * {@code @Transactional runBatch} — discarding the run row and every already-passed case's result
 * with it. This proves the batch survives: the run completes, all three results are persisted, and
 * only the case that actually failed is marked failed.
 */
@SpringBootTest
class SimulationRunDurabilityTest {

    @Autowired
    private SimulationService simulationService;

    @Autowired
    private AgentVersionService agentVersionService;

    @Autowired
    private SimulationTestCaseRepository testCaseRepository;

    @Autowired
    private SimulationTestRunRepository runRepository;

    @Autowired
    private SimulationTestResultRepository resultRepository;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private FlowTestSessionService flowTestSessionService;

    @Test
    void aMidBatchFailureFailsOnlyThatCaseAndLeavesTheRunAndPriorResultsIntact() throws Exception {
        String tenant = "simulation-durability-tenant";
        AgentDefinition agent = agentVersionService.createAgent(tenant, "Durability Agent", "utilities");
        AgentVersion candidate = agentVersionService.createConversationFlowVersion(agent, new FlowGraph(
                List.of(new FlowNode("submit", WorkflowPhase.INTAKE, "meter_reading_submission", null, null, null)),
                List.of()));

        SimulationTestCase case1 = testCaseRepository.save(new SimulationTestCase(tenant, agent.getAgentId(),
                "case-1", null, null, turnsJson("hello")));
        SimulationTestCase case2 = testCaseRepository.save(new SimulationTestCase(tenant, agent.getAgentId(),
                "case-2", null, null, turnsJson("boom please")));
        SimulationTestCase case3 = testCaseRepository.save(new SimulationTestCase(tenant, agent.getAgentId(),
                "case-3", null, null, turnsJson("hello again")));

        when(flowTestSessionService.start(eq(tenant), eq(agent.getAgentId()), eq(candidate.getVersionId())))
                .thenReturn("session-1", "session-2", "session-3");
        when(flowTestSessionService.turn(eq(tenant), eq("session-1"), any()))
                .thenReturn(new FlowExecutionResult(WorkflowResult.completed("ok", null, Map.of()), null, true));
        when(flowTestSessionService.turn(eq(tenant), eq("session-2"), any()))
                .thenThrow(new IllegalStateException("simulated tool failure"));
        when(flowTestSessionService.turn(eq(tenant), eq("session-3"), any()))
                .thenReturn(new FlowExecutionResult(WorkflowResult.completed("ok", null, Map.of()), null, true));

        SimulationTestRunResponse run = simulationService.runBatch(tenant, new CreateSimulationRunRequest(
                agent.getAgentId(), candidate.getVersionId(), null, List.of()));

        // The run completed rather than throwing or being marked FAILED, and counted correctly.
        assertThat(run.status()).isEqualTo(SimulationRunStatus.COMPLETED);
        assertThat(run.totalCases()).isEqualTo(3);
        assertThat(run.passedCases()).isEqualTo(2);
        assertThat(run.failedCases()).isEqualTo(1);

        // Independently re-queried, not just the in-memory response — proves it actually committed.
        SimulationTestRun persistedRun = runRepository.findByTenantIdAndRunId(tenant, run.runId()).orElseThrow();
        assertThat(persistedRun.getStatus()).isEqualTo(SimulationRunStatus.COMPLETED);

        List<SimulationTestResult> results = resultRepository.findByTenantIdAndRunIdOrderByIdAsc(tenant, run.runId());
        assertThat(results).hasSize(3);
        assertThat(results.stream().filter(SimulationTestResult::isPassed).count()).isEqualTo(2);
        assertThat(results.stream().filter(r -> r.getTestCaseId().equals(case2.getTestCaseId())).findFirst())
                .hasValueSatisfying(failed -> {
                    assertThat(failed.isPassed()).isFalse();
                    assertThat(failed.getFailureReason()).contains("simulated tool failure");
                });
    }

    private String turnsJson(String input) throws Exception {
        return objectMapper.writeValueAsString(List.of(new SimulationTurnSpec(input, null, List.of(), List.of())));
    }
}

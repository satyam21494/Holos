package com.holos.simulation;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.holos.agent.AgentDefinition;
import com.holos.agent.AgentType;
import com.holos.agent.AgentVersion;
import com.holos.agent.AgentVersionService;
import com.holos.agent.FlowExecutionResult;
import com.holos.agent.FlowTestSessionService;
import com.holos.service.TranscriptRedactor;
import com.holos.workflow.WorkflowResult;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class SimulationServiceTest {

    private static final String TENANT = "tenant-simulation";
    private static final String AGENT = "agent-bank";

    @Mock private SimulationPersonaRepository personaRepository;
    @Mock private SimulationTestCaseRepository testCaseRepository;
    @Mock private SimulationTestRunRepository runRepository;
    @Mock private SimulationTestResultRepository resultRepository;
    @Mock private AgentVersionService agentVersionService;
    @Mock private FlowTestSessionService flowTestSessionService;
    @Mock private AgentDefinition agent;
    @Mock private AgentVersion candidate;
    @Mock private AgentVersion baseline;

    private ObjectMapper objectMapper;
    private SimulationService service;

    @BeforeEach
    void setUp() {
        objectMapper = new ObjectMapper();
        // Not a Spring-managed bean here (no proxy), so SimulationRunPersistence's own
        // @Transactional(REQUIRES_NEW) annotations are inert — fine for this unit test, which
        // asserts business outcomes, not transaction demarcation. See
        // SimulationRunDurabilityTest for the real, Spring-context durability proof.
        service = new SimulationService(
                personaRepository, testCaseRepository, runRepository, resultRepository,
                new SimulationRunPersistence(runRepository, resultRepository),
                agentVersionService, flowTestSessionService, new TranscriptRedactor(), objectMapper);
        lenient().when(agentVersionService.requireAgent(TENANT, AGENT)).thenReturn(agent);
        lenient().when(candidate.getAgentType()).thenReturn(AgentType.CONVERSATION_FLOW);
        lenient().when(candidate.getVersionId()).thenReturn("version-candidate");
        lenient().when(baseline.getAgentType()).thenReturn(AgentType.CONVERSATION_FLOW);
        lenient().when(baseline.getVersionId()).thenReturn("version-baseline");
        lenient().when(agentVersionService.requireVersion(agent, "version-candidate")).thenReturn(candidate);
        lenient().when(agentVersionService.requireVersion(agent, "version-baseline")).thenReturn(baseline);
        // A real map standing in for the run table, so SimulationRunPersistence.completeRun's own
        // find-then-mutate round trip (needed now that it runs in its own transaction rather than
        // reusing the in-memory `run` reference runBatch already held) resolves correctly.
        java.util.Map<String, SimulationTestRun> savedRuns = new java.util.HashMap<>();
        lenient().when(runRepository.save(any(SimulationTestRun.class))).thenAnswer(invocation -> {
            SimulationTestRun run = invocation.getArgument(0);
            savedRuns.put(run.getRunId(), run);
            return run;
        });
        lenient().when(runRepository.findByTenantIdAndRunId(anyString(), anyString()))
                .thenAnswer(invocation -> java.util.Optional.ofNullable(savedRuns.get(invocation.getArgument(1, String.class))));
        lenient().when(resultRepository.save(any(SimulationTestResult.class))).thenAnswer(invocation -> invocation.getArgument(0));
    }

    @Test
    void runsCandidateAndBaselineAndMarksARegressionWithRedactedReplay() throws Exception {
        SimulationTestCase testCase = testCase("balance happy path", new SimulationTurnSpec(
                "My account number is 123456 and I need my balance", "COMPLETED", List.of("balance"), List.of("123456")));
        when(testCaseRepository.findByTenantIdAndAgentIdOrderByCreatedAtDesc(TENANT, AGENT)).thenReturn(List.of(testCase));
        when(flowTestSessionService.start(TENANT, AGENT, "version-candidate")).thenReturn("candidate-session");
        when(flowTestSessionService.start(TENANT, AGENT, "version-baseline")).thenReturn("baseline-session");
        when(flowTestSessionService.turn(eq(TENANT), eq("candidate-session"), anyString())).thenReturn(
                new FlowExecutionResult(WorkflowResult.completed("I could not complete that request", null, Map.of()), null, true));
        when(flowTestSessionService.turn(eq(TENANT), eq("baseline-session"), anyString())).thenReturn(
                new FlowExecutionResult(WorkflowResult.completed("Your balance is 100 rupees", null, Map.of()), null, true));

        SimulationTestRunResponse run = service.runBatch(TENANT, new CreateSimulationRunRequest(
                AGENT, "version-candidate", "version-baseline", List.of()));

        assertThat(run.status()).isEqualTo(SimulationRunStatus.COMPLETED);
        assertThat(run.totalCases()).isEqualTo(1);
        assertThat(run.passedCases()).isZero();
        assertThat(run.failedCases()).isEqualTo(1);

        ArgumentCaptor<SimulationTestResult> captor = ArgumentCaptor.forClass(SimulationTestResult.class);
        verify(resultRepository).save(captor.capture());
        SimulationTestResult result = captor.getValue();
        assertThat(result.isPassed()).isFalse();
        assertThat(result.getBaselinePassed()).isTrue();
        assertThat(result.isRegression()).isTrue();
        assertThat(result.getTranscriptJson()).contains("[REDACTED_NUMBER]").doesNotContain("123456");
        assertThat(result.getFailureReason()).contains("did not contain: balance");
    }

    @Test
    void storesAndReadsPersonaAndCaseContracts() {
        when(personaRepository.save(any(SimulationPersona.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(testCaseRepository.save(any(SimulationTestCase.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(personaRepository.findByTenantIdAndPersonaId(TENANT, "persona-existing"))
                .thenReturn(java.util.Optional.of(new SimulationPersona(TENANT, "Existing", null, null, "{}")));

        SimulationPersonaResponse persona = service.createPersona(TENANT, new CreateSimulationPersonaRequest(
                "Cautious caller", "", "Verify before acting", Map.of("locale", "en-IN")));
        SimulationTestCaseResponse testCase = service.createTestCase(TENANT, new CreateSimulationTestCaseRequest(
                AGENT, "Card block", "happy path", "persona-existing",
                List.of(new SimulationTurnSpec("Please block my card", "NEEDS_VERIFICATION", List.of(), List.of()))));

        assertThat(persona.name()).isEqualTo("Cautious caller");
        assertThat(persona.variables()).containsEntry("locale", "en-IN");
        assertThat(testCase.name()).isEqualTo("Card block");
        assertThat(testCase.turns()).singleElement().extracting(SimulationTurnSpec::input)
                .isEqualTo("Please block my card");
    }

    private SimulationTestCase testCase(String name, SimulationTurnSpec turn) throws Exception {
        return new SimulationTestCase(TENANT, AGENT, name, null, null, objectMapper.writeValueAsString(List.of(turn)));
    }
}

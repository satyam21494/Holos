package com.holos.simulation;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.holos.agent.AgentDefinition;
import com.holos.agent.AgentType;
import com.holos.agent.AgentVersion;
import com.holos.agent.AgentVersionService;
import com.holos.agent.FlowExecutionResult;
import com.holos.agent.FlowTestSessionService;
import com.holos.service.TranscriptRedactor;
import com.holos.workflow.WorkflowStatus;
import jakarta.persistence.EntityNotFoundException;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class SimulationService {

    private final SimulationPersonaRepository personaRepository;
    private final SimulationTestCaseRepository testCaseRepository;
    private final SimulationTestRunRepository runRepository;
    private final SimulationTestResultRepository resultRepository;
    private final SimulationRunPersistence runPersistence;
    private final AgentVersionService agentVersionService;
    private final FlowTestSessionService flowTestSessionService;
    private final TranscriptRedactor transcriptRedactor;
    private final ObjectMapper objectMapper;

    public SimulationService(
            SimulationPersonaRepository personaRepository,
            SimulationTestCaseRepository testCaseRepository,
            SimulationTestRunRepository runRepository,
            SimulationTestResultRepository resultRepository,
            SimulationRunPersistence runPersistence,
            AgentVersionService agentVersionService,
            FlowTestSessionService flowTestSessionService,
            TranscriptRedactor transcriptRedactor,
            ObjectMapper objectMapper
    ) {
        this.personaRepository = personaRepository;
        this.testCaseRepository = testCaseRepository;
        this.runRepository = runRepository;
        this.resultRepository = resultRepository;
        this.runPersistence = runPersistence;
        this.agentVersionService = agentVersionService;
        this.flowTestSessionService = flowTestSessionService;
        this.transcriptRedactor = transcriptRedactor;
        this.objectMapper = objectMapper;
    }

    @Transactional
    public SimulationPersonaResponse createPersona(String tenantId, CreateSimulationPersonaRequest request) {
        Map<String, String> variables = request.variables() == null ? Map.of() : request.variables();
        String variablesJson = writeJson(variables);
        SimulationPersona persona = personaRepository.save(new SimulationPersona(
                tenantId, request.name().trim(), clean(request.description()), clean(request.objective()), variablesJson));
        return SimulationPersonaResponse.from(persona, objectMapper);
    }

    @Transactional(readOnly = true)
    public List<SimulationPersonaResponse> listPersonas(String tenantId) {
        return personaRepository.findByTenantIdOrderByCreatedAtDesc(tenantId).stream()
                .map(persona -> SimulationPersonaResponse.from(persona, objectMapper))
                .toList();
    }

    @Transactional
    public SimulationTestCaseResponse createTestCase(String tenantId, CreateSimulationTestCaseRequest request) {
        agentVersionService.requireAgent(tenantId, request.agentId());
        if (request.personaId() != null && !request.personaId().isBlank()) {
            requirePersona(tenantId, request.personaId());
        }
        validateTurns(request.turns());
        String turnsJson = writeJson(request.turns());
        SimulationTestCase testCase = testCaseRepository.save(new SimulationTestCase(
                tenantId, request.agentId(), request.name().trim(), clean(request.description()),
                clean(request.personaId()), turnsJson));
        return SimulationTestCaseResponse.from(testCase, objectMapper);
    }

    @Transactional(readOnly = true)
    public List<SimulationTestCaseResponse> listTestCases(String tenantId, String agentId) {
        List<SimulationTestCase> cases = agentId == null || agentId.isBlank()
                ? testCaseRepository.findByTenantIdOrderByCreatedAtDesc(tenantId)
                : testCaseRepository.findByTenantIdAndAgentIdOrderByCreatedAtDesc(tenantId, agentId);
        return cases.stream().map(testCase -> SimulationTestCaseResponse.from(testCase, objectMapper)).toList();
    }

    @Transactional(readOnly = true)
    public SimulationTestCaseResponse getTestCase(String tenantId, String testCaseId) {
        return SimulationTestCaseResponse.from(requireTestCase(tenantId, testCaseId), objectMapper);
    }

    /**
     * Deliberately NOT {@code @Transactional}: every write this method causes goes through
     * {@link #runPersistence}'s own {@code REQUIRES_NEW}-scoped methods, each committed
     * independently, specifically so that one test case's failure — a flaky LLM/tool call,
     * malformed stored turns, even a DB error saving that one result — can never roll back the run
     * row or any other case's already-saved result. See {@link SimulationRunPersistence}'s own
     * javadoc for why a wrapping {@code @Transactional} here would silently defeat that.
     */
    public SimulationTestRunResponse runBatch(String tenantId, CreateSimulationRunRequest request) {
        AgentDefinition agent = agentVersionService.requireAgent(tenantId, request.agentId());
        AgentVersion candidate = requireFlowVersion(agent, request.candidateVersionId());
        AgentVersion baseline = request.baselineVersionId() == null || request.baselineVersionId().isBlank()
                ? null : requireFlowVersion(agent, request.baselineVersionId());
        List<SimulationTestCase> cases = selectCases(tenantId, request.agentId(), request.testCaseIds());
        if (cases.isEmpty()) {
            throw new IllegalArgumentException("At least one simulation test case is required.");
        }

        SimulationTestRun run = runPersistence.startRun(
                tenantId, request.agentId(), candidate.getVersionId(),
                baseline == null ? null : baseline.getVersionId(), cases.size());

        int passed = 0;
        for (SimulationTestCase testCase : cases) {
            if (runOneCase(tenantId, request.agentId(), run.getRunId(), testCase, candidate, baseline)) {
                passed++;
            }
        }
        SimulationTestRun completed = runPersistence.completeRun(tenantId, run.getRunId(), passed, cases.size() - passed);
        return SimulationTestRunResponse.from(completed);
    }

    /** Never throws — any failure while running or persisting one case is caught here and turned
     * into a failed {@link SimulationTestResult} of its own, so the batch loop in {@link #runBatch}
     * always proceeds to the next case regardless of what this one did. */
    private boolean runOneCase(
            String tenantId, String agentId, String runId, SimulationTestCase testCase,
            AgentVersion candidate, AgentVersion baseline
    ) {
        String baselineVersionId = baseline == null ? null : baseline.getVersionId();
        try {
            List<SimulationTurnSpec> turns = readTurns(testCase);
            SimulationExecution candidateExecution = execute(tenantId, agentId, candidate.getVersionId(), turns);
            SimulationExecution baselineExecution = baseline == null ? null
                    : execute(tenantId, agentId, baselineVersionId, turns);
            Boolean baselinePassed = baselineExecution == null ? null : baselineExecution.passed();
            boolean regression = baselinePassed != null && baselinePassed && !candidateExecution.passed();
            String expectedStatuses = turns.stream()
                    .map(SimulationTurnSpec::expectedStatus)
                    .filter(Objects::nonNull)
                    .collect(Collectors.joining(" -> "));
            runPersistence.saveResult(new SimulationTestResult(
                    tenantId, runId, testCase.getTestCaseId(), candidate.getVersionId(), baselineVersionId,
                    candidateExecution.passed(), baselinePassed, regression,
                    expectedStatuses.isBlank() ? null : expectedStatuses, candidateExecution.actualStatus(),
                    candidateExecution.failureReason(), writeJson(candidateExecution.transcript()),
                    baselineExecution == null ? null : writeJson(baselineExecution.transcript()),
                    candidateExecution.durationMs()));
            return candidateExecution.passed();
        } catch (RuntimeException exception) {
            String message = exception.getMessage() == null ? exception.getClass().getSimpleName() : exception.getMessage();
            runPersistence.saveResult(new SimulationTestResult(
                    tenantId, runId, testCase.getTestCaseId(), candidate.getVersionId(), baselineVersionId,
                    false, null, false, null, null, "Execution error: " + message, writeJson(List.of()), null, 0));
            return false;
        }
    }

    @Transactional(readOnly = true)
    public List<SimulationTestRunResponse> listRuns(String tenantId) {
        return runRepository.findByTenantIdOrderByStartedAtDesc(tenantId).stream()
                .map(SimulationTestRunResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public SimulationTestRunResponse getRun(String tenantId, String runId) {
        return SimulationTestRunResponse.from(requireRun(tenantId, runId));
    }

    @Transactional(readOnly = true)
    public List<SimulationResultResponse> listResults(String tenantId, String runId) {
        requireRun(tenantId, runId);
        return resultRepository.findByTenantIdAndRunIdOrderByIdAsc(tenantId, runId).stream()
                .map(result -> SimulationResultResponse.from(result, objectMapper)).toList();
    }

    @Transactional(readOnly = true)
    public SimulationResultResponse getTranscript(String tenantId, String runId, String resultId) {
        requireRun(tenantId, runId);
        SimulationTestResult result = resultRepository.findByTenantIdAndRunIdAndResultId(tenantId, runId, resultId)
                .orElseThrow(() -> new EntityNotFoundException("Unknown simulation result: " + resultId));
        return SimulationResultResponse.from(result, objectMapper);
    }

    @Transactional(readOnly = true)
    public SimulationRegressionResponse regression(String tenantId, String runId) {
        SimulationTestRun run = requireRun(tenantId, runId);
        List<SimulationTestResult> results = resultRepository.findByTenantIdAndRunIdOrderByIdAsc(tenantId, runId);
        List<SimulationRegressionResponse.SimulationRegressionItem> items = results.stream()
                .map(result -> new SimulationRegressionResponse.SimulationRegressionItem(
                        result.getResultId(), result.getTestCaseId(), result.isPassed(), result.getBaselinePassed(),
                        result.isRegression(), result.getFailureReason()))
                .toList();
        int regressions = (int) results.stream().filter(SimulationTestResult::isRegression).count();
        return new SimulationRegressionResponse(
                run.getRunId(), run.getCandidateVersionId(), run.getBaselineVersionId(), regressions, items);
    }

    private SimulationExecution execute(
            String tenantId, String agentId, String versionId, List<SimulationTurnSpec> turns
    ) {
        long started = System.nanoTime();
        List<SimulationTranscriptLine> transcript = new ArrayList<>();
        List<String> failures = new ArrayList<>();
        String actualStatus = null;
        String sessionId = null;
        boolean passed = true;
        try {
            sessionId = flowTestSessionService.start(tenantId, agentId, versionId);
            for (int index = 0; index < turns.size(); index++) {
                SimulationTurnSpec turn = turns.get(index);
                long turnStarted = System.nanoTime();
                transcript.add(new SimulationTranscriptLine(
                        "customer", transcriptRedactor.redact(turn.input()), null, index + 1, 0));
                FlowExecutionResult execution = flowTestSessionService.turn(tenantId, sessionId, turn.input());
                long latencyMs = elapsedMillis(turnStarted);
                actualStatus = execution.workflowResult().status().name();
                String spokenMessage = transcriptRedactor.redact(execution.workflowResult().spokenMessage());
                transcript.add(new SimulationTranscriptLine(
                        "agent", spokenMessage, actualStatus, index + 1, latencyMs));
                List<String> turnFailures = evaluate(turn, actualStatus, spokenMessage, index + 1);
                failures.addAll(turnFailures);
                if (!turnFailures.isEmpty()) passed = false;
                if (execution.flowComplete() && index < turns.size() - 1) {
                    failures.add("Flow completed before scripted turn " + (index + 2));
                    passed = false;
                    break;
                }
            }
        } catch (RuntimeException exception) {
            passed = false;
            String message = exception.getMessage() == null ? exception.getClass().getSimpleName() : exception.getMessage();
            failures.add("Execution error: " + message);
            transcript.add(new SimulationTranscriptLine("system", message, "ERROR", transcript.size() + 1, 0));
        } finally {
            if (sessionId != null) flowTestSessionService.end(tenantId, sessionId);
        }
        return new SimulationExecution(
                passed, actualStatus, String.join("; ", failures), transcript, elapsedMillis(started));
    }

    private List<String> evaluate(SimulationTurnSpec turn, String actualStatus, String spokenMessage, int turnNumber) {
        List<String> failures = new ArrayList<>();
        if (turn.expectedStatus() != null && !turn.expectedStatus().equals(actualStatus)) {
            failures.add("Turn " + turnNumber + " expected status " + turn.expectedStatus() + " but got " + actualStatus);
        }
        String normalized = spokenMessage == null ? "" : spokenMessage.toLowerCase();
        for (String expected : turn.mustContain()) {
            if (!normalized.contains(expected.toLowerCase())) {
                failures.add("Turn " + turnNumber + " response did not contain: " + expected);
            }
        }
        for (String forbidden : turn.mustNotContain()) {
            if (normalized.contains(forbidden.toLowerCase())) {
                failures.add("Turn " + turnNumber + " response contained forbidden text: " + forbidden);
            }
        }
        return failures;
    }

    private List<SimulationTestCase> selectCases(String tenantId, String agentId, List<String> requestedIds) {
        if (requestedIds == null || requestedIds.isEmpty()) {
            return testCaseRepository.findByTenantIdAndAgentIdOrderByCreatedAtDesc(tenantId, agentId);
        }
        Set<String> uniqueIds = new LinkedHashSet<>(requestedIds);
        List<SimulationTestCase> cases = uniqueIds.stream().map(id -> requireTestCase(tenantId, id)).toList();
        cases.forEach(testCase -> {
            if (!agentId.equals(testCase.getAgentId())) {
                throw new EntityNotFoundException("Unknown simulation test case: " + testCase.getTestCaseId());
            }
        });
        return cases;
    }

    private AgentVersion requireFlowVersion(AgentDefinition agent, String versionId) {
        AgentVersion version = agentVersionService.requireVersion(agent, versionId);
        if (version.getAgentType() != AgentType.CONVERSATION_FLOW) {
            throw new IllegalArgumentException("Simulation currently supports CONVERSATION_FLOW versions only.");
        }
        return version;
    }

    private SimulationPersona requirePersona(String tenantId, String personaId) {
        return personaRepository.findByTenantIdAndPersonaId(tenantId, personaId)
                .orElseThrow(() -> new EntityNotFoundException("Unknown simulation persona: " + personaId));
    }

    private SimulationTestCase requireTestCase(String tenantId, String testCaseId) {
        return testCaseRepository.findByTenantIdAndTestCaseId(tenantId, testCaseId)
                .orElseThrow(() -> new EntityNotFoundException("Unknown simulation test case: " + testCaseId));
    }

    private SimulationTestRun requireRun(String tenantId, String runId) {
        return runRepository.findByTenantIdAndRunId(tenantId, runId)
                .orElseThrow(() -> new EntityNotFoundException("Unknown simulation run: " + runId));
    }

    private void validateTurns(List<SimulationTurnSpec> turns) {
        if (turns == null || turns.isEmpty()) throw new IllegalArgumentException("At least one turn is required.");
        for (SimulationTurnSpec turn : turns) {
            if (turn == null || turn.input() == null || turn.input().isBlank()) {
                throw new IllegalArgumentException("Every simulation turn requires non-blank input.");
            }
            if (turn.expectedStatus() != null) {
                try {
                    WorkflowStatus.valueOf(turn.expectedStatus());
                } catch (IllegalArgumentException exception) {
                    throw new IllegalArgumentException("Unknown workflow status: " + turn.expectedStatus());
                }
            }
            if (turn.mustContain().stream().anyMatch(value -> value == null || value.isBlank())
                    || turn.mustNotContain().stream().anyMatch(value -> value == null || value.isBlank())) {
                throw new IllegalArgumentException("Simulation assertions must not be blank.");
            }
        }
    }

    private List<SimulationTurnSpec> readTurns(SimulationTestCase testCase) {
        try {
            return objectMapper.readValue(testCase.getTurnsJson(), new TypeReference<>() {});
        } catch (JsonProcessingException exception) {
            throw new IllegalStateException("Stored simulation test case turns are invalid JSON", exception);
        }
    }

    private String writeJson(Object value) {
        try {
            return objectMapper.writeValueAsString(value);
        } catch (JsonProcessingException exception) {
            throw new IllegalArgumentException("Unable to serialize simulation data", exception);
        }
    }

    private String clean(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }

    private long elapsedMillis(long startedNanos) {
        return (System.nanoTime() - startedNanos) / 1_000_000;
    }

    private record SimulationExecution(
            boolean passed,
            String actualStatus,
            String failureReason,
            List<SimulationTranscriptLine> transcript,
            long durationMs
    ) {
    }
}

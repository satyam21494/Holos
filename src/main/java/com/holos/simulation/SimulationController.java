package com.holos.simulation;

import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/tenants/{tenantId}/simulation")
public class SimulationController {

    private final SimulationService simulationService;

    public SimulationController(SimulationService simulationService) {
        this.simulationService = simulationService;
    }

    @PostMapping("/personas")
    @ResponseStatus(HttpStatus.CREATED)
    public SimulationPersonaResponse createPersona(
            @PathVariable String tenantId, @Valid @RequestBody CreateSimulationPersonaRequest request
    ) {
        return simulationService.createPersona(tenantId, request);
    }

    @GetMapping("/personas")
    public List<SimulationPersonaResponse> personas(@PathVariable String tenantId) {
        return simulationService.listPersonas(tenantId);
    }

    @PostMapping("/test-cases")
    @ResponseStatus(HttpStatus.CREATED)
    public SimulationTestCaseResponse createTestCase(
            @PathVariable String tenantId, @Valid @RequestBody CreateSimulationTestCaseRequest request
    ) {
        return simulationService.createTestCase(tenantId, request);
    }

    @GetMapping("/test-cases")
    public List<SimulationTestCaseResponse> testCases(
            @PathVariable String tenantId, @RequestParam(required = false) String agentId
    ) {
        return simulationService.listTestCases(tenantId, agentId);
    }

    @GetMapping("/test-cases/{testCaseId}")
    public SimulationTestCaseResponse testCase(@PathVariable String tenantId, @PathVariable String testCaseId) {
        return simulationService.getTestCase(tenantId, testCaseId);
    }

    @PostMapping("/runs")
    @ResponseStatus(HttpStatus.CREATED)
    public SimulationTestRunResponse run(
            @PathVariable String tenantId, @Valid @RequestBody CreateSimulationRunRequest request
    ) {
        return simulationService.runBatch(tenantId, request);
    }

    @GetMapping("/runs")
    public List<SimulationTestRunResponse> runs(@PathVariable String tenantId) {
        return simulationService.listRuns(tenantId);
    }

    @GetMapping("/runs/{runId}")
    public SimulationTestRunResponse run(@PathVariable String tenantId, @PathVariable String runId) {
        return simulationService.getRun(tenantId, runId);
    }

    @GetMapping("/runs/{runId}/results")
    public List<SimulationResultResponse> results(@PathVariable String tenantId, @PathVariable String runId) {
        return simulationService.listResults(tenantId, runId);
    }

    @GetMapping("/runs/{runId}/results/{resultId}/transcript")
    public SimulationResultResponse transcript(
            @PathVariable String tenantId, @PathVariable String runId, @PathVariable String resultId
    ) {
        return simulationService.getTranscript(tenantId, runId, resultId);
    }

    @GetMapping("/runs/{runId}/regression")
    public SimulationRegressionResponse regression(@PathVariable String tenantId, @PathVariable String runId) {
        return simulationService.regression(tenantId, runId);
    }
}

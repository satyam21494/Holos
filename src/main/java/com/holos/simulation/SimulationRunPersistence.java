package com.holos.simulation;

import jakarta.persistence.EntityNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/**
 * Persists a simulation run's row and each per-case result in its own, independent transaction
 * ({@code REQUIRES_NEW}) rather than one transaction spanning the whole batch.
 *
 * <p>Before this existed, {@code SimulationService.runBatch} wrapped the entire batch loop —
 * including every LLM-backed turn — in one {@code @Transactional} method. A single mid-batch
 * {@code RuntimeException} (a flaky tool call, malformed test-case JSON, a DB hiccup on one save)
 * rolled back the <em>whole</em> transaction, discarding the run row and every already-passed
 * case's result along with it — the opposite of "durable." See the H4 finding in
 * {@code docs/post-pr60-production-readiness-review.md}.
 *
 * <p>This has to be a separate bean, not just more {@code @Transactional} methods on
 * {@code SimulationService} itself: Spring's transaction proxy only intercepts calls that go
 * through the bean proxy. {@code SimulationService} calling these on {@code this} from within its
 * own class would be self-invocation, which silently bypasses {@code REQUIRES_NEW} — the proxy is
 * never in the call path, so the annotation becomes a no-op.
 */
@Service
public class SimulationRunPersistence {

    private final SimulationTestRunRepository runRepository;
    private final SimulationTestResultRepository resultRepository;

    public SimulationRunPersistence(
            SimulationTestRunRepository runRepository, SimulationTestResultRepository resultRepository
    ) {
        this.runRepository = runRepository;
        this.resultRepository = resultRepository;
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public SimulationTestRun startRun(
            String tenantId, String agentId, String candidateVersionId, String baselineVersionId, int totalCases
    ) {
        return runRepository.save(new SimulationTestRun(tenantId, agentId, candidateVersionId, baselineVersionId, totalCases));
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void saveResult(SimulationTestResult result) {
        resultRepository.save(result);
    }

    /** Always reachable even if every case failed — a batch that fails every case is still a
     * completed run, not a failed one; {@code fail()} is reserved for the run itself never having
     * been able to conclude (see {@link #failRun}), which per-case failure isolation below now
     * makes very unlikely to ever actually happen. */
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public SimulationTestRun completeRun(String tenantId, String runId, int passedCases, int failedCases) {
        SimulationTestRun run = requireRun(tenantId, runId);
        run.complete(passedCases, failedCases);
        return runRepository.save(run);
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void failRun(String tenantId, String runId, String message) {
        SimulationTestRun run = requireRun(tenantId, runId);
        run.fail(message);
        runRepository.save(run);
    }

    private SimulationTestRun requireRun(String tenantId, String runId) {
        return runRepository.findByTenantIdAndRunId(tenantId, runId)
                .orElseThrow(() -> new EntityNotFoundException("Unknown simulation run: " + runId));
    }
}

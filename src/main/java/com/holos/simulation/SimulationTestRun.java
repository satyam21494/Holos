package com.holos.simulation;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

@Entity
@Table(name = "simulation_test_runs")
public class SimulationTestRun {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "run_id", nullable = false, unique = true, updatable = false, length = 80)
    private String runId;

    @Column(name = "tenant_id", nullable = false, updatable = false, length = 80)
    private String tenantId;

    @Column(name = "agent_id", nullable = false, updatable = false, length = 80)
    private String agentId;

    @Column(name = "candidate_version_id", nullable = false, updatable = false, length = 80)
    private String candidateVersionId;

    @Column(name = "baseline_version_id", updatable = false, length = 80)
    private String baselineVersionId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private SimulationRunStatus status;

    @Column(name = "total_cases", nullable = false)
    private int totalCases;

    @Column(name = "passed_cases", nullable = false)
    private int passedCases;

    @Column(name = "failed_cases", nullable = false)
    private int failedCases;

    @Column(name = "failure_message", length = 2000)
    private String failureMessage;

    @Column(name = "started_at", nullable = false, updatable = false)
    private Instant startedAt;

    @Column(name = "completed_at")
    private Instant completedAt;

    protected SimulationTestRun() {
    }

    public SimulationTestRun(String tenantId, String agentId, String candidateVersionId, String baselineVersionId, int totalCases) {
        this.runId = "run_" + UUID.randomUUID();
        this.tenantId = Objects.requireNonNull(tenantId, "tenantId");
        this.agentId = Objects.requireNonNull(agentId, "agentId");
        this.candidateVersionId = Objects.requireNonNull(candidateVersionId, "candidateVersionId");
        this.baselineVersionId = baselineVersionId;
        this.status = SimulationRunStatus.RUNNING;
        this.totalCases = totalCases;
    }

    @PrePersist
    void onCreate() {
        if (startedAt == null) startedAt = Instant.now();
    }

    public void complete(int passedCases, int failedCases) {
        this.status = SimulationRunStatus.COMPLETED;
        this.passedCases = passedCases;
        this.failedCases = failedCases;
        this.completedAt = Instant.now();
    }

    public void fail(String message) {
        this.status = SimulationRunStatus.FAILED;
        this.failureMessage = message;
        this.completedAt = Instant.now();
    }

    public Long getId() { return id; }
    public String getRunId() { return runId; }
    public String getTenantId() { return tenantId; }
    public String getAgentId() { return agentId; }
    public String getCandidateVersionId() { return candidateVersionId; }
    public String getBaselineVersionId() { return baselineVersionId; }
    public SimulationRunStatus getStatus() { return status; }
    public int getTotalCases() { return totalCases; }
    public int getPassedCases() { return passedCases; }
    public int getFailedCases() { return failedCases; }
    public String getFailureMessage() { return failureMessage; }
    public Instant getStartedAt() { return startedAt; }
    public Instant getCompletedAt() { return completedAt; }
}

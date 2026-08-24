package com.holos.simulation;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

@Entity
@Table(name = "simulation_test_results")
public class SimulationTestResult {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "result_id", nullable = false, unique = true, updatable = false, length = 80)
    private String resultId;

    @Column(name = "tenant_id", nullable = false, updatable = false, length = 80)
    private String tenantId;

    @Column(name = "run_id", nullable = false, updatable = false, length = 80)
    private String runId;

    @Column(name = "test_case_id", nullable = false, updatable = false, length = 80)
    private String testCaseId;

    @Column(name = "candidate_version_id", nullable = false, updatable = false, length = 80)
    private String candidateVersionId;

    @Column(name = "baseline_version_id", updatable = false, length = 80)
    private String baselineVersionId;

    @Column(nullable = false)
    private boolean passed;

    @Column(name = "baseline_passed")
    private Boolean baselinePassed;

    @Column(nullable = false)
    private boolean regression;

    @Column(name = "expected_status", length = 40)
    private String expectedStatus;

    @Column(name = "actual_status", length = 40)
    private String actualStatus;

    @Column(name = "failure_reason", length = 4000)
    private String failureReason;

    @Column(name = "transcript_json", nullable = false, length = 50000)
    private String transcriptJson;

    @Column(name = "baseline_transcript_json", length = 50000)
    private String baselineTranscriptJson;

    @Column(name = "duration_ms", nullable = false)
    private long durationMs;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    protected SimulationTestResult() {
    }

    public SimulationTestResult(
            String tenantId, String runId, String testCaseId, String candidateVersionId, String baselineVersionId,
            boolean passed, Boolean baselinePassed, boolean regression, String expectedStatus, String actualStatus,
            String failureReason, String transcriptJson, String baselineTranscriptJson, long durationMs
    ) {
        this.resultId = "result_" + UUID.randomUUID();
        this.tenantId = Objects.requireNonNull(tenantId, "tenantId");
        this.runId = Objects.requireNonNull(runId, "runId");
        this.testCaseId = Objects.requireNonNull(testCaseId, "testCaseId");
        this.candidateVersionId = Objects.requireNonNull(candidateVersionId, "candidateVersionId");
        this.baselineVersionId = baselineVersionId;
        this.passed = passed;
        this.baselinePassed = baselinePassed;
        this.regression = regression;
        this.expectedStatus = expectedStatus;
        this.actualStatus = actualStatus;
        this.failureReason = failureReason;
        this.transcriptJson = Objects.requireNonNull(transcriptJson, "transcriptJson");
        this.baselineTranscriptJson = baselineTranscriptJson;
        this.durationMs = durationMs;
    }

    @PrePersist
    void onCreate() { createdAt = Instant.now(); }

    public Long getId() { return id; }
    public String getResultId() { return resultId; }
    public String getTenantId() { return tenantId; }
    public String getRunId() { return runId; }
    public String getTestCaseId() { return testCaseId; }
    public String getCandidateVersionId() { return candidateVersionId; }
    public String getBaselineVersionId() { return baselineVersionId; }
    public boolean isPassed() { return passed; }
    public Boolean getBaselinePassed() { return baselinePassed; }
    public boolean isRegression() { return regression; }
    public String getExpectedStatus() { return expectedStatus; }
    public String getActualStatus() { return actualStatus; }
    public String getFailureReason() { return failureReason; }
    public String getTranscriptJson() { return transcriptJson; }
    public String getBaselineTranscriptJson() { return baselineTranscriptJson; }
    public long getDurationMs() { return durationMs; }
    public Instant getCreatedAt() { return createdAt; }
}

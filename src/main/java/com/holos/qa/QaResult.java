package com.holos.qa;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/**
 * One completed call's evaluation against one of a tenant's rubrics — the "stored" half of AI QA's
 * checklist line. Read-side API access is not built yet; this is the row it will read from, the
 * same relationship {@code PostCallAnalysisResult} already has to its own future read path.
 */
@Entity
@Table(name = "qa_result")
public class QaResult {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "result_id", nullable = false, unique = true, updatable = false, length = 80)
    private String resultId;

    @Column(name = "tenant_id", nullable = false, updatable = false, length = 80)
    private String tenantId;

    @Column(name = "session_id", nullable = false, updatable = false, length = 120)
    private String sessionId;

    @Column(name = "rubric_id", nullable = false, updatable = false, length = 80)
    private String rubricId;

    @Column(name = "criterion_results_json", nullable = false, length = 8000)
    private String criterionResultsJson;

    /** Null when no criterion in the rubric survived validation — there is nothing to average. */
    @Column(name = "overall_score", precision = 5, scale = 2)
    private BigDecimal overallScore;

    @Column(name = "evaluated_at", nullable = false, updatable = false)
    private Instant evaluatedAt;

    protected QaResult() {
    }

    public QaResult(
            String tenantId, String sessionId, String rubricId, String criterionResultsJson, BigDecimal overallScore
    ) {
        this.resultId = "qares_" + UUID.randomUUID();
        this.tenantId = Objects.requireNonNull(tenantId, "tenantId");
        this.sessionId = Objects.requireNonNull(sessionId, "sessionId");
        this.rubricId = Objects.requireNonNull(rubricId, "rubricId");
        this.criterionResultsJson = Objects.requireNonNull(criterionResultsJson, "criterionResultsJson");
        this.overallScore = overallScore;
    }

    @PrePersist
    void prePersist() {
        this.evaluatedAt = Instant.now();
    }

    public Long getId() {
        return id;
    }

    public String getResultId() {
        return resultId;
    }

    public String getTenantId() {
        return tenantId;
    }

    public String getSessionId() {
        return sessionId;
    }

    public String getRubricId() {
        return rubricId;
    }

    public String getCriterionResultsJson() {
        return criterionResultsJson;
    }

    public BigDecimal getOverallScore() {
        return overallScore;
    }

    public Instant getEvaluatedAt() {
        return evaluatedAt;
    }
}

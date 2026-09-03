package com.holos.postcall;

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

/**
 * One completed call's evaluation against one of a tenant's schemas — the "stored for API/dashboard
 * read" half of Stage 4's post-call analysis item. Read-side API access is not built yet; this is
 * the row it will read from.
 */
@Entity
@Table(name = "post_call_analysis_result")
public class PostCallAnalysisResult {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "result_id", nullable = false, unique = true, updatable = false, length = 80)
    private String resultId;

    @Column(name = "tenant_id", nullable = false, updatable = false, length = 80)
    private String tenantId;

    @Column(name = "session_id", nullable = false, updatable = false, length = 120)
    private String sessionId;

    @Column(name = "schema_id", nullable = false, updatable = false, length = 80)
    private String schemaId;

    @Column(name = "field_values_json", nullable = false, length = 8000)
    private String fieldValuesJson;

    @Column(name = "validation_passed", nullable = false)
    private boolean validationPassed = true;

    public boolean isValidationPassed() { return validationPassed; }
    void setValidationPassed(boolean validationPassed) { this.validationPassed = validationPassed; }

    @Column(name = "evaluated_at", nullable = false, updatable = false)
    private Instant evaluatedAt;

    protected PostCallAnalysisResult() {
    }

    public PostCallAnalysisResult(String tenantId, String sessionId, String schemaId, String fieldValuesJson) {
        this.resultId = "pcar_" + UUID.randomUUID();
        this.tenantId = Objects.requireNonNull(tenantId, "tenantId");
        this.sessionId = Objects.requireNonNull(sessionId, "sessionId");
        this.schemaId = Objects.requireNonNull(schemaId, "schemaId");
        this.fieldValuesJson = Objects.requireNonNull(fieldValuesJson, "fieldValuesJson");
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

    public String getSchemaId() {
        return schemaId;
    }

    public String getFieldValuesJson() {
        return fieldValuesJson;
    }

    public Instant getEvaluatedAt() {
        return evaluatedAt;
    }
}

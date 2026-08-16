package com.holos.qa;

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
 * A tenant's own named AI QA rubric — declares what a call should be scored against, not how
 * (evaluation is separate, layered on top the same way {@code PostCallExtractionGateway} sits
 * above {@code PostCallAnalysisSchema}). Storing this as data rather than code follows the same
 * move Stage 2 made for workflows and Stage 3 made for tools.
 */
@Entity
@Table(name = "qa_rubric")
public class QaRubric {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "rubric_id", nullable = false, unique = true, updatable = false, length = 80)
    private String rubricId;

    @Column(name = "tenant_id", nullable = false, updatable = false, length = 80)
    private String tenantId;

    @Column(nullable = false, length = 200)
    private String name;

    @Column(length = 500)
    private String description;

    @Column(name = "criteria_json", nullable = false, length = 8000)
    private String criteriaJson;

    @Column(nullable = false)
    private boolean enabled = true;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    protected QaRubric() {
    }

    public QaRubric(String tenantId, String name, String description, String criteriaJson) {
        this.rubricId = "qar_" + UUID.randomUUID();
        this.tenantId = Objects.requireNonNull(tenantId, "tenantId");
        this.name = Objects.requireNonNull(name, "name");
        this.description = description;
        this.criteriaJson = Objects.requireNonNull(criteriaJson, "criteriaJson");
    }

    @PrePersist
    void prePersist() {
        this.createdAt = Instant.now();
    }

    public void disable() {
        this.enabled = false;
    }

    public Long getId() {
        return id;
    }

    public String getRubricId() {
        return rubricId;
    }

    public String getTenantId() {
        return tenantId;
    }

    public String getName() {
        return name;
    }

    public String getDescription() {
        return description;
    }

    public String getCriteriaJson() {
        return criteriaJson;
    }

    public boolean isEnabled() {
        return enabled;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}

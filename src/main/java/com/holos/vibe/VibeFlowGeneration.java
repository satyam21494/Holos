package com.holos.vibe;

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

/** Persisted, attributable record of one Vibe Studio proposal and its explicit disposition. */
@Entity
@Table(name = "vibe_flow_generation")
public class VibeFlowGeneration {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "generation_id", nullable = false, unique = true, updatable = false, length = 80)
    private String generationId;

    @Column(name = "tenant_id", nullable = false, updatable = false, length = 80)
    private String tenantId;

    @Column(name = "agent_id", nullable = false, updatable = false, length = 80)
    private String agentId;

    @Column(name = "base_version_id", length = 80)
    private String baseVersionId;

    @Column(nullable = false, length = 4000)
    private String objective;

    @Column(name = "context_text", length = 4000)
    private String context;

    @Column(nullable = false, length = 120)
    private String title;

    @Column(nullable = false, length = 1000)
    private String summary;

    @Column(name = "graph_json", nullable = false, length = 20000)
    private String graphJson;

    @Column(name = "tool_bindings_json", nullable = false, length = 4000)
    private String toolBindingsJson;

    @Column(name = "safety_notes_json", nullable = false, length = 4000)
    private String safetyNotesJson;

    @Column(nullable = false, length = 40)
    private String provider;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private VibeGenerationStatus status;

    @Column(name = "created_by", length = 120)
    private String createdBy;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "applied_by", length = 120)
    private String appliedBy;

    @Column(name = "applied_version_id", length = 80)
    private String appliedVersionId;

    @Column(name = "applied_at")
    private Instant appliedAt;

    @Column(name = "rejected_by", length = 120)
    private String rejectedBy;

    @Column(name = "rejection_reason", length = 1000)
    private String rejectionReason;

    @Column(name = "rejected_at")
    private Instant rejectedAt;

    protected VibeFlowGeneration() {
    }

    VibeFlowGeneration(
            String tenantId,
            String agentId,
            String baseVersionId,
            String objective,
            String context,
            String title,
            String summary,
            String graphJson,
            String toolBindingsJson,
            String safetyNotesJson,
            String provider,
            String createdBy
    ) {
        this.generationId = "vfg_" + UUID.randomUUID();
        this.tenantId = Objects.requireNonNull(tenantId, "tenantId");
        this.agentId = Objects.requireNonNull(agentId, "agentId");
        this.baseVersionId = blankToNull(baseVersionId);
        this.objective = Objects.requireNonNull(objective, "objective");
        this.context = blankToNull(context);
        this.title = Objects.requireNonNull(title, "title");
        this.summary = Objects.requireNonNull(summary, "summary");
        this.graphJson = Objects.requireNonNull(graphJson, "graphJson");
        this.toolBindingsJson = Objects.requireNonNull(toolBindingsJson, "toolBindingsJson");
        this.safetyNotesJson = Objects.requireNonNull(safetyNotesJson, "safetyNotesJson");
        this.provider = Objects.requireNonNull(provider, "provider");
        this.status = VibeGenerationStatus.VALIDATED;
        this.createdBy = blankToNull(createdBy);
    }

    @PrePersist
    void initializeCreatedAt() {
        if (createdAt == null) {
            createdAt = Instant.now();
        }
    }

    void apply(String appliedBy, String versionId) {
        if (status == VibeGenerationStatus.APPLIED) {
            return;
        }
        if (status != VibeGenerationStatus.VALIDATED) {
            throw new VibeFlowGenerationStateException("Only a validated Vibe proposal can be applied.");
        }
        this.status = VibeGenerationStatus.APPLIED;
        this.appliedBy = blankToNull(appliedBy);
        this.appliedVersionId = Objects.requireNonNull(versionId, "versionId");
        this.appliedAt = Instant.now();
    }

    void reject(String rejectedBy, String reason) {
        if (status == VibeGenerationStatus.APPLIED) {
            throw new VibeFlowGenerationStateException("An applied Vibe proposal cannot be rejected.");
        }
        this.status = VibeGenerationStatus.REJECTED;
        this.rejectedBy = blankToNull(rejectedBy);
        this.rejectionReason = blankToNull(reason);
        this.rejectedAt = Instant.now();
    }

    private static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.strip();
    }

    public String getGenerationId() { return generationId; }
    public String getTenantId() { return tenantId; }
    public String getAgentId() { return agentId; }
    public String getBaseVersionId() { return baseVersionId; }
    public String getObjective() { return objective; }
    public String getContext() { return context; }
    public String getTitle() { return title; }
    public String getSummary() { return summary; }
    public String getGraphJson() { return graphJson; }
    public String getToolBindingsJson() { return toolBindingsJson; }
    public String getSafetyNotesJson() { return safetyNotesJson; }
    public String getProvider() { return provider; }
    public VibeGenerationStatus getStatus() { return status; }
    public String getCreatedBy() { return createdBy; }
    public Instant getCreatedAt() { return createdAt; }
    public String getAppliedBy() { return appliedBy; }
    public String getAppliedVersionId() { return appliedVersionId; }
    public Instant getAppliedAt() { return appliedAt; }
    public String getRejectedBy() { return rejectedBy; }
    public String getRejectionReason() { return rejectionReason; }
    public Instant getRejectedAt() { return rejectedAt; }
}

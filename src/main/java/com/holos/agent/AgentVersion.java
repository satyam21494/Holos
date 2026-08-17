package com.holos.agent;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/**
 * One authored, versioned revision of an {@link AgentDefinition}. Immutable in the fields that
 * matter (type, prompt, graph, tool bindings) once created — a version is never edited in place,
 * a new one is created and promoted; see {@link AgentVersionStatus}.
 *
 * <p>{@code graphJson}/{@code toolBindingsJson}/{@code knowledgeBaseRefsJson} are plain JSON text,
 * not native {@code jsonb} — see the migration for why. {@link AgentVersionService} owns
 * (de)serialization and, for {@link AgentType#CONVERSATION_FLOW}, runs every graph through
 * {@link FlowGraphValidator} before a row is ever written.
 */
@Entity
@Table(name = "agent_version")
public class AgentVersion {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "version_id", nullable = false, unique = true, updatable = false, length = 80)
    private String versionId;

    @ManyToOne(optional = false)
    @JoinColumn(name = "agent_definition_id", nullable = false, updatable = false)
    private AgentDefinition agentDefinition;

    @Column(name = "version_number", nullable = false, updatable = false)
    private int versionNumber;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private AgentVersionStatus status;

    @Enumerated(EnumType.STRING)
    @Column(name = "agent_type", nullable = false, updatable = false, length = 30)
    private AgentType agentType;

    @Column(name = "prompt_text", updatable = false, length = 8000)
    private String promptText;

    @Column(name = "graph_json", updatable = false, length = 20000)
    private String graphJson;

    @Column(name = "tool_bindings_json", nullable = false, updatable = false, length = 4000)
    private String toolBindingsJson;

    @Column(name = "knowledge_base_refs_json", nullable = false, updatable = false, length = 4000)
    private String knowledgeBaseRefsJson;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "promoted_at")
    private Instant promotedAt;

    @Column(name = "promoted_by", length = 120)
    private String promotedBy;

    protected AgentVersion() {
    }

    AgentVersion(
            AgentDefinition agentDefinition,
            int versionNumber,
            AgentType agentType,
            String promptText,
            String graphJson,
            String toolBindingsJson,
            String knowledgeBaseRefsJson
    ) {
        this.versionId = "ver_" + UUID.randomUUID();
        this.agentDefinition = Objects.requireNonNull(agentDefinition, "agentDefinition");
        this.versionNumber = versionNumber;
        this.status = AgentVersionStatus.DRAFT;
        this.agentType = Objects.requireNonNull(agentType, "agentType");
        this.promptText = promptText;
        this.graphJson = graphJson;
        this.toolBindingsJson = Objects.requireNonNull(toolBindingsJson, "toolBindingsJson");
        this.knowledgeBaseRefsJson = Objects.requireNonNull(knowledgeBaseRefsJson, "knowledgeBaseRefsJson");
    }

    @PrePersist
    void prePersist() {
        this.createdAt = Instant.now();
    }

    public void promoteTo(AgentVersionStatus target, String promotedBy) {
        if (this.status == AgentVersionStatus.ARCHIVED) {
            throw new AgentVersionPromotionException("Version " + versionId + " is archived and cannot be promoted.");
        }
        if (target.ordinal() <= this.status.ordinal() && target != AgentVersionStatus.ARCHIVED) {
            throw new AgentVersionPromotionException(
                    "Cannot promote version " + versionId + " from " + status + " to " + target
                            + " — promotion only moves forward.");
        }
        this.status = target;
        this.promotedAt = Instant.now();
        this.promotedBy = promotedBy;
    }

    public Long getId() {
        return id;
    }

    public String getVersionId() {
        return versionId;
    }

    public AgentDefinition getAgentDefinition() {
        return agentDefinition;
    }

    public int getVersionNumber() {
        return versionNumber;
    }

    public AgentVersionStatus getStatus() {
        return status;
    }

    public AgentType getAgentType() {
        return agentType;
    }

    public String getPromptText() {
        return promptText;
    }

    public String getGraphJson() {
        return graphJson;
    }

    public String getToolBindingsJson() {
        return toolBindingsJson;
    }

    public String getKnowledgeBaseRefsJson() {
        return knowledgeBaseRefsJson;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getPromotedAt() {
        return promotedAt;
    }

    public String getPromotedBy() {
        return promotedBy;
    }
}

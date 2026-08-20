package com.holos.agent;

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
 * The named, tenant-owned thing a builder authors — "the utilities agent," say. Holds no behaviour
 * itself; every actual version of it lives in {@link AgentVersion}.
 */
@Entity
@Table(name = "agent_definition")
public class AgentDefinition {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "agent_id", nullable = false, unique = true, updatable = false, length = 80)
    private String agentId;

    @Column(name = "tenant_id", nullable = false, updatable = false, length = 80)
    private String tenantId;

    @Column(nullable = false, length = 200)
    private String name;

    @Column(nullable = false, length = 80)
    private String industry;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    /** Set once, the first time {@code FlowTestSessionService.start} runs a test session for this
     * agent — never cleared. Existing purely so {@code OnboardingService} can say "tested" from
     * fact rather than inference; test sessions themselves are deliberately unpersisted (see
     * {@code FlowTestSessionService}'s own javadoc), so this one boolean is the only trace one
     * leaves behind. */
    @Column(name = "has_been_tested", nullable = false)
    private boolean hasBeenTested;

    protected AgentDefinition() {
    }

    public AgentDefinition(String tenantId, String name, String industry) {
        this.agentId = "agt_" + UUID.randomUUID();
        this.tenantId = Objects.requireNonNull(tenantId, "tenantId");
        this.name = Objects.requireNonNull(name, "name");
        this.industry = Objects.requireNonNull(industry, "industry");
    }

    @PrePersist
    void prePersist() {
        this.createdAt = Instant.now();
    }

    public Long getId() {
        return id;
    }

    public String getAgentId() {
        return agentId;
    }

    public String getTenantId() {
        return tenantId;
    }

    public String getName() {
        return name;
    }

    public String getIndustry() {
        return industry;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public boolean isHasBeenTested() {
        return hasBeenTested;
    }

    public void markTested() {
        this.hasBeenTested = true;
    }
}

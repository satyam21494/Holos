package com.holos.simulation;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

@Entity
@Table(name = "simulation_test_cases")
public class SimulationTestCase {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "test_case_id", nullable = false, unique = true, updatable = false, length = 80)
    private String testCaseId;

    @Column(name = "tenant_id", nullable = false, updatable = false, length = 80)
    private String tenantId;

    @Column(name = "agent_id", nullable = false, updatable = false, length = 80)
    private String agentId;

    @Column(nullable = false, length = 200)
    private String name;

    @Column(length = 1000)
    private String description;

    @Column(name = "persona_id", length = 80)
    private String personaId;

    @Column(name = "turns_json", nullable = false, length = 50000)
    private String turnsJson;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected SimulationTestCase() {
    }

    public SimulationTestCase(
            String tenantId, String agentId, String name, String description, String personaId, String turnsJson
    ) {
        this.testCaseId = "case_" + UUID.randomUUID();
        this.tenantId = Objects.requireNonNull(tenantId, "tenantId");
        this.agentId = Objects.requireNonNull(agentId, "agentId");
        this.name = Objects.requireNonNull(name, "name");
        this.description = description;
        this.personaId = personaId;
        this.turnsJson = Objects.requireNonNull(turnsJson, "turnsJson");
    }

    @PrePersist
    void onCreate() {
        Instant now = Instant.now();
        createdAt = now;
        updatedAt = now;
    }

    @PreUpdate
    void onUpdate() {
        updatedAt = Instant.now();
    }

    public Long getId() { return id; }
    public String getTestCaseId() { return testCaseId; }
    public String getTenantId() { return tenantId; }
    public String getAgentId() { return agentId; }
    public String getName() { return name; }
    public String getDescription() { return description; }
    public String getPersonaId() { return personaId; }
    public String getTurnsJson() { return turnsJson; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
}

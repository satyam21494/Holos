package com.holos.agent;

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

/** Append-only audit trail of a version's release lifecycle: who moved it, from where, to where, and
 * why. It is also what makes rollback honest: a version is only a rollback target if this table
 * records it actually serving as PRODUCTION. */
@Entity
@Table(name = "agent_version_event")
public class AgentVersionEvent {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "tenant_id", nullable = false, updatable = false, length = 80)
    private String tenantId;

    @Column(name = "agent_id", nullable = false, updatable = false, length = 80)
    private String agentId;

    @Column(name = "version_id", nullable = false, updatable = false, length = 80)
    private String versionId;

    @Enumerated(EnumType.STRING)
    @Column(name = "event_type", nullable = false, updatable = false, length = 30)
    private AgentVersionEventType eventType;

    @Enumerated(EnumType.STRING)
    @Column(name = "from_status", updatable = false, length = 20)
    private AgentVersionStatus fromStatus;

    @Enumerated(EnumType.STRING)
    @Column(name = "to_status", updatable = false, length = 20)
    private AgentVersionStatus toStatus;

    @Column(updatable = false, length = 120)
    private String actor;

    @Column(updatable = false, length = 2000)
    private String note;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    protected AgentVersionEvent() {
    }

    AgentVersionEvent(
            String tenantId, String agentId, String versionId, AgentVersionEventType eventType,
            AgentVersionStatus fromStatus, AgentVersionStatus toStatus, String actor, String note
    ) {
        this.tenantId = tenantId;
        this.agentId = agentId;
        this.versionId = versionId;
        this.eventType = eventType;
        this.fromStatus = fromStatus;
        this.toStatus = toStatus;
        this.actor = actor;
        this.note = note;
    }

    @PrePersist
    void prePersist() {
        this.createdAt = Instant.now();
    }

    public String getTenantId() { return tenantId; }
    public String getAgentId() { return agentId; }
    public String getVersionId() { return versionId; }
    public AgentVersionEventType getEventType() { return eventType; }
    public AgentVersionStatus getFromStatus() { return fromStatus; }
    public AgentVersionStatus getToStatus() { return toStatus; }
    public String getActor() { return actor; }
    public String getNote() { return note; }
    public Instant getCreatedAt() { return createdAt; }
}

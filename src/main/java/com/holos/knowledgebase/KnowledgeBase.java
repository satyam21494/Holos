package com.holos.knowledgebase;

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

/**
 * A named, tenant-owned source of content an agent can be grounded on. Holds no content itself —
 * every actual passage lives in a {@link KnowledgeBaseChunk}.
 */
@Entity
@Table(name = "knowledge_base")
public class KnowledgeBase {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "knowledge_base_id", nullable = false, unique = true, updatable = false, length = 80)
    private String knowledgeBaseId;

    @Column(name = "tenant_id", nullable = false, updatable = false, length = 80)
    private String tenantId;

    @Column(nullable = false, length = 200)
    private String name;

    @Enumerated(EnumType.STRING)
    @Column(name = "source_type", nullable = false, updatable = false, length = 20)
    private KnowledgeBaseSourceType sourceType;

    @Column(name = "sync_schedule", length = 120)
    private String syncSchedule;

    @Column(name = "last_synced_at")
    private Instant lastSyncedAt;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    protected KnowledgeBase() {
    }

    public KnowledgeBase(String tenantId, String name, KnowledgeBaseSourceType sourceType) {
        this.knowledgeBaseId = "kb_" + UUID.randomUUID();
        this.tenantId = Objects.requireNonNull(tenantId, "tenantId");
        this.name = Objects.requireNonNull(name, "name");
        this.sourceType = Objects.requireNonNull(sourceType, "sourceType");
    }

    @PrePersist
    void prePersist() {
        this.createdAt = Instant.now();
    }

    public void recordSync() {
        this.lastSyncedAt = Instant.now();
    }

    public Long getId() {
        return id;
    }

    public String getKnowledgeBaseId() {
        return knowledgeBaseId;
    }

    public String getTenantId() {
        return tenantId;
    }

    public String getName() {
        return name;
    }

    public KnowledgeBaseSourceType getSourceType() {
        return sourceType;
    }

    public String getSyncSchedule() {
        return syncSchedule;
    }

    public Instant getLastSyncedAt() {
        return lastSyncedAt;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}

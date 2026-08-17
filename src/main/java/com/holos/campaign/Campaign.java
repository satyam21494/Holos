package com.holos.campaign;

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

@Entity
@Table(name = "campaign")
public class Campaign {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "tenant_id", nullable = false, updatable = false, length = 80)
    private String tenantId;

    @Column(name = "name", nullable = false, length = 120)
    private String name;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    private CampaignStatus status;

    @Column(name = "max_concurrent_calls", nullable = false)
    private int maxConcurrentCalls;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    protected Campaign() {
    }

    public Campaign(String tenantId, String name, int maxConcurrentCalls) {
        this.tenantId = Objects.requireNonNull(tenantId, "tenantId");
        this.name = Objects.requireNonNull(name, "name");
        this.status = CampaignStatus.DRAFT;
        this.maxConcurrentCalls = maxConcurrentCalls;
    }

    @PrePersist
    void prePersist() {
        this.createdAt = Instant.now();
    }

    public void start() {
        this.status = CampaignStatus.RUNNING;
    }

    public void pause() {
        this.status = CampaignStatus.PAUSED;
    }

    public void resume() {
        this.status = CampaignStatus.RUNNING;
    }

    public void complete() {
        this.status = CampaignStatus.COMPLETED;
    }

    public Long getId() {
        return id;
    }

    public String getTenantId() {
        return tenantId;
    }

    public String getName() {
        return name;
    }

    public CampaignStatus getStatus() {
        return status;
    }

    public int getMaxConcurrentCalls() {
        return maxConcurrentCalls;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}

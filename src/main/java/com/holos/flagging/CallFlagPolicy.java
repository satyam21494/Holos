package com.holos.flagging;

import com.holos.domain.SentimentSignal;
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

/**
 * A tenant's own configuration for live call monitoring's auto-action trigger: the minimum
 * sentiment severity that flags a call for a supervisor to review later. At most one row per
 * tenant — unlike an AI QA rubric or a post-call extraction schema, a tenant declares one flagging
 * policy, not several named ones, so {@code tenant_id} alone is the natural key.
 */
@Entity
@Table(name = "call_flag_policy")
public class CallFlagPolicy {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "tenant_id", nullable = false, unique = true, updatable = false, length = 80)
    private String tenantId;

    @Enumerated(EnumType.STRING)
    @Column(name = "trigger_sentiment", nullable = false, length = 20)
    private SentimentSignal triggerSentiment;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected CallFlagPolicy() {
    }

    public CallFlagPolicy(String tenantId, SentimentSignal triggerSentiment) {
        this.tenantId = Objects.requireNonNull(tenantId, "tenantId");
        this.triggerSentiment = Objects.requireNonNull(triggerSentiment, "triggerSentiment");
    }

    @PrePersist
    void prePersist() {
        Instant now = Instant.now();
        this.createdAt = now;
        this.updatedAt = now;
    }

    public void updateTriggerSentiment(SentimentSignal triggerSentiment) {
        this.triggerSentiment = Objects.requireNonNull(triggerSentiment, "triggerSentiment");
        this.updatedAt = Instant.now();
    }

    public Long getId() {
        return id;
    }

    public String getTenantId() {
        return tenantId;
    }

    public SentimentSignal getTriggerSentiment() {
        return triggerSentiment;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }
}

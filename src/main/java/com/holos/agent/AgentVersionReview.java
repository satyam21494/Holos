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
import java.util.UUID;

/**
 * One reviewer's decision on one version, written by the server. {@code reviewer} is resolved from
 * the caller's authenticated identity, never taken from the request body, and {@code contentHash}
 * pins what was actually reviewed: editing the draft afterwards changes the hash, so an earlier
 * approval is shown as stale instead of silently carrying over to different content. Rows are
 * append-only.
 */
@Entity
@Table(name = "agent_version_review")
public class AgentVersionReview {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "review_id", nullable = false, unique = true, updatable = false, length = 80)
    private String reviewId;

    @Column(name = "tenant_id", nullable = false, updatable = false, length = 80)
    private String tenantId;

    @Column(name = "agent_id", nullable = false, updatable = false, length = 80)
    private String agentId;

    @Column(name = "version_id", nullable = false, updatable = false, length = 80)
    private String versionId;

    @Column(nullable = false, updatable = false, length = 120)
    private String reviewer;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, updatable = false, length = 30)
    private AgentVersionReviewDecision decision;

    @Column(updatable = false, length = 2000)
    private String note;

    @Column(name = "content_hash", nullable = false, updatable = false, length = 64)
    private String contentHash;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    protected AgentVersionReview() {
    }

    AgentVersionReview(
            String tenantId, String agentId, String versionId, String reviewer,
            AgentVersionReviewDecision decision, String note, String contentHash
    ) {
        this.reviewId = "rev_" + UUID.randomUUID();
        this.tenantId = tenantId;
        this.agentId = agentId;
        this.versionId = versionId;
        this.reviewer = reviewer;
        this.decision = decision;
        this.note = note;
        this.contentHash = contentHash;
    }

    @PrePersist
    void prePersist() {
        this.createdAt = Instant.now();
    }

    public String getReviewId() { return reviewId; }
    public String getTenantId() { return tenantId; }
    public String getAgentId() { return agentId; }
    public String getVersionId() { return versionId; }
    public String getReviewer() { return reviewer; }
    public AgentVersionReviewDecision getDecision() { return decision; }
    public String getNote() { return note; }
    public String getContentHash() { return contentHash; }
    public Instant getCreatedAt() { return createdAt; }
}

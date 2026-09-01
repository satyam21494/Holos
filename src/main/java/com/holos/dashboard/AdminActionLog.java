package com.holos.dashboard;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.Objects;

/**
 * Who (a real platform-staff actor, never a tenant) did what, to which target, and when -- the
 * gap flagged directly against this dashboard: {@code CardBlocked}/{@code CardUnblocked} etc. on
 * the outbox audit trail record the tenant-facing outcome, but nothing distinguishes "an admin
 * did this from the dashboard" from an ordinary tenant-triggered event, and nothing records which
 * admin. Deliberately narrow, not universal middleware over every {@code @PreAuthorize}-admin
 * endpoint (that's a real, separate architectural decision -- e.g. an AOP aspect) -- this covers
 * the highest-risk actions this pass touches: card-block reversal and legal-hold place/release.
 * Extending it to another action is one {@link AdminActionAuditService#record} call, not a schema
 * change.
 */
@Entity
@Table(name = "admin_action_log")
public class AdminActionLog {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 120)
    private String actor;

    @Column(nullable = false, length = 80)
    private String action;

    @Column(name = "target_type", nullable = false, length = 40)
    private String targetType;

    @Column(name = "target_id", nullable = false, length = 120)
    private String targetId;

    @Column(length = 500)
    private String details;

    @Column(name = "occurred_at", nullable = false, updatable = false)
    private Instant occurredAt;

    protected AdminActionLog() {
    }

    public AdminActionLog(String actor, String action, String targetType, String targetId, String details) {
        this.actor = Objects.requireNonNull(actor, "actor");
        this.action = Objects.requireNonNull(action, "action");
        this.targetType = Objects.requireNonNull(targetType, "targetType");
        this.targetId = Objects.requireNonNull(targetId, "targetId");
        this.details = details;
    }

    @PrePersist
    void prePersist() {
        this.occurredAt = Instant.now();
    }

    public Long getId() {
        return id;
    }

    public String getActor() {
        return actor;
    }

    public String getAction() {
        return action;
    }

    public String getTargetType() {
        return targetType;
    }

    public String getTargetId() {
        return targetId;
    }

    public String getDetails() {
        return details;
    }

    public Instant getOccurredAt() {
        return occurredAt;
    }
}

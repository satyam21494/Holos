package com.holos.status;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.Objects;

/** Platform-wide, not tenant-scoped -- an incident (a provider outage, a degraded database)
 * affects every tenant on the shared platform the same way. Created and updated only through
 * {@link SystemStatusService} by an ADMIN (see {@link SystemIncidentAdminController}); never
 * created automatically from an alert firing -- a human decides an incident is real and worth
 * telling tenants about, the same "no fully-automated dunning charge retry" discipline
 * {@code BillingDunningService} already applies to a different kind of automatic action. */
@Entity
@Table(name = "system_incident")
public class SystemIncident {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 200)
    private String title;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private SystemIncidentSeverity severity;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private SystemIncidentStatus status;

    @Column(name = "created_by", nullable = false, length = 160)
    private String createdBy;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @Column(name = "resolved_at")
    private Instant resolvedAt;

    protected SystemIncident() {
    }

    public SystemIncident(String title, SystemIncidentSeverity severity, String createdBy) {
        this.title = Objects.requireNonNull(title, "title");
        this.severity = Objects.requireNonNull(severity, "severity");
        this.status = SystemIncidentStatus.INVESTIGATING;
        this.createdBy = Objects.requireNonNull(createdBy, "createdBy");
    }

    @PrePersist
    void prePersist() {
        Instant now = Instant.now();
        this.createdAt = now;
        this.updatedAt = now;
    }

    @PreUpdate
    void preUpdate() {
        this.updatedAt = Instant.now();
    }

    public void applyUpdate(SystemIncidentStatus newStatus) {
        this.status = Objects.requireNonNull(newStatus, "newStatus");
        if (newStatus == SystemIncidentStatus.RESOLVED) {
            this.resolvedAt = Instant.now();
        }
    }

    public Long getId() { return id; }
    public String getTitle() { return title; }
    public SystemIncidentSeverity getSeverity() { return severity; }
    public SystemIncidentStatus getStatus() { return status; }
    public String getCreatedBy() { return createdBy; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
    public Instant getResolvedAt() { return resolvedAt; }
}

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
import java.time.Duration;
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

    /** D7 (docs/production-launch-roadmap.md): CERT-In's April 2022 Directions make certain
     * incident categories (see {@link CertInIncidentCategory}, Annexure I) mandatorily reportable
     * within 6 hours. {@link #certInDeadline} is locked in at {@link #prePersist} time -- exactly
     * {@code createdAt + 6h} -- once, for the incident's whole life; it never moves even if this
     * flag is set on a later update. */
    @Column(name = "cert_in_reportable", nullable = false)
    private boolean certInReportable;

    @Enumerated(EnumType.STRING)
    @Column(name = "cert_in_category", length = 60)
    private CertInIncidentCategory certInCategory;

    @Column(name = "cert_in_deadline")
    private Instant certInDeadline;

    /** Set only once a human actually files the report with CERT-In -- there is no CERT-In
     * submission API to call automatically, the Directions name email/phone/fax as the real
     * channels. Null means "not yet reported," the state {@code OperationalMetrics}' overdue
     * gauge alerts on. */
    @Column(name = "cert_in_reported_at")
    private Instant certInReportedAt;

    @Column(name = "cert_in_reported_by", length = 160)
    private String certInReportedBy;

    @Column(name = "cert_in_reference", length = 300)
    private String certInReference;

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
        if (certInReportable && certInDeadline == null) {
            this.certInDeadline = now.plus(Duration.ofHours(6));
        }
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

    /** Only meaningful before the incident is first saved -- {@link #prePersist} is what actually
     * computes {@link #certInDeadline} from {@code createdAt}, once, for this incident's whole
     * life. Calling this on an already-persisted incident sets the category but never moves an
     * already-locked-in deadline. */
    public void markCertInReportable(CertInIncidentCategory category) {
        this.certInReportable = true;
        this.certInCategory = Objects.requireNonNull(category, "category");
    }

    public void markCertInReported(String reportedBy, String reference) {
        if (!certInReportable) {
            throw new IllegalStateException("Incident " + id + " was never marked CERT-In reportable");
        }
        this.certInReportedAt = Instant.now();
        this.certInReportedBy = Objects.requireNonNull(reportedBy, "reportedBy");
        this.certInReference = reference;
    }

    public Long getId() { return id; }
    public String getTitle() { return title; }
    public SystemIncidentSeverity getSeverity() { return severity; }
    public SystemIncidentStatus getStatus() { return status; }
    public String getCreatedBy() { return createdBy; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
    public Instant getResolvedAt() { return resolvedAt; }
    public boolean isCertInReportable() { return certInReportable; }
    public CertInIncidentCategory getCertInCategory() { return certInCategory; }
    public Instant getCertInDeadline() { return certInDeadline; }
    public Instant getCertInReportedAt() { return certInReportedAt; }
    public String getCertInReportedBy() { return certInReportedBy; }
    public String getCertInReference() { return certInReference; }
}

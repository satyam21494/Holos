package com.holos.status;

import jakarta.persistence.EntityNotFoundException;
import java.time.Instant;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.dao.DataAccessException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * H3 (docs/production-launch-roadmap.md): a real tenant-facing status page and the real,
 * admin-posted incident timeline behind it -- see {@link SystemStatusController} (public) and
 * {@link SystemIncidentAdminController} (ADMIN-only). Deliberately not auto-populated from
 * Alertmanager firing -- a human decides an incident is real and worth telling tenants about, the
 * same "no fully-automated retry" discipline {@code BillingDunningService} already applies
 * elsewhere in this codebase to a different kind of automatic action.
 */
@Service
@EnableConfigurationProperties(CertInProperties.class)
public class SystemStatusService {

    private static final Logger log = LoggerFactory.getLogger(SystemStatusService.class);
    private static final int RECENT_INCIDENT_WINDOW_DAYS = 14;

    private final SystemIncidentRepository incidentRepository;
    private final SystemIncidentUpdateRepository updateRepository;
    private final CertInProperties certInProperties;

    public SystemStatusService(
            SystemIncidentRepository incidentRepository,
            SystemIncidentUpdateRepository updateRepository,
            CertInProperties certInProperties
    ) {
        this.incidentRepository = incidentRepository;
        this.updateRepository = updateRepository;
        this.certInProperties = certInProperties;
    }

    @Transactional
    public SystemIncident createIncident(String title, SystemIncidentSeverity severity, String message, String createdBy) {
        return createIncident(title, severity, message, createdBy, false, null);
    }

    /** D7: {@code certInReportable}/{@code certInCategory} are set on the entity before the first
     * {@code save()} so {@link SystemIncident#prePersist} computes the real 6-hour {@code
     * certInDeadline} off this incident's actual {@code createdAt}, not a later one. */
    @Transactional
    public SystemIncident createIncident(
            String title, SystemIncidentSeverity severity, String message, String createdBy,
            boolean certInReportable, CertInIncidentCategory certInCategory
    ) {
        SystemIncident draft = new SystemIncident(title, severity, createdBy);
        if (certInReportable) {
            draft.markCertInReportable(certInCategory);
        }
        SystemIncident incident = incidentRepository.save(draft);
        updateRepository.save(new SystemIncidentUpdate(incident.getId(), SystemIncidentStatus.INVESTIGATING, message, createdBy));
        return incident;
    }

    @Transactional
    public SystemIncident postUpdate(Long incidentId, PostIncidentUpdateRequest request, String postedBy) {
        SystemIncident incident = incidentRepository.findById(incidentId)
                .orElseThrow(() -> new EntityNotFoundException("Incident not found: " + incidentId));
        incident.applyUpdate(request.status());
        updateRepository.save(new SystemIncidentUpdate(incidentId, request.status(), request.message(), postedBy));
        return incident;
    }

    /** The public endpoint's whole response, built fresh on every call (no caching) -- a status
     * page is exactly the surface where a stale cached "everything's fine" during a real outage
     * is worse than a slightly slower always-live read. */
    @Transactional(readOnly = true)
    public SystemStatusResponse publicStatus() {
        List<SystemIncident> active;
        List<SystemIncident> recent;
        try {
            active = incidentRepository.findByStatusNotOrderByCreatedAtDesc(SystemIncidentStatus.RESOLVED);
            recent = incidentRepository.findByStatusAndResolvedAtAfterOrderByResolvedAtDesc(
                    SystemIncidentStatus.RESOLVED, Instant.now().minus(RECENT_INCIDENT_WINDOW_DAYS, ChronoUnit.DAYS));
        } catch (DataAccessException ex) {
            // The database itself being unreachable is this method's own real DB-connectivity
            // signal -- no separate probe needed, and no exception should propagate into a 500
            // that would make the status page itself fail during the exact outage a tenant is
            // checking it for.
            log.warn("Database unreachable while computing system status; reporting MAJOR_OUTAGE: {}", ex.getMessage());
            return new SystemStatusResponse(SystemHealth.MAJOR_OUTAGE, List.of(), List.of());
        }
        return new SystemStatusResponse(computeHealth(active), toResponses(active), toResponses(recent));
    }

    @Transactional(readOnly = true)
    public List<SystemIncidentResponse> listAll() {
        return toResponses(incidentRepository.findAllByOrderByCreatedAtDesc());
    }

    @Transactional(readOnly = true)
    public SystemIncidentResponse toResponse(SystemIncident incident) {
        return toResponses(List.of(incident)).get(0);
    }

    /** D7: incidents past their CERT-In deadline with no report filed yet -- what {@code
     * OperationalMetrics}' overdue gauge counts and the admin "still owe CERT-In a report" view
     * lists, oldest deadline first. */
    @Transactional(readOnly = true)
    public List<SystemIncidentResponse> overdueCertInReports() {
        return toResponses(incidentRepository.findByCertInReportableTrueAndCertInReportedAtIsNullOrderByCertInDeadlineAsc().stream()
                .filter(incident -> incident.getCertInDeadline() != null && incident.getCertInDeadline().isBefore(Instant.now()))
                .toList());
    }

    @Transactional
    public SystemIncidentResponse markCertInReported(Long incidentId, String reportedBy, String reference) {
        SystemIncident incident = incidentRepository.findById(incidentId)
                .orElseThrow(() -> new EntityNotFoundException("Incident not found: " + incidentId));
        incident.markCertInReported(reportedBy, reference);
        return toResponse(incident);
    }

    /** A draft only -- CERT-In's own Directions publish no fixed mandatory report-content format
     * and offer no submission API; a human reviews and actually files this via the real channels
     * (email {@code incident@cert-in.org.in}, phone 1800-11-4949, fax 1800-11-6969) named in the
     * Directions themselves, then calls {@link #markCertInReported}. */
    @Transactional(readOnly = true)
    public String certInReportDraft(Long incidentId) {
        SystemIncident incident = incidentRepository.findById(incidentId)
                .orElseThrow(() -> new EntityNotFoundException("Incident not found: " + incidentId));
        if (!incident.isCertInReportable()) {
            throw new IllegalStateException("Incident " + incidentId + " was never marked CERT-In reportable");
        }
        List<SystemIncidentUpdate> timeline = updateRepository.findByIncidentIdOrderByPostedAtAsc(incidentId);
        DateTimeFormatter fmt = DateTimeFormatter.ofPattern("dd MMM yyyy HH:mm 'UTC'").withZone(ZoneOffset.UTC);
        StringBuilder draft = new StringBuilder();
        draft.append("DRAFT -- for human review before submission. Not CERT-In's official format;\n")
                .append("the Directions (No. 20(3)/2022-CERT-In) publish no fixed mandatory template.\n")
                .append("Submit via: email incident@cert-in.org.in, phone 1800-11-4949, fax 1800-11-6969.\n\n")
                .append("Incident: ").append(incident.getTitle()).append('\n')
                .append("Category (Annexure I): ").append(incident.getCertInCategory().getOfficialDescription()).append('\n')
                .append("Severity: ").append(incident.getSeverity()).append('\n')
                .append("Noticed at: ").append(fmt.format(incident.getCreatedAt())).append('\n')
                .append("Reporting deadline (6h): ").append(fmt.format(incident.getCertInDeadline())).append('\n')
                .append("Current status: ").append(incident.getStatus())
                .append(incident.getResolvedAt() != null ? " (resolved " + fmt.format(incident.getResolvedAt()) + ")" : "")
                .append("\n\nTimeline:\n");
        for (SystemIncidentUpdate update : timeline) {
            draft.append("  ").append(fmt.format(update.getPostedAt())).append(" [").append(update.getStatus()).append("] ")
                    .append(update.getMessage()).append('\n');
        }
        draft.append("\nPoint of Contact (Annexure II):\n")
                .append("  Name: ").append(placeholder(certInProperties.getName())).append('\n')
                .append("  Designation: ").append(placeholder(certInProperties.getDesignation())).append('\n')
                .append("  Organisation: ").append(placeholder(certInProperties.getOrganisation())).append('\n')
                .append("  Office Address: ").append(placeholder(certInProperties.getOfficeAddress())).append('\n')
                .append("  Email: ").append(placeholder(certInProperties.getEmail())).append('\n')
                .append("  Mobile: ").append(placeholder(certInProperties.getMobile())).append('\n')
                .append("  Office Phone: ").append(placeholder(certInProperties.getOfficePhone())).append('\n')
                .append("  Office Fax: ").append(placeholder(certInProperties.getOfficeFax())).append('\n');
        return draft.toString();
    }

    private String placeholder(String value) {
        return value == null || value.isBlank() ? "<CONFIGURE agent.cert-in.poc.*>" : value;
    }

    private SystemHealth computeHealth(List<SystemIncident> activeIncidents) {
        boolean hasCritical = activeIncidents.stream().anyMatch(incident -> incident.getSeverity() == SystemIncidentSeverity.CRITICAL);
        if (hasCritical) {
            return SystemHealth.MAJOR_OUTAGE;
        }
        return activeIncidents.isEmpty() ? SystemHealth.OPERATIONAL : SystemHealth.DEGRADED_PERFORMANCE;
    }

    private List<SystemIncidentResponse> toResponses(List<SystemIncident> incidents) {
        return incidents.stream().map(incident -> new SystemIncidentResponse(
                incident.getId(), incident.getTitle(), incident.getSeverity(), incident.getStatus(),
                incident.getCreatedAt(), incident.getResolvedAt(),
                updateRepository.findByIncidentIdOrderByPostedAtAsc(incident.getId()).stream()
                        .map(SystemIncidentUpdateResponse::from).toList(),
                incident.isCertInReportable(), incident.getCertInCategory(),
                incident.getCertInDeadline(), incident.getCertInReportedAt()
        )).toList();
    }
}

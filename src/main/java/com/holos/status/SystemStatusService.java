package com.holos.status;

import jakarta.persistence.EntityNotFoundException;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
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
public class SystemStatusService {

    private static final Logger log = LoggerFactory.getLogger(SystemStatusService.class);
    private static final int RECENT_INCIDENT_WINDOW_DAYS = 14;

    private final SystemIncidentRepository incidentRepository;
    private final SystemIncidentUpdateRepository updateRepository;

    public SystemStatusService(SystemIncidentRepository incidentRepository, SystemIncidentUpdateRepository updateRepository) {
        this.incidentRepository = incidentRepository;
        this.updateRepository = updateRepository;
    }

    @Transactional
    public SystemIncident createIncident(String title, SystemIncidentSeverity severity, String message, String createdBy) {
        SystemIncident incident = incidentRepository.save(new SystemIncident(title, severity, createdBy));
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
                        .map(SystemIncidentUpdateResponse::from).toList()
        )).toList();
    }
}

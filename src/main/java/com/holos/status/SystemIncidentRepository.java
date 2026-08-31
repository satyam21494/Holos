package com.holos.status;

import java.time.Instant;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SystemIncidentRepository extends JpaRepository<SystemIncident, Long> {

    /** Every incident not yet RESOLVED -- what a status page's "active incidents" section shows,
     * and what {@link SystemStatusService#currentHealth} checks the worst severity across. */
    List<SystemIncident> findByStatusNotOrderByCreatedAtDesc(SystemIncidentStatus status);

    /** RESOLVED incidents from the recent window -- a status page's "recent history" section. */
    List<SystemIncident> findByStatusAndResolvedAtAfterOrderByResolvedAtDesc(SystemIncidentStatus status, Instant after);

    /** Everything, newest first -- the admin management view. */
    List<SystemIncident> findAllByOrderByCreatedAtDesc();

    /** D7: what {@code OperationalMetrics}' overdue-report gauge counts -- a CERT-In-reportable
     * incident whose 6-hour deadline has passed with no report recorded yet. Reused for the
     * "approaching deadline" warning gauge too, with a future {@code deadlineBefore} bound instead
     * of {@code Instant.now()}. */
    long countByCertInReportableTrueAndCertInReportedAtIsNullAndCertInDeadlineBefore(Instant deadlineBefore);

    /** Every CERT-In-reportable incident not yet reported, oldest deadline first -- the admin
     * "still owe CERT-In a report" view. */
    List<SystemIncident> findByCertInReportableTrueAndCertInReportedAtIsNullOrderByCertInDeadlineAsc();
}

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
}

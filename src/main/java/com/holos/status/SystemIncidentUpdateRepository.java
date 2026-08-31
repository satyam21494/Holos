package com.holos.status;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SystemIncidentUpdateRepository extends JpaRepository<SystemIncidentUpdate, Long> {
    List<SystemIncidentUpdate> findByIncidentIdOrderByPostedAtAsc(Long incidentId);
}

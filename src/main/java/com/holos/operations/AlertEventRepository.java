package com.holos.operations;

import java.util.*;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AlertEventRepository extends JpaRepository<AlertEvent, Long> {
    List<AlertEvent> findByTenantIdOrderByLastSeenAtDesc(String tenantId);
    Optional<AlertEvent> findByTenantIdAndIncidentKeyAndStatusNot(String tenantId, String incidentKey, AlertStatus status);
    Optional<AlertEvent> findByTenantIdAndEventId(String tenantId, String eventId);
}

package com.holos.operations;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AlertNotificationRepository extends JpaRepository<AlertNotification, Long> {
    List<AlertNotification> findByTenantIdOrderByIdDesc(String tenantId);
}

package com.holos.monitoring;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
public interface SupervisorActionRepository extends JpaRepository<SupervisorAction, String> {
    List<SupervisorAction> findByTenantIdAndSessionIdOrderByCreatedAtDesc(String tenantId, String sessionId);
}

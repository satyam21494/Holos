package com.holos.queue;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
public interface CallQueueRepository extends JpaRepository<CallQueue, Long> {
    List<CallQueue> findByTenantIdOrderByCreatedAtDesc(String tenantId);
    Optional<CallQueue> findByTenantIdAndQueueId(String tenantId, String queueId);
}

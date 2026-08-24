package com.holos.operations;

import java.util.*;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ReviewerQueueRepository extends JpaRepository<ReviewerQueueItem, Long> {
    List<ReviewerQueueItem> findByTenantIdOrderByCreatedAtDesc(String tenantId);
    Optional<ReviewerQueueItem> findByTenantIdAndQueueId(String tenantId, String queueId);
}

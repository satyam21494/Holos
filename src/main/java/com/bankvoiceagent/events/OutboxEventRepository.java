package com.bankvoiceagent.events;

import java.util.List;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

public interface OutboxEventRepository extends JpaRepository<OutboxEvent, Long> {

    List<OutboxEvent> findByStatusOrderByCreatedAtAsc(OutboxEventStatus status);

    List<OutboxEvent> findByStatusOrderByCreatedAtAsc(OutboxEventStatus status, Pageable pageable);

    List<OutboxEvent> findByTenantIdOrderByCreatedAtDesc(String tenantId, Pageable pageable);

    long countByStatus(OutboxEventStatus status);

    long countByImmutableHashIsNotNull();

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select event from OutboxEvent event where event.status = :status order by event.createdAt asc")
    List<OutboxEvent> lockBatchByStatus(OutboxEventStatus status, Pageable pageable);
}

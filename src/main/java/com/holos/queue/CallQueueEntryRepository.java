package com.holos.queue;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
public interface CallQueueEntryRepository extends JpaRepository<CallQueueEntry, String> {
    List<CallQueueEntry> findByTenantIdAndQueueIdAndEntryStatus(String tenantId, String queueId, QueueEntryStatus status);
    List<CallQueueEntry> findByTenantIdAndQueueIdOrderByEnqueuedAtAsc(String tenantId, String queueId);
    Optional<CallQueueEntry> findByTenantIdAndEntryId(String tenantId, String entryId);
}

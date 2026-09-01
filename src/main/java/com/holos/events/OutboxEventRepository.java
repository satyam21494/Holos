package com.holos.events;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface OutboxEventRepository extends JpaRepository<OutboxEvent, Long> {

    List<OutboxEvent> findByStatusOrderByCreatedAtAsc(OutboxEventStatus status);

    List<OutboxEvent> findByStatusOrderByCreatedAtAsc(OutboxEventStatus status, Pageable pageable);

    List<OutboxEvent> findByTenantIdOrderByCreatedAtDesc(String tenantId, Pageable pageable);

    long countByStatus(OutboxEventStatus status);

    long countByImmutableHashIsNotNull();

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select event from OutboxEvent event where event.status = :status order by event.createdAt asc")
    List<OutboxEvent> lockBatchByStatus(OutboxEventStatus status, Pageable pageable);

    /**
     * A second, independent cursor over the same table — see the migration that added
     * {@code clickhouse_synced_at} for why this can't reuse {@link #lockBatchByStatus}. Filtered to
     * {@code types} rather than every outbox event: {@code aggregateId} only means "call id" for
     * call-lifecycle event types (today, only {@code CallCompleted}) — an auth session id or a
     * billing case id landing in {@code call_events.call_id} would silently corrupt
     * {@code call_summary_mv}'s per-call aggregation with rows that were never a call at all.
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select event from OutboxEvent event where event.clickhouseSyncedAt is null "
            + "and event.type in :types order by event.createdAt asc")
    List<OutboxEvent> lockBatchUnsyncedToClickHouse(@Param("types") Collection<String> types, Pageable pageable);

    /** A third independent cursor, for {@code WebhookDeliveryRelay} — see
     * {@code OutboxEvent.webhookFannedOutAt}'s own javadoc for why this can't reuse either of the
     * two batch-claim queries above. Deliberately not filtered by event type: unlike the
     * ClickHouse sink (scoped to call-lifecycle events only, since {@code aggregateId} only means
     * "call id" for those), a webhook subscription can name any event type at all, so every event
     * is a fan-out candidate. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select event from OutboxEvent event where event.webhookFannedOutAt is null "
            + "order by event.createdAt asc")
    List<OutboxEvent> lockBatchUnfannedOutForWebhooks(Pageable pageable);

    /** Admin-dashboard audit-log search -- every filter optional, {@code query} matching the event
     * id or aggregate id substring, case-insensitively (the two identifiers an operator following
     * up on a specific case actually has in hand). */
    @Query("select event from OutboxEvent event where "
            + "(:tenantId is null or event.tenantId = :tenantId) and "
            + "(:type is null or event.type = :type) and "
            + "(:query is null or lower(event.eventId) like :query or lower(event.aggregateId) like :query) "
            + "order by event.createdAt desc")
    Page<OutboxEvent> search(
            @Param("tenantId") String tenantId, @Param("type") String type, @Param("query") String query,
            Pageable pageable);

    /** Health-check support: the oldest event still sitting in {@code PENDING} tells you how stale
     * the relay backlog actually is, not just whether one exists -- a queue with 3 pending events
     * from 2 seconds ago is healthy; one with 3 pending events from 2 hours ago is not, and {@link
     * #countByStatus} alone can't tell those apart. */
    Optional<OutboxEvent> findFirstByStatusOrderByCreatedAtAsc(OutboxEventStatus status);
}

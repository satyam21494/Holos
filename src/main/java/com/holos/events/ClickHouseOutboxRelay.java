package com.holos.events;

import com.holos.config.ClickHouseRelayProperties;
import java.time.Instant;
import java.util.List;
import java.util.Set;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.data.domain.PageRequest;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Drains outbox rows into {@code holos_analytics.call_events} — structurally
 * {@code KafkaOutboxRelay} applied to a second, independent destination, the sink Stage 0 deferred
 * ("the sink from the Postgres outbox into ClickHouse is not wired yet"). Disabled by default, the
 * same opt-in discipline every scheduled relay and every new provider integration in this codebase
 * already follows.
 *
 * <p><b>Only call-lifecycle event types are synced</b> ({@link #CALL_SCOPED_EVENT_TYPES}, today just
 * {@code CallCompleted}), not every outbox row. {@code aggregateId} only means "call id" for those
 * types — an auth session id, a billing case id, or a usage-ledger id landing in
 * {@code call_events.call_id} would silently corrupt {@code call_summary_mv}'s per-call aggregation
 * with rows that were never a call at all. Checked this against the actual schema before wiring
 * blindly: {@code call_summary_mv} aggregates {@code min/max(occurred_at)} and a count per
 * {@code (tenant_id, call_id)}, which only means anything if every row sharing a {@code call_id} is
 * actually an event about that call.
 *
 * <p><b>A real, named gap inherited from the current event vocabulary, not something this slice
 * fixes:</b> {@code CallCompleted} is the only call-lifecycle event that exists today — there is no
 * {@code CallStarted} counterpart — so {@code call_summary_mv}'s {@code min}/{@code max} per call
 * currently coincide (both equal the single completion timestamp) rather than spanning a real call
 * duration. The completion event's own payload already carries {@code durationSeconds} directly
 * (queryable via {@code JSONExtractFloat(payload, 'durationSeconds')}), so this sink still has real
 * analytical value; the materialized view just has less to aggregate until a wider event vocabulary
 * exists. Publishing new lifecycle events is a separate, larger change this slice does not attempt.
 *
 * <p><b>At-least-once delivery into a table with no dedup key — a real, accepted tradeoff, not
 * silently hidden.</b> {@code call_events} is a plain {@code MergeTree}, not a
 * {@code ReplacingMergeTree}; if the ClickHouse insert succeeds but this process crashes before
 * {@link OutboxEvent#markClickHouseSynced} commits, the same batch is retried on the next poll and
 * can produce duplicate {@code event_id} rows. Inserting to ClickHouse before marking synced (the
 * same order {@code KafkaOutboxRelay} uses for its own destination) favors a duplicate over a lost
 * event — the safer failure mode for an analytics sink, but a downstream query that doesn't
 * de-duplicate by {@code event_id} (e.g. via {@code argMax}/{@code any}) would over-count.
 */
@Component
@ConditionalOnProperty(prefix = "agent.clickhouse-relay", name = "enabled", havingValue = "true")
@EnableConfigurationProperties(ClickHouseRelayProperties.class)
public class ClickHouseOutboxRelay {

    private static final Logger log = LoggerFactory.getLogger(ClickHouseOutboxRelay.class);

    private static final Set<String> CALL_SCOPED_EVENT_TYPES = Set.of("CallCompleted");

    private final OutboxEventRepository repository;
    private final ClickHouseSinkClient sinkClient;
    private final ClickHouseRelayProperties properties;

    public ClickHouseOutboxRelay(
            OutboxEventRepository repository,
            ClickHouseSinkClient sinkClient,
            ClickHouseRelayProperties properties
    ) {
        this.repository = repository;
        this.sinkClient = sinkClient;
        this.properties = properties;
    }

    @Scheduled(fixedDelayString = "${agent.clickhouse-relay.fixed-delay}")
    @Transactional
    public void syncPendingEvents() {
        List<OutboxEvent> batch = repository.lockBatchUnsyncedToClickHouse(
                CALL_SCOPED_EVENT_TYPES, PageRequest.of(0, properties.getBatchSize())
        );
        if (batch.isEmpty()) {
            return;
        }
        try {
            sinkClient.insert(batch.stream().map(CallEventRow::from).toList());
            Instant syncedAt = Instant.now();
            batch.forEach(event -> event.markClickHouseSynced(syncedAt));
            repository.saveAll(batch);
            log.info("ClickHouse sync succeeded events={}", batch.size());
        } catch (RuntimeException exception) {
            // Left unsynced deliberately — no attempt-count/dead-letter bookkeeping the way
            // markFailed gives the Kafka relay: an analytics row that keeps failing is retried
            // forever at the poll interval rather than permanently abandoned, since there is no
            // equivalent of a lost audit record here, only a delayed analytics one.
            log.warn("ClickHouse sync failed events={}; will retry next poll", batch.size(), exception);
        }
    }
}

-- Stage 5: the ClickHouse sink, closing the Stage 0 item deferred since the beginning of this
-- rebuild ("the sink from the Postgres outbox into ClickHouse is not wired yet" — see
-- infra/analytics/clickhouse-init/001_call_events.sql, whose schema this column exists to feed).
--
-- Deliberately a separate column from the existing status/publish_attempts/published_at/failed_at
-- group, not a shared one: those columns track delivery to the Kafka audit-events topic
-- specifically (KafkaOutboxRelay's own concern), and ClickHouse sync is a second, independent
-- destination with its own progress to track. Reusing "status" for both would mean one relay
-- marking a row PUBLISHED could make it invisible to the other relay's own polling query — the two
-- destinations need two independent cursors over the same table, not one shared one.
ALTER TABLE outbox_events
    ADD COLUMN clickhouse_synced_at TIMESTAMP(6) WITH TIME ZONE;

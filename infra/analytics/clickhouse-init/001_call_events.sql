-- Stage 0 of the rebuild plan: the analytics store the console (Stage 5) and post-call intelligence
-- (Stage 4) read from. Postgres stays the transactional source of truth for everything that needs a
-- foreign key or a transaction; this is for the query shapes Postgres is the wrong tool for —
-- call-level aggregation across millions of rows.
--
-- The sink from the Postgres outbox into call_events is not wired yet. This establishes the schema
-- so that work has a fixed target; it does not claim the pipeline is live.

CREATE DATABASE IF NOT EXISTS holos_analytics;

CREATE TABLE IF NOT EXISTS holos_analytics.call_events
(
    event_id     String,
    tenant_id    LowCardinality(String),
    call_id      String,
    event_type   LowCardinality(String),
    occurred_at  DateTime64(3),
    payload      String  -- raw JSON; queried with JSONExtract* rather than normalised into columns
)
ENGINE = MergeTree
ORDER BY (tenant_id, occurred_at);

-- One row per call: first/last event time (a proxy for duration until usage_ledger data is also
-- flowing into this store), and the event count as a coarse activity signal.
CREATE MATERIALIZED VIEW IF NOT EXISTS holos_analytics.call_summary_mv
ENGINE = AggregatingMergeTree
ORDER BY (tenant_id, call_id)
AS
SELECT
    tenant_id,
    call_id,
    minState(occurred_at) AS started_at_state,
    maxState(occurred_at) AS ended_at_state,
    countState()          AS event_count_state
FROM holos_analytics.call_events
GROUP BY tenant_id, call_id;

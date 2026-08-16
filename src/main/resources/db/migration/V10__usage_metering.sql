-- Stage 0 of the rebuild plan: per-component usage metering, the ledger the platform bills from.
-- Append-only by convention (no update/delete path is exposed) so a correction is a new offsetting
-- row, not an edit to what already happened.

CREATE TABLE usage_ledger (
    id           BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    tenant_id    VARCHAR(80) NOT NULL,
    call_id      VARCHAR(120) NOT NULL,
    component    VARCHAR(40) NOT NULL,
    quantity     DECIMAL(18, 6) NOT NULL,
    unit         VARCHAR(20) NOT NULL,
    occurred_at  TIMESTAMP NOT NULL,
    recorded_at  TIMESTAMP NOT NULL
);

CREATE INDEX idx_usage_ledger_tenant_occurred ON usage_ledger (tenant_id, occurred_at);
CREATE INDEX idx_usage_ledger_call ON usage_ledger (call_id);

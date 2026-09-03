-- Integration-console metadata is separate from the existing provider connection APIs.
CREATE TABLE integration_console_state (
    tenant_id VARCHAR(80) NOT NULL,
    connection_key VARCHAR(120) NOT NULL,
    connection_id BIGINT NOT NULL,
    provider VARCHAR(40) NOT NULL,
    mapping_json TEXT,
    mapping_enabled BOOLEAN NOT NULL DEFAULT FALSE,
    refresh_token TEXT,
    expires_at TIMESTAMP(6) WITH TIME ZONE,
    diagnostic_status VARCHAR(40),
    diagnostic_message VARCHAR(500),
    checked_at TIMESTAMP(6) WITH TIME ZONE,
    latency_ms BIGINT,
    last_successful_at TIMESTAMP(6) WITH TIME ZONE,
    PRIMARY KEY (tenant_id, connection_key)
);

CREATE TABLE integration_console_activity (
    id VARCHAR(80) PRIMARY KEY,
    tenant_id VARCHAR(80) NOT NULL,
    connection_key VARCHAR(120) NOT NULL,
    action VARCHAR(50) NOT NULL,
    status VARCHAR(40) NOT NULL,
    actor VARCHAR(200) NOT NULL,
    message VARCHAR(500) NOT NULL,
    occurred_at TIMESTAMP(6) WITH TIME ZONE NOT NULL
);
CREATE INDEX ix_integration_activity_tenant ON integration_console_activity(tenant_id, occurred_at);

CREATE TABLE integration_console_sync_job (
    id VARCHAR(80) PRIMARY KEY,
    tenant_id VARCHAR(80) NOT NULL,
    connection_key VARCHAR(120) NOT NULL,
    connection_id BIGINT NOT NULL,
    provider VARCHAR(40) NOT NULL,
    idempotency_key VARCHAR(120) NOT NULL,
    request_hash VARCHAR(64) NOT NULL,
    interaction_json TEXT NOT NULL,
    status VARCHAR(40) NOT NULL,
    attempts INT NOT NULL DEFAULT 0,
    message VARCHAR(500) NOT NULL,
    created_at TIMESTAMP(6) WITH TIME ZONE NOT NULL,
    updated_at TIMESTAMP(6) WITH TIME ZONE NOT NULL,
    next_attempt_at TIMESTAMP(6) WITH TIME ZONE,
    CONSTRAINT uk_integration_sync_dedup UNIQUE(tenant_id, connection_key, idempotency_key)
);
CREATE INDEX ix_integration_sync_tenant ON integration_console_sync_job(tenant_id, connection_key, created_at);

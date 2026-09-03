CREATE TABLE mcp_connector (
    id VARCHAR(36) PRIMARY KEY,
    tenant_id VARCHAR(80) NOT NULL,
    name VARCHAR(120) NOT NULL,
    endpoint_url VARCHAR(2000) NOT NULL,
    encrypted_bearer TEXT,
    enabled BOOLEAN NOT NULL,
    revision BIGINT NOT NULL,
    tools_json TEXT NOT NULL,
    protocol_version VARCHAR(30),
    last_test_status VARCHAR(30),
    last_test_at TIMESTAMP WITH TIME ZONE,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL,
    CONSTRAINT uq_mcp_connector_tenant_name UNIQUE (tenant_id, name)
);
CREATE INDEX idx_mcp_connector_tenant ON mcp_connector (tenant_id);

CREATE TABLE mcp_call_approval (
    token_hash VARCHAR(64) PRIMARY KEY,
    tenant_id VARCHAR(80) NOT NULL,
    connector_id VARCHAR(36) NOT NULL,
    connector_revision BIGINT NOT NULL,
    actor VARCHAR(200) NOT NULL,
    payload_hash VARCHAR(64) NOT NULL,
    expires_at TIMESTAMP WITH TIME ZONE NOT NULL,
    consumed BOOLEAN NOT NULL,
    FOREIGN KEY (connector_id) REFERENCES mcp_connector(id) ON DELETE CASCADE
);
CREATE INDEX idx_mcp_approval_expiry ON mcp_call_approval (expires_at);

CREATE TABLE mcp_connector_activity (
    id VARCHAR(36) PRIMARY KEY,
    tenant_id VARCHAR(80) NOT NULL,
    connector_id VARCHAR(36) NOT NULL,
    action VARCHAR(30) NOT NULL,
    status VARCHAR(30) NOT NULL,
    actor VARCHAR(200) NOT NULL,
    tool_name VARCHAR(128),
    duration_ms BIGINT NOT NULL,
    occurred_at TIMESTAMP WITH TIME ZONE NOT NULL
);
CREATE INDEX idx_mcp_activity_tenant_connector ON mcp_connector_activity (tenant_id, connector_id, occurred_at);

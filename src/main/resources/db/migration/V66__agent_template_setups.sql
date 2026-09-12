CREATE TABLE agent_template_setup (
    id VARCHAR(36) PRIMARY KEY,
    tenant_id VARCHAR(80) NOT NULL,
    agent_id VARCHAR(80) NOT NULL,
    template_id VARCHAR(80) NOT NULL,
    config_json TEXT NOT NULL,
    revision BIGINT NOT NULL DEFAULT 0
);
CREATE INDEX idx_template_setup_tenant ON agent_template_setup(tenant_id);

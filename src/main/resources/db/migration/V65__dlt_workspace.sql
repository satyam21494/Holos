CREATE TABLE dlt_workspace_resource (
    id VARCHAR(80) PRIMARY KEY,
    tenant_id VARCHAR(80) NOT NULL,
    resource_type VARCHAR(20) NOT NULL,
    name VARCHAR(200) NOT NULL,
    status VARCHAR(30) NOT NULL,
    sender_id VARCHAR(20),
    external_id VARCHAR(120),
    provider VARCHAR(30),
    category VARCHAR(40),
    content_text VARCHAR(2000),
    variables_json TEXT NOT NULL,
    agent_ids_json TEXT NOT NULL,
    rejection_reason VARCHAR(500),
    submitted_at TIMESTAMP(6) WITH TIME ZONE,
    decided_at TIMESTAMP(6) WITH TIME ZONE,
    created_at TIMESTAMP(6) WITH TIME ZONE NOT NULL,
    updated_at TIMESTAMP(6) WITH TIME ZONE NOT NULL,
    revision BIGINT NOT NULL
);
CREATE UNIQUE INDEX uq_dlt_resource_tenant_external ON dlt_workspace_resource(tenant_id, resource_type, external_id);
CREATE INDEX idx_dlt_resource_tenant_type ON dlt_workspace_resource(tenant_id, resource_type, updated_at);

CREATE TABLE dlt_workspace_draft (
    tenant_id VARCHAR(80) PRIMARY KEY,
    draft_json TEXT NOT NULL,
    updated_by VARCHAR(120),
    updated_at TIMESTAMP(6) WITH TIME ZONE NOT NULL,
    revision BIGINT NOT NULL
);

CREATE TABLE dlt_workspace_evidence (
    id VARCHAR(80) PRIMARY KEY,
    tenant_id VARCHAR(80) NOT NULL,
    step_key VARCHAR(40) NOT NULL,
    file_name VARCHAR(180) NOT NULL,
    media_type VARCHAR(80) NOT NULL,
    byte_size BIGINT NOT NULL,
    sha256 VARCHAR(64) NOT NULL,
    encrypted_content TEXT NOT NULL,
    uploaded_by VARCHAR(120),
    uploaded_at TIMESTAMP(6) WITH TIME ZONE NOT NULL
);
CREATE INDEX idx_dlt_evidence_tenant ON dlt_workspace_evidence(tenant_id, uploaded_at);

CREATE TABLE dlt_workspace_reminder (
    id VARCHAR(80) PRIMARY KEY,
    tenant_id VARCHAR(80) NOT NULL,
    step_key VARCHAR(40) NOT NULL,
    scheduled_for TIMESTAMP(6) WITH TIME ZONE NOT NULL,
    note VARCHAR(500),
    status VARCHAR(20) NOT NULL,
    created_by VARCHAR(120),
    created_at TIMESTAMP(6) WITH TIME ZONE NOT NULL,
    completed_at TIMESTAMP(6) WITH TIME ZONE
);
CREATE INDEX idx_dlt_reminder_tenant_due ON dlt_workspace_reminder(tenant_id, status, scheduled_for);

CREATE TABLE dlt_workspace_audit (
    id VARCHAR(80) PRIMARY KEY,
    tenant_id VARCHAR(80) NOT NULL,
    action VARCHAR(60) NOT NULL,
    resource_type VARCHAR(30) NOT NULL,
    resource_id VARCHAR(80),
    previous_status VARCHAR(30),
    new_status VARCHAR(30),
    actor VARCHAR(120),
    summary VARCHAR(500) NOT NULL,
    occurred_at TIMESTAMP(6) WITH TIME ZONE NOT NULL
);
CREATE INDEX idx_dlt_audit_tenant_time ON dlt_workspace_audit(tenant_id, occurred_at);

-- Preserve the approvals tenants already completed through the original single-registration
-- workflow. The new registry is additive: these become the first approved sender and template,
-- while future records can be created and versioned independently.
INSERT INTO dlt_workspace_resource(
    id, tenant_id, resource_type, name, status, sender_id, external_id, provider, category,
    content_text, variables_json, agent_ids_json, submitted_at, decided_at, created_at, updated_at, revision
)
SELECT CONCAT('dlt_legacy_sender_', id), tenant_id, 'SENDER', approved_sender_id, 'APPROVED',
       approved_sender_id, approved_sender_id, NULL, NULL, NULL, '[]', '[]',
       created_at, updated_at, created_at, updated_at, 1
FROM tenant_dlt_registration
WHERE approved_sender_id IS NOT NULL;

INSERT INTO dlt_workspace_resource(
    id, tenant_id, resource_type, name, status, sender_id, external_id, provider, category,
    content_text, variables_json, agent_ids_json, submitted_at, decided_at, created_at, updated_at, revision
)
SELECT CONCAT('dlt_legacy_template_', id), tenant_id, 'TEMPLATE', dlt_template_id, 'APPROVED',
       approved_sender_id, dlt_template_id, NULL, 'SERVICE', template_text, '[]', '[]',
       created_at, updated_at, created_at, updated_at, 1
FROM tenant_dlt_registration
WHERE dlt_template_id IS NOT NULL AND template_text IS NOT NULL;

ALTER TABLE call_sessions ADD COLUMN IF NOT EXISTS confidence DECIMAL(5, 4) NOT NULL DEFAULT 0;
ALTER TABLE call_sessions ADD COLUMN IF NOT EXISTS operator_state VARCHAR(30) NOT NULL DEFAULT 'AI';
ALTER TABLE call_sessions ADD COLUMN IF NOT EXISTS operator_user VARCHAR(120);
ALTER TABLE call_sessions ADD COLUMN IF NOT EXISTS operator_updated_at TIMESTAMP WITH TIME ZONE;

CREATE TABLE IF NOT EXISTS call_tool_call (
    id BIGSERIAL PRIMARY KEY,
    tool_call_id VARCHAR(80) NOT NULL UNIQUE,
    session_id VARCHAR(120) NOT NULL,
    tenant_id VARCHAR(80) NOT NULL,
    tool_name VARCHAR(120) NOT NULL,
    reference_id VARCHAR(120),
    status VARCHAR(30) NOT NULL,
    started_at TIMESTAMP WITH TIME ZONE NOT NULL,
    completed_at TIMESTAMP WITH TIME ZONE,
    args_redacted_json TEXT,
    result_redacted_json TEXT
);
CREATE INDEX IF NOT EXISTS ix_call_tool_call_tenant_session ON call_tool_call(tenant_id, session_id, started_at);

CREATE TABLE IF NOT EXISTS operator_alert_rule (
    id BIGSERIAL PRIMARY KEY,
    rule_id VARCHAR(80) NOT NULL UNIQUE,
    tenant_id VARCHAR(80) NOT NULL,
    name VARCHAR(200) NOT NULL,
    metric VARCHAR(80) NOT NULL,
    threshold DECIMAL(18, 4) NOT NULL,
    severity VARCHAR(30) NOT NULL,
    enabled BOOLEAN NOT NULL DEFAULT TRUE,
    notification_channels_json TEXT NOT NULL DEFAULT '[]',
    created_at TIMESTAMP WITH TIME ZONE NOT NULL,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL
);
CREATE INDEX IF NOT EXISTS ix_operator_alert_rule_tenant ON operator_alert_rule(tenant_id, enabled);

CREATE TABLE IF NOT EXISTS operator_alert_event (
    id BIGSERIAL PRIMARY KEY,
    event_id VARCHAR(80) NOT NULL UNIQUE,
    tenant_id VARCHAR(80) NOT NULL,
    rule_id VARCHAR(80) NOT NULL,
    incident_key VARCHAR(160) NOT NULL,
    metric VARCHAR(80) NOT NULL,
    observed_value DECIMAL(18, 4) NOT NULL,
    threshold DECIMAL(18, 4) NOT NULL,
    severity VARCHAR(30) NOT NULL,
    status VARCHAR(30) NOT NULL,
    summary VARCHAR(500) NOT NULL,
    first_seen_at TIMESTAMP WITH TIME ZONE NOT NULL,
    last_seen_at TIMESTAMP WITH TIME ZONE NOT NULL,
    acknowledged_at TIMESTAMP WITH TIME ZONE,
    acknowledged_by VARCHAR(120),
    resolved_at TIMESTAMP WITH TIME ZONE,
    resolved_by VARCHAR(120)
);
CREATE INDEX IF NOT EXISTS ix_operator_alert_event_tenant_status ON operator_alert_event(tenant_id, status, last_seen_at);

CREATE TABLE IF NOT EXISTS operator_alert_notification (
    id BIGSERIAL PRIMARY KEY,
    event_id VARCHAR(80) NOT NULL,
    tenant_id VARCHAR(80) NOT NULL,
    channel VARCHAR(40) NOT NULL,
    recipient VARCHAR(200),
    status VARCHAR(30) NOT NULL,
    sent_at TIMESTAMP WITH TIME ZONE,
    error_message VARCHAR(500)
);

CREATE TABLE IF NOT EXISTS qa_rubric_version (
    id BIGSERIAL PRIMARY KEY,
    version_id VARCHAR(80) NOT NULL UNIQUE,
    rubric_id VARCHAR(80) NOT NULL,
    tenant_id VARCHAR(80) NOT NULL,
    version_number INTEGER NOT NULL,
    criteria_json TEXT NOT NULL,
    status VARCHAR(30) NOT NULL,
    change_note VARCHAR(500),
    created_by VARCHAR(120),
    created_at TIMESTAMP WITH TIME ZONE NOT NULL,
    published_at TIMESTAMP WITH TIME ZONE
);
CREATE UNIQUE INDEX IF NOT EXISTS ux_qa_rubric_version_number ON qa_rubric_version(rubric_id, version_number);

CREATE TABLE IF NOT EXISTS qa_reviewer_queue (
    id BIGSERIAL PRIMARY KEY,
    queue_id VARCHAR(80) NOT NULL UNIQUE,
    tenant_id VARCHAR(80) NOT NULL,
    session_id VARCHAR(120) NOT NULL,
    rubric_id VARCHAR(80) NOT NULL,
    status VARCHAR(30) NOT NULL,
    assigned_to VARCHAR(120),
    notes VARCHAR(2000),
    created_at TIMESTAMP WITH TIME ZONE NOT NULL,
    claimed_at TIMESTAMP WITH TIME ZONE,
    completed_at TIMESTAMP WITH TIME ZONE
);
CREATE INDEX IF NOT EXISTS ix_qa_reviewer_queue_tenant_status ON qa_reviewer_queue(tenant_id, status, created_at);

CREATE TABLE IF NOT EXISTS qa_rubric_audit (
    id BIGSERIAL PRIMARY KEY,
    audit_id VARCHAR(80) NOT NULL UNIQUE,
    tenant_id VARCHAR(80) NOT NULL,
    rubric_id VARCHAR(80) NOT NULL,
    version_id VARCHAR(80),
    action VARCHAR(50) NOT NULL,
    actor VARCHAR(120),
    details_json TEXT,
    occurred_at TIMESTAMP WITH TIME ZONE NOT NULL
);

CREATE TABLE IF NOT EXISTS contact (
    id BIGSERIAL PRIMARY KEY,
    contact_id VARCHAR(80) NOT NULL UNIQUE,
    tenant_id VARCHAR(80) NOT NULL,
    external_reference VARCHAR(160),
    full_name VARCHAR(200),
    phone_number VARCHAR(40) NOT NULL,
    email VARCHAR(254),
    consent_status VARCHAR(30) NOT NULL DEFAULT 'UNKNOWN',
    consent_source VARCHAR(80),
    consented_at TIMESTAMP WITH TIME ZONE,
    dnc_status VARCHAR(30) NOT NULL DEFAULT 'CLEAR',
    tags_json TEXT NOT NULL DEFAULT '[]',
    attributes_json TEXT NOT NULL DEFAULT '{}',
    created_at TIMESTAMP WITH TIME ZONE NOT NULL,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL,
    CONSTRAINT ux_contact_tenant_phone UNIQUE(tenant_id, phone_number)
);
CREATE INDEX IF NOT EXISTS ix_contact_tenant_consent ON contact(tenant_id, consent_status, dnc_status);

CREATE TABLE IF NOT EXISTS contact_segment (
    id BIGSERIAL PRIMARY KEY,
    segment_id VARCHAR(80) NOT NULL UNIQUE,
    tenant_id VARCHAR(80) NOT NULL,
    name VARCHAR(160) NOT NULL,
    criteria_json TEXT NOT NULL DEFAULT '{}',
    created_at TIMESTAMP WITH TIME ZONE NOT NULL,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL,
    CONSTRAINT ux_contact_segment_tenant_name UNIQUE(tenant_id, name)
);

CREATE TABLE IF NOT EXISTS contact_segment_member (
    segment_id BIGINT NOT NULL REFERENCES contact_segment(id),
    contact_id BIGINT NOT NULL REFERENCES contact(id),
    PRIMARY KEY(segment_id, contact_id)
);

ALTER TABLE campaign_target ADD COLUMN IF NOT EXISTS contact_id BIGINT;
CREATE INDEX IF NOT EXISTS ix_campaign_target_contact ON campaign_target(contact_id);

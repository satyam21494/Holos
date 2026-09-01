-- Platform-staff action audit trail -- see AdminActionLog's own javadoc for scope. Deliberately
-- separate from outbox_events (system-wide domain events, including tenant-triggered ones):
-- this table exists to answer "which platform admin did this," not "what happened."
CREATE TABLE admin_action_log (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    actor VARCHAR(120) NOT NULL,
    action VARCHAR(80) NOT NULL,
    target_type VARCHAR(40) NOT NULL,
    target_id VARCHAR(120) NOT NULL,
    details VARCHAR(500),
    occurred_at TIMESTAMP(6) WITH TIME ZONE NOT NULL
);

CREATE INDEX ix_admin_action_log_occurred_at ON admin_action_log(occurred_at DESC);

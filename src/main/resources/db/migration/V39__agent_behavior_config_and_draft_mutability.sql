-- Tier 1 remaining agent-editor gaps from docs/retell-teardown-and-holos-flow.md: welcome
-- message/who-speaks-first, interruption/reminder/pause tuning, voicemail/IVR call handling, PII
-- redaction + retention policy, and dynamic variable defaults. All nullable, all optional, all
-- "unset means platform default" -- the same shape V37 already established for voice/language/model.
--
-- default_dynamic_variables_json stored as plain text, matching graph_json/tool_bindings_json's own
-- documented reason (V11): no extra JSON-mapping dependency, identical behaviour under H2 and
-- Postgres.

ALTER TABLE agent_version ADD COLUMN welcome_message VARCHAR(2000);
ALTER TABLE agent_version ADD COLUMN who_speaks_first VARCHAR(20);
ALTER TABLE agent_version ADD COLUMN pause_before_speaking_ms INTEGER;
ALTER TABLE agent_version ADD COLUMN interruption_sensitivity INTEGER;
ALTER TABLE agent_version ADD COLUMN reminder_interval_seconds INTEGER;
ALTER TABLE agent_version ADD COLUMN reminder_count INTEGER;
ALTER TABLE agent_version ADD COLUMN voicemail_detection_enabled BOOLEAN;
ALTER TABLE agent_version ADD COLUMN ivr_hangup_enabled BOOLEAN;
ALTER TABLE agent_version ADD COLUMN data_retention_policy VARCHAR(20);
ALTER TABLE agent_version ADD COLUMN pii_handling VARCHAR(30);
ALTER TABLE agent_version ADD COLUMN default_dynamic_variables_json VARCHAR(4000);

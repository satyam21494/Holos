-- Closes the "number -> agent" gap named in docs/holos-rebuild-plan.md #13: inbound calls had no
-- way to resolve which tenant, let alone which agent, owned the dialed number. Nullable and a plain
-- FK (not unique) -- a number can go unbound (falls back to the default prompt policy), and nothing
-- stops the same agent_definition being bound to more than one number.

ALTER TABLE tenant_phone_number
    ADD COLUMN agent_definition_id BIGINT REFERENCES agent_definition (id);

CREATE INDEX idx_tenant_phone_number_agent_definition ON tenant_phone_number (agent_definition_id);

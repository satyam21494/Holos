-- Stage 2's A/B routing gap: two AgentVersions of the same AgentDefinition could already both be
-- PRODUCTION simultaneously (no exclusivity check in AgentVersion.promoteTo), but there was no
-- configured split -- resolveSystemInstructions just picked whichever findByAgentDefinitionAndStatus
-- happened to return first. This adds the missing configuration.

ALTER TABLE agent_version ADD COLUMN traffic_percentage INTEGER;

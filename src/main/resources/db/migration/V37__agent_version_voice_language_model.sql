-- The gap named in docs/retell-teardown-and-holos-flow.md Tier 1: agent_version had no voice,
-- language, or LLM model at all -- the runtime always used one tenant-market-wide provider pair
-- (MarketSttTtsProviderSelector) and one global model (agent.realtime.openai-model). An agent could
-- not actually be configured the way any buyer of a voice-AI product expects.
--
-- All three nullable: null means "use the platform default for this tenant's market," the same
-- unset-falls-back-to-default shape traffic_percentage already established in V35. Authored content,
-- not routing config -- like prompt_text and graph_json, set once at version creation and never
-- edited in place; changing a voice or model is a new draft, not a patch, which is what you want
-- when every version is independently auditable.

ALTER TABLE agent_version ADD COLUMN voice_id VARCHAR(120);
ALTER TABLE agent_version ADD COLUMN language_code VARCHAR(20);
ALTER TABLE agent_version ADD COLUMN llm_model VARCHAR(80);

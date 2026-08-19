-- Stage 4's own already-named gap: "'by agent' sampling needs CallSession/call_sessions to record
-- which AgentVersion ran a call, which nothing does today." Also what an A/B split needs to be
-- analyzable at all -- an outcome with no record of which version produced it cannot be compared
-- against the other version's outcomes.

ALTER TABLE call_sessions ADD COLUMN agent_version_id VARCHAR(80);

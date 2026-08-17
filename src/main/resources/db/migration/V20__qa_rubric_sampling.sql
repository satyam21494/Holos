-- Stage 4 of the rebuild plan: configurable AI QA sampling. See docs/holos-rebuild-plan.md, Stage 4
-- ("AI QA: configurable sampling (by agent, date range, duration) ...").
--
-- All four columns are nullable and configured separately from rubric registration, the same
-- "attached as its own step" pattern already used for post_call_analysis_schema.webhook_url — a
-- rubric with no sampling policy configured evaluates every call, unchanged from before this
-- migration existed.
--
-- "By agent" sampling is deliberately not representable here: no call today records which
-- AgentVersion ran it (see CallSession's own doc comment), so there is no column to filter on —
-- named as a real, current gap, not silently dropped.

ALTER TABLE qa_rubric ADD COLUMN sample_rate_percent INT;
ALTER TABLE qa_rubric ADD COLUMN min_duration_seconds INT;
ALTER TABLE qa_rubric ADD COLUMN sampling_effective_from TIMESTAMP;
ALTER TABLE qa_rubric ADD COLUMN sampling_effective_until TIMESTAMP;

-- Three independent gaps from docs/retell-teardown-and-holos-flow.md, landing together because
-- they touch adjacent tables: signup segmentation (Tier 0 #5), and the one piece of state the
-- onboarding checklist (#3) needs beyond what already exists -- whether an agent has ever been run
-- through the in-editor test call (PR #58's FlowTestSessionService), so the checklist can say
-- "tested" truthfully instead of guessing from the presence of a version.
--
-- Both new tenant columns are nullable: a tenant onboarded before this migration, or one that
-- skips the (optional) segmentation questions, is not retroactively invalid.

ALTER TABLE tenants ADD COLUMN persona VARCHAR(20);
ALTER TABLE tenants ADD COLUMN expected_monthly_call_minutes VARCHAR(40);

ALTER TABLE agent_definition ADD COLUMN has_been_tested BOOLEAN NOT NULL DEFAULT FALSE;

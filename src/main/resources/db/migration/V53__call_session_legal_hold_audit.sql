-- legal_hold already existed (V5), but nothing in the codebase could ever set it to true --
-- the deletion-refusal check that reads it was real, but genuinely dead code in practice. This
-- adds the audit trail a real "place this session on legal hold" workflow needs: who placed it,
-- when, why, and (holds aren't permanent -- an investigation ends, a dispute resolves) who
-- released it and when.
ALTER TABLE call_sessions ADD COLUMN legal_hold_reason VARCHAR(500);
ALTER TABLE call_sessions ADD COLUMN legal_hold_set_at TIMESTAMP(6) WITH TIME ZONE;
ALTER TABLE call_sessions ADD COLUMN legal_hold_set_by VARCHAR(120);
ALTER TABLE call_sessions ADD COLUMN legal_hold_released_at TIMESTAMP(6) WITH TIME ZONE;
ALTER TABLE call_sessions ADD COLUMN legal_hold_released_by VARCHAR(120);

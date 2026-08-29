-- C4 (docs/production-launch-roadmap.md): a real rotation audit trail. Every one of these tables
-- uses a delete-then-insert "replace" pattern on reconnect, so before this migration a rotation
-- was indistinguishable from a first connect -- created_at itself reset on every rotation, and
-- nothing recorded who last touched a live third-party secret or when.
ALTER TABLE tenant_telephony_credential ADD COLUMN rotated_at TIMESTAMP(6) WITH TIME ZONE;
ALTER TABLE tenant_telephony_credential ADD COLUMN rotated_by VARCHAR(120);

ALTER TABLE crm_connection ADD COLUMN rotated_at TIMESTAMP(6) WITH TIME ZONE;
ALTER TABLE crm_connection ADD COLUMN rotated_by VARCHAR(120);

ALTER TABLE calendar_connection ADD COLUMN rotated_at TIMESTAMP(6) WITH TIME ZONE;
ALTER TABLE calendar_connection ADD COLUMN rotated_by VARCHAR(120);

ALTER TABLE data_source_connection ADD COLUMN rotated_at TIMESTAMP(6) WITH TIME ZONE;
ALTER TABLE data_source_connection ADD COLUMN rotated_by VARCHAR(120);

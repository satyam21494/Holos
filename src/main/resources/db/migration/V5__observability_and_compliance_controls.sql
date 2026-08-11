ALTER TABLE outbox_events
    ADD COLUMN immutable_hash VARCHAR(64) NOT NULL DEFAULT 'legacy_hash_backfill_required';

CREATE INDEX idx_outbox_events_immutable_hash
    ON outbox_events(immutable_hash);

ALTER TABLE call_sessions
    ADD COLUMN consent_prompted BOOLEAN NOT NULL DEFAULT TRUE;

ALTER TABLE call_sessions
    ADD COLUMN consent_prompted_at TIMESTAMP(6) WITH TIME ZONE;

ALTER TABLE call_sessions
    ADD COLUMN recording_consent_captured BOOLEAN NOT NULL DEFAULT TRUE;

ALTER TABLE call_sessions
    ADD COLUMN recording_consent_captured_at TIMESTAMP(6) WITH TIME ZONE;

ALTER TABLE call_sessions
    ADD COLUMN retention_until TIMESTAMP(6) WITH TIME ZONE;

ALTER TABLE call_sessions
    ADD COLUMN legal_hold BOOLEAN NOT NULL DEFAULT FALSE;

ALTER TABLE call_sessions
    ADD COLUMN export_requested_at TIMESTAMP(6) WITH TIME ZONE;

ALTER TABLE call_sessions
    ADD COLUMN deletion_requested_at TIMESTAMP(6) WITH TIME ZONE;

CREATE INDEX idx_call_sessions_retention
    ON call_sessions(retention_until, legal_hold);

ALTER TABLE call_transcript_entries
    ALTER COLUMN redacted_text TYPE VARCHAR(4000);

ALTER TABLE call_transcript_entries
    ADD COLUMN encrypted_storage BOOLEAN NOT NULL DEFAULT FALSE;

ALTER TABLE call_transcript_entries
    ADD COLUMN encryption_key_id VARCHAR(120);

ALTER TABLE call_transcript_entries
    ADD COLUMN retention_until TIMESTAMP(6) WITH TIME ZONE;

ALTER TABLE call_transcript_entries
    ADD COLUMN deletion_requested_at TIMESTAMP(6) WITH TIME ZONE;

ALTER TABLE call_transcript_entries
    ADD COLUMN export_requested_at TIMESTAMP(6) WITH TIME ZONE;

CREATE INDEX idx_call_transcript_entries_retention
    ON call_transcript_entries(retention_until);

ALTER TABLE call_recording_metadata
    ADD COLUMN consent_captured_at TIMESTAMP(6) WITH TIME ZONE;

ALTER TABLE call_recording_metadata
    ADD COLUMN encrypted_storage BOOLEAN NOT NULL DEFAULT TRUE;

ALTER TABLE call_recording_metadata
    ADD COLUMN encryption_key_id VARCHAR(120);

ALTER TABLE call_recording_metadata
    ADD COLUMN retention_until TIMESTAMP(6) WITH TIME ZONE;

ALTER TABLE call_recording_metadata
    ADD COLUMN deletion_requested_at TIMESTAMP(6) WITH TIME ZONE;

ALTER TABLE call_recording_metadata
    ADD COLUMN export_requested_at TIMESTAMP(6) WITH TIME ZONE;

CREATE INDEX idx_call_recording_metadata_retention
    ON call_recording_metadata(retention_until);

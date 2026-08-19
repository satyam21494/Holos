-- Stage 3's remaining "scheduled re-sync" gap: knowledge_base.sync_schedule (added in V12) has
-- always been an inert column -- nothing ever read or wrote it, and there was no way to know which
-- URL to re-fetch for a scheduled re-sync even if something did. This adds that missing source,
-- mirroring knowledge_base_chunk's own source_ref column (per-chunk, this one per-knowledge-base).

ALTER TABLE knowledge_base ADD COLUMN source_ref VARCHAR(500);

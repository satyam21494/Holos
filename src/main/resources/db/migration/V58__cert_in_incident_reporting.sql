-- D7 (docs/production-launch-roadmap.md): CERT-In's April 2022 Directions (section 70B, IT Act
-- 2000) mandate reporting certain cyber security incidents (Annexure I's 20 categories) to
-- CERT-In within 6 hours of noticing them. Extends system_incident (V57) rather than a separate
-- table -- a CERT-In-reportable incident is still, first and foremost, a real incident on the
-- tenant status page; this only adds the reporting-deadline tracking on top.
ALTER TABLE system_incident ADD COLUMN cert_in_reportable BOOLEAN NOT NULL DEFAULT FALSE;
ALTER TABLE system_incident ADD COLUMN cert_in_category VARCHAR(60);
-- createdAt + 6 hours, computed once at creation time -- see SystemIncident#markCertInReportable.
ALTER TABLE system_incident ADD COLUMN cert_in_deadline TIMESTAMP(6) WITH TIME ZONE;
-- Set only once a human actually files the report with CERT-In (email/phone/fax -- CERT-In has no
-- submission API) and records that here. Null means "not yet reported," the state
-- OperationalMetrics' overdue gauge checks against.
ALTER TABLE system_incident ADD COLUMN cert_in_reported_at TIMESTAMP(6) WITH TIME ZONE;
ALTER TABLE system_incident ADD COLUMN cert_in_reported_by VARCHAR(160);
-- CERT-In's own acknowledgement/ticket reference, if and when they give one -- optional, since
-- nothing in the Directions guarantees one is issued.
ALTER TABLE system_incident ADD COLUMN cert_in_reference VARCHAR(300);

CREATE INDEX ix_system_incident_cert_in_deadline ON system_incident(cert_in_reportable, cert_in_reported_at, cert_in_deadline);

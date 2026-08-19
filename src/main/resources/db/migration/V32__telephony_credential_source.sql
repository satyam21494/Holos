-- Distinguishes a tenant's own typed-in credentials from a real Twilio Subaccount the platform
-- provisioned on the tenant's behalf (created under the platform's own master account) -- see
-- TelephonyCredentialSource's own javadoc. This is what decides whether Holos meters usage back to
-- the tenant: a platform-managed subaccount is Holos's own vendor bill, a tenant-provided
-- credential is the tenant's own bill with Twilio/Exotel directly.
--
-- Existing rows predate this distinction and were all tenant-typed-in credentials (the only kind
-- that existed before this migration), so the default backfills them correctly, not just
-- conveniently.
ALTER TABLE tenant_telephony_credential
    ADD COLUMN credential_source VARCHAR(30) NOT NULL DEFAULT 'TENANT_PROVIDED';

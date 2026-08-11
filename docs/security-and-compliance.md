# Security And Compliance Notes

This project should be treated as a regulated financial-services workload.

## Controls To Add Before Production

- Webhook signature verification for every provider webhook.
- Production profile should keep provider webhook validation enabled.
- mTLS or Private Link-style network controls for bank APIs.
- Tokenized customer identity instead of raw phone numbers in logs.
- Consent prompts and jurisdiction-specific call recording rules.
- PCI DSS handling rules for accidental card disclosure.
- PII redaction before observability, analytics, or model traces.
- Step-up authentication before account-specific details or state-changing actions.
- Human review and takeover for fraud, disputes, vulnerable-customer scenarios, complaints, and low-confidence outcomes.
- Immutable audit events for agent decisions, tool calls, transfer decisions, and policy blocks.
- Secrets must live in a secrets manager or external secret controller, never in committed manifests.
- On OCI, use OCI Vault for encrypted runtime secrets and inject them through the approved deployment secret integration.
- Use OCI workload identity or resource principals for least-privilege secret reads; do not use broad node permissions for application secret access.
- Rotate runtime secrets at least every 30 days, and immediately after operator/admin/provider access changes.
- Database, Redis, Kafka, and core banking APIs should be reachable only through private networking.
- Public webhook ingress should sit behind TLS, WAF, DDoS protection, and rate limits.
- Authenticate and authorize admin, authentication, and direct workflow APIs; do not expose them as anonymous public endpoints.
- Apply distributed OTP challenge and verification rate limits by customer, caller, device, and source network.
- Use anti-enumeration responses so IAM/KYC lookup cannot reveal whether a phone number belongs to a customer.
- Add alerting for failed verification spikes, webhook signature failures, escalation spikes, and audit outbox backlog.

## Model Safety Pattern

Keep model behavior helpful but bounded:

1. The model can converse naturally and classify intent.
2. Deterministic policy code decides whether the request is allowed.
3. Bank API clients expose narrow, purpose-built tools.
4. Tool results are filtered before being spoken aloud.
5. High-risk actions are transferred to trained staff.

## Production Runtime Notes

- Use `SPRING_PROFILES_ACTIVE=prod`.
- Keep `VOICE_BROWSER_DEMO_ENABLED=false` in production.
- Keep `APP_SECURITY_ENABLED=true` in every deployed environment.
- Replace default basic-auth users with bank IAM/OIDC before production launch.
- Use `OAUTH2_ISSUER_URI` or `OAUTH2_JWK_SET_URI` for JWT validation.
- Use `SERVICE_API_KEY` only for temporary service-to-service calls; prefer mTLS or OAuth2 client credentials for production.
- Restrict `/api-docs`, `/swagger-ui.html`, `/actuator/prometheus`, and dashboard endpoints to approved roles.
- Use managed PostgreSQL with backups, PITR, and encryption.
- Use managed Redis with TLS/auth if conversation cache moves out of memory.
- Keep Kafka as the async handoff from the transactional outbox, not as an inline banking transaction dependency.
- Store completed call/session history durably before relying on dashboard numbers for reporting.
- On OCI, run Kafka-compatible events through private OCI Streaming endpoints and use private OCI Cache and OCI PostgreSQL endpoints.
- Persist only redacted transcript text in `call_transcript_entries`; raw audio/recording storage should use encrypted S3 with access logging.
- Keep Terraform state encrypted and locked because it can contain secret material during initial provisioning.

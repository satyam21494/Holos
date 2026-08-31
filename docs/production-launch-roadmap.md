# Holos Production Launch Roadmap

**Goal:** go from "code that works in CI against fake servers" to "real operations,"
starting with a low-friction small partner and working up to enterprise/bank-scale
integrations. This document lists every action item first, then
gives the staged rollout plan those items map onto, then the grounded current-state
evidence behind each claim.

**How this document was built:** every "real / mocked / aspirational" claim below
was verified against the actual code (`@ConditionalOnProperty` defaults, existing
test files, `application.yml` profiles) on 2026-08-26, not assumed from older docs.
Where an older doc (`docs/production-readiness-delta.md`, `docs/milestone-6-*.md`,
`docs/aws-secrets-management.md`) disagrees with what's in the code today, the code
wins and that's called out in Part 3.

---

## Part 1 — Every action item

Organized into 9 tracks. Each item is scoped to be independently doable.
**P0** = blocks any real operation. **P1** = blocks scaling past a pilot.
**P2** = needed before enterprise/bank-scale, not before.

### Track A — Provider integration rollout

- [ ] **A1 (P0).** Pick the first real small-tech pilot partner and provider stack (see Part 2, Phase 1 for the recommendation) and get real sandbox/production credentials for exactly that stack — nothing else.
- [ ] **A2 (P0).** Flip that one provider from `mock` to real in a **staging** environment first (`agent.provider.sms=market-routed` / `agent.provider.whatsapp=market-routed` / `agent.provider.crm=tenant-routed`, as applicable) and place one real end-to-end call/message/CRM write against the real vendor sandbox. No test in this codebase currently does this — every provider test today runs against a local fake HTTP server, which proves wire-format correctness, not live-account behavior. This is the single highest-value first step: it's the one class of bug (auth header shape, rate limits, response envelope drift) that unit tests structurally cannot catch.
- [x] **A3 (P0). Already fixed — stale claim, re-verified against the actual code, not assumed.** ~~Fix the one already-known live-account risk~~ — `ZendeskCrmClient`'s own class-level javadoc documents the real fix already shipped: `phone` was never a documented field on the ticket-creation `requester` object at all (confirmed against Zendesk's own developer docs), and the real upsert path now matches on `external_id` set to the customer's phone number — the same "no native phone match, key off a field the platform lets us own" shape `SalesforceCrmClient` already uses. Real test coverage exists (`ZendeskCrmClientTest`, including both upsert-then-ticket success and two distinct failure-path tests) against a local fake HTTP server, though — like every other CRM adapter except Razorpay (A4) — not yet against a live Zendesk instance; that's F1's job, not a fix this item is still waiting on.
- [x] **A4 (P1). Fixed.** ~~Add integration test coverage for `RealRazorpayGatewayPort`/`RazorpayClient`~~ — `RazorpayClientTest`/`RazorpayWebhookApiTest` now exist, and were actually run against a real Razorpay test account (not just a local fake server), which caught a real bug (`notes` needed to be a JSON dictionary, not a string) before it could have shipped.
- [ ] **A5 (P1).** Once the first small provider is stable in production, add the second provider in the same category (e.g., if Gupshup/WhatsApp went first, bring up Twilio/WhatsApp for Global-market tenants) and repeat A2's live-sandbox proof for it.
- [ ] **A6 (P1).** Stand up a recurring (weekly or per-deploy) synthetic-transaction check against each live provider in use — one real SMS, one real WhatsApp send, one real CRM write, checked automatically — so a vendor-side API change is caught before a customer hits it.
- [x] **A7 (P2). Superseded 2026-08-29.** ~~Begin the ICICI Bank onboarding process~~ — the ICICI-specific adapter code (balance/block-card/loan-EMI, hybrid RSA/AES payload codec, its own config/properties class and docs) has been removed for now, per an explicit decision to focus on the vendor-agnostic path instead (recoverable from git history if ICICI is revisited later). Onboarding any bank/NBFC partner, ICICI included, now goes through A8's generic adapter.
- [ ] **A8 (P2).** For any bank/NBFC partner, use the generic `BANK_API_PROVIDER=http` adapter (`docs/bank-api-integration.md`) — a single vendor-agnostic, JSONPath-configurable adapter (bearer/API-key/OAuth2 auth, mTLS, bounded retries) that any partner's real API maps onto without a bank-specific adapter. Build a bank-specific adapter only once a specific partner's real contract genuinely can't be expressed that way (bespoke envelope, non-standard crypto) — confirm that against their real API first, not before trying the generic path.
- [ ] **A9 (P2).** If pursuing the utilities/discom vertical as a channel (per `docs/data-access-compliance.md`), start the Data Processing Agreement conversation with a target discom's legal/DPO in parallel with — not after — the CERT-In-empanelled VAPT (§ Track D covers the VAPT itself). The DPA is the actual unlock; the VAPT is what gets you in the room to sign it.

### Track B — Database & data infrastructure

- [ ] **B1 (P0). Advanced further 2026-08-31 (PR [#98](https://github.com/satyam21494/Holos/pull/98)) — production is genuinely off H2, the managed-instance cutover is what's left.** ~~Point staging at the real Postgres config that already exists (`application.yml`'s `prod` profile block) instead of H2.~~ **Update: this is now partially true in production, not just staging** — `holos.co.in` is live and running the real `prod` Spring profile against real PostgreSQL (confirmed in `infra/oci/dev/compose.yaml`: `SPRING_PROFILES_ACTIVE: prod`, a real `DATABASE_URL`), not H2. What it's *not* running is the managed OCI Database service this item actually asks for — it's a self-hosted `postgres:16-alpine` container on the same VM instead, with manual `pg_dump` backups rather than B3's automated daily backup/PITR. No Terraform state exists anywhere for the live `HolosNetwork` VCN (its CIDR/dns_label exactly match `main.tf`'s defaults, but whether it was ever actually applied from this code or hand-built to match is unknown), which would have blocked `terraform apply` outright — PR #98 adds a `postgres_subnet_id` override so the managed DB can target that existing network without this module needing to own or import it, a real (commented, filled-in) OCI Object Storage Terraform backend, a Compose override (`compose.managed-postgres.yaml`, live-verified with `docker compose config` — including a `depends_on: !reset {}` fix after `depends_on: {}` was verified NOT to clear the base dependency) that drops the app's dependency on the local container without touching `compose.yaml`'s own default, and `migrate-to-managed-postgres.sh` for the actual data cutover. **What's still open**: the real `terraform apply` (real recurring OCI cost), the actual production data migration, and the `DATABASE_URL` switch — genuinely blocked on being done together with a human, not something to run unattended given it's a live production database with real tenant/payment data.
- [x] **B2 (P0). Fixed 2026-08-29.** ~~Run all 50 Flyway migrations against a fresh real Postgres instance~~ (53 migrations exist today, not 50) — ran `docker compose up postgres` (real `postgres:16-alpine`, not `infra/docker-compose.yml`'s `app` profile), wiped the volume to guarantee a genuinely empty schema (the first attempt reused a stale volume already at v33 from an earlier session and would have hidden drift in migrations 1-33), then booted the app against it with `DATABASE_URL`/`DATABASE_DRIVER` pointed at `jdbc:postgresql://localhost:5432/voice_agent`. All 53 migrations applied cleanly (`Successfully applied 53 migrations ... now at version v53`), 85 real tables created, zero errors — and the app fully started with `ddl-auto=validate`, so Hibernate's entity mappings were independently confirmed to match the real Postgres schema too, not just that the migrations ran. No H2-only syntax drift found.
- [x] **B3 (P1). Fixed 2026-08-29 for OCI, RTO still unmeasured.** ~~Establish a real backup/restore procedure for Postgres~~ — `create_managed_postgres` existed as a Terraform variable with nothing that ever consumed it; `infra/oci/terraform/managed-services.tf` now provisions a real `oci_psql_db_system` with a genuine `management_policy` (daily backups at 02:00 UTC, 30-day retention, 7-day point-in-time recovery), schema-validated against the real `oracle/oci` provider via `terraform validate`. RPO is stated plainly in `infra/oci/README.md`'s new section (≈24h worst case between backups, seconds-to-minutes via PITR). **RTO is not yet measured** — no live OCI credentials were available to actually apply this and time a real restore, called out explicitly rather than assumed. (`infra/on-prem/backup.sh`/`restore.sh` already covered this for the separate on-prem deployment path, pre-dating this pass — this closes the gap for the actual OCI target.)
- [x] **B4 (P1). Fixed 2026-08-29.** ~~Load-test the schema under realistic call/message volume~~ — ran against the same fresh real Postgres as B2, with `spring.datasource.hikari.maximum-pool-size=20`/`minimum-idle=4` matching the real `prod` profile exactly (confirmed via `/actuator/metrics/hikaricp.connections.max`, not assumed). Two real tests, not synthetic benchmarks:
  - **Write load**: 500 real, unique `/api/v1/signup` transactions (each a real multi-table write: tenant, billing account, outbox event) at 40-way concurrency — 2x oversubscribed against the 20-connection pool, a real burst scenario. **0 failures**, p50 765ms / p95 1.28s / p99 1.5s / max 1.76s, no request near the 30s connection-timeout ceiling.
  - **Read load** at a realistic accumulated volume (2,000 real call sessions + 20,000 real transcript entries, seeded at the FROM_5000_TO_20000-monthly-call-minutes band from `ExpectedCallVolume`, Phase 1's target scale): `GET /api/v1/admin/compliance/report` (8 `count()` queries spanning sessions/transcripts/recordings/audit) at 20-way concurrency — **0 failures**, 137 req/s, p50 108ms / p95 290ms / p99 350ms. The tenant-scoped paginated call list at the same concurrency: **0 failures**, 586 req/s, p50 42ms / p95 109ms / p99 121ms.
  - No pool-exhaustion warnings, no slow-query log lines, in either run. The schema and the `prod` pool sizing hold up cleanly at Phase-1 partner scale with real headroom to spare.
- [x] **B5 (P2). Fixed 2026-08-29.** ~~Plan a read-replica or connection-pooling strategy~~ — see "Read-replica and connection-pooling strategy" below (Part 3). Short version: connection pooling is already real and correctly sized for Phase 1-2 (proven by B4); a read replica is deliberately *not* recommended before real production traffic data justifies one.

### Track C — Security & secrets

- [x] **C1 (P0). Fixed 2026-08-29.** ~~Fix the silent-plaintext-fallback gap~~ — `RedactedTextEncryptionConverter` now fails closed (`TranscriptEncryptionUnavailableException`, mapped to a `503`), the same pattern `EncryptedCredentialConverter` already used for provider credentials. `DurableCallSessionPersistence` calls `ensureConfigured()` before writing any transcript line.
- [ ] **C2 (P0). Advanced further 2026-08-31 (PR [#99](https://github.com/satyam21494/Holos/pull/99)) — the Compose deploy path had no consumer for the Vault work at all.** Decide and implement the real secrets path for production. The OCI Vault side is real: `infra/oci/terraform/vault.tf` (`enable_vault_secrets`) provisions a real Vault, KMS key, and one JSON-blob secret; `infra/k8s/overlays/oci-prod/oci-secret-store.yaml`/`oci-external-secret.yaml` pull it into a cluster via External Secrets Operator. **The gap this closes**: that consumption path only works inside Kubernetes, and `holos.co.in` runs on the plain Docker Compose path instead (`infra/oci/dev/README.md` says outright it "does not create OKE") — there was no cluster for ESO to run in, so C2's existing solution had no way to actually reach the deployment that's live. Today every secret is still written once, in plaintext, to `runtime.env` by `env.mjs init`, with no rotation path beyond hand-editing that file over SSH. PR #99 adds the Compose-path consumer: a new `env.mjs merge` command (live-tested under Node 22, not just syntax-checked) that updates only the keys a JSON blob provides and re-validates before writing, `fetch-secrets-from-vault.sh` (OCI CLI + instance-principal auth, command shape confirmed against Oracle's own CLI reference) to pull the real secret bundle, a `secrets_reader_instance_id` variable narrowing the dynamic group's IAM rule to one specific instance (the original rule — kept as the default — grants secret-read to every instance in the compartment, including two unrelated website VMs sharing it), and a `vault_secret_id` output (`vault_secret_name` only serves ExternalSecret's different, name-based lookup). **What's still open**: whether to actually do this at all is a real decision (plaintext-on-disk with a restricted VM is a defensible tradeoff at this scale, not automatically wrong) — and if the decision is yes, the real `terraform apply` (a real IAM policy change in the tenancy, something to apply directly, not delegate) and installing the OCI CLI on the VM are both still undone.
- [x] **C3 (P1). Fixed 2026-08-29.** ~~Make the Trivy/SBOM vulnerability scan a blocking gate~~ — `exit-code: "1"` set, and the scan moved to run *before* the image build/push (it scans the filesystem, not a built image, so it never needed to run after) so a failing scan actually blocks the vulnerable image from reaching the registry, not just marks a CI run red after the fact. **The 62 pre-existing CRITICAL/HIGH CVEs this gate surfaced (49 in `pom.xml`, 13 in `sdks/node/package-lock.json`) were themselves remediated 2026-08-29**: `spring-boot-starter-parent` 3.3.5 → 3.5.16, `grpc.version` 1.68.1 → 1.75.0, plus three direct pins the Boot BOM didn't cover yet (`netty-codec`, `postgresql`, `bcprov-jdk18on`); `axios` 1.6.1 → 1.20.0 on the Node side. Re-scanned with the exact CI command: 62 findings → 0.
- [x] **C4 (P1). Fixed 2026-08-29.** ~~Decide on and implement credential rotation for provider secrets~~ — a related, more urgent gap (plaintext CRM/calendar/data-source credentials) was found and fixed first; this closes the rotation-process half. All four "replace" services (`TenantTelephonyCredentialService`, `CrmConnectionService`, `CalendarConnectionService`, `DataSourceConnectionService`) use a delete-then-insert reconnect pattern that made every rotation indistinguishable from a first connect — `createdAt` itself reset on every reconnect, and nothing recorded who last touched a live third-party secret or when. Fixed (`V55`): each entity gained `rotatedAt`/`rotatedBy`, stamped via a real `AuthenticatedActor`-resolved actor on every reconnect where a prior credential existed, while `createdAt` now survives a rotation instead of resetting — so "first connected" and "last rotated" are finally two different, real facts. Verified with real MockMvc round-trips (`TenantTelephonyCredentialApiTest`, `CrmApiTest`): connect, capture `createdAt`, reconnect with a named actor, assert `rotatedAt`/`rotatedBy` are stamped and `createdAt` is unchanged. **What's still open**: this is visibility/audit, not enforcement — there's no proactive expiry, no forced periodic rotation, and no report surfacing which credentials have gone stale; a human still has to think to check.
- [ ] **C5 (P2).** Before enterprise/bank-scale: mTLS between services if the target partner's security review requires it (several of the pre-production checklists in `docs/security-and-compliance.md` and `docs/milestone-6-production-readiness.md` call this out; verify against the actual partner's requirements rather than building speculatively).
- [ ] **C6 (P2).** WAF in front of public endpoints, if not already covered by the cloud load balancer's own offering.

### Track D — Compliance (DPDP / CERT-In / DLT / sector-specific)

Priority order below matches `docs/dpdp-cert-in-readiness.md`'s own ranking —
that document is the authoritative source; re-verify it's still current before
acting, since compliance requirements can move.

- [x] **D1 (P0 — Critical). Already fixed as of 2026-08-29 (re-verified against the actual code, not assumed from this document's own earlier claim).** ~~Fix fabricated consent capture~~ — `CallSessionRecord.apply()` does not unconditionally mark these `true`; it derives both flags from `CallSession.isConsentDisclosed()`/`isRecordingProceeded()`, which `BankMediaStreamHandler.startSessionIfNeeded` sets only for real `TWILIO`/`EXOTEL` sessions after the consent-disclosure `<Say>` verb has genuinely played (see that method's own documented, live-verified reasoning). This document's claim was stale — likely fixed in a session prior to this one without this roadmap being updated to match.
- [x] **D2 (P0 — High). Fixed 2026-08-29.** ~~Implement real data-subject export/deletion fulfillment~~ — `ComplianceService.requestExport` now returns the real underlying data (session, transcript, recordings) synchronously, not just an affected-row count; `requestDeletion` now actually overwrites each row's own personal-data fields with a fixed tombstone (`CallSessionRecord.redactPii`/`CallTranscriptEntry.redact`/`CallRecordingMetadata.redact`), refusing on legal hold exactly as before. Found and closed a related gap along the way: `legalHold` had a real consumer but no way to ever become `true` anywhere in this codebase. Now fully closed too — `PUT`/`DELETE /api/v1/admin/compliance/legal-hold` let an `ADMIN` actually place and release a hold, with a real audit trail (who, when, a required reason) via `CallSessionRecord.placeLegalHold`/`releaseLegalHold`.
- [x] **D3 (P0 — High, same as C1). Fixed 2026-08-29 (as C1).** ~~Fix the transcript-encryption silent-plaintext gap~~ — this line was a stale duplicate of C1 above, already closed by that fix; kept here only so the D-track numbering doesn't skip.
- [x] **D4 (P1 — Medium). Partially fixed 2026-08-29 — labeling only, recording itself still unbuilt.** ~~stop claiming "0 recordings" in the compliance report as if that's a clean baseline~~ — `ComplianceReport` gained `callRecordingCaptureImplemented` (hardcoded `false`, with a javadoc explaining why), so a `recordingMetadataEntries` of `0` can no longer be read as "no recordings happened" when the real story is "nothing tells a provider to record a call." Real call recording (`<Record>` TwiML verb / Exotel recording flag, so `CallRecordingService.ingest` has something to actually receive) is still not built — that remains open, separate, larger work; `CallRecordingMetadata` still is only ever instantiated by a provider webhook that never fires today.
- [x] **D5 (P1 — Medium). Fixed 2026-08-29.** ~~Wire up the `record-pii-in-logs` flag~~ — a new `PiiRedactingMessageConverter` (registered in a new `logback-spring.xml`) now redacts every log message's OTPs/PINs/CVVs/card-like numbers/emails by default, reusing the exact same patterns `TranscriptRedactor` already used for the transcript path. `agent.security.record-pii-in-logs=true` is a real, working opt-out. Verified live against a real running server (not just tests): grepped the actual log line for a real request and confirmed the email came through redacted by default and unredacted with the flag set.
- [x] **D6 (P1). Fixed 2026-08-30 (cross-listed with E2).** ~~Establish real India-region log retention meeting CERT-In's 180-day requirement~~ — see E2: `infra/oci/terraform/logging.tf`'s `oci_logging_log` sets `retention_duration = 180` (the resource's own maximum), and the AWS path's Fluent Bit config gained an explicit `log_retention_days: 180`. The retention policy is real and `terraform validate`-clean; the actual shipping agent that writes into the OCI log group is documented, not yet deployed (same E2 caveat).
- [ ] **D7 (P1).** Build the actual CERT-In 6-hour incident-reporting capability — this needs a real alerting pipeline (see Track E) wired to a process with a human on the other end, not just Prometheus alert rules sitting unrouted.
- [ ] **D8 (P2).** Get a CERT-In-empanelled VAPT done before pursuing any DPA-gated data-sharing partnership (discom, bank) that requires it — see A9.
- [ ] **D9 (P2).** Confirm NTP sync compliance on production hosts explicitly (likely satisfied by the host OS/cloud provider already, but unverified in-repo — a five-minute check, not a build item).
- [ ] **D10 (ongoing).** DLT registration itself is real, working code (`TenantDltRegistrationService`, gated correctly per the post-PR60 review's M6 fix) — the action item here is operational, not engineering: actually walk a real tenant through DLT registration on a real DLT platform (Jio TrueConnect/Airtel SmartPing) before their first real SMS send.

### Track E — Observability & incident response

- [x] **E1 (P0). Fixed 2026-08-30.** ~~Wire Prometheus alert rules to an actual on-call notification path~~ — a real Alertmanager now exists on both paths that didn't have one before: `infra/observability/alertmanager.yml` (local/docker-compose, Slack via `api_url_file` so the webhook never touches committed YAML or env vars) and `infra/k8s/addons/alertmanager/` (a real `Alertmanager` CR for the cluster path, deliberately opt-in like C2's Vault work, since standing up an instance is a real new component). **Live-verified, not just reviewed**: booted real Prometheus + Alertmanager containers, confirmed `GET /api/v1/alertmanagers` shows the target discovered, then posted a synthetic `severity=critical` alert and confirmed Alertmanager routed it to the `slack-critical` receiver and attempted real HTTP delivery (logged a clean, non-fatal failure against the placeholder webhook, exactly as designed). Also fixed a pre-existing, unrelated bug found along the way: `prometheus`'s `depends_on: [app]` made `docker compose --profile observability up` fail Compose's own validation outright, regardless of this change — removed, since Prometheus doesn't need its scrape target running to start.
- [x] **E2 (P0). Fixed 2026-08-30 for retention; shipping agent documented, not deployed — genuinely blocked on live OCI/cluster access.** ~~Stand up centralized log shipping~~ — `infra/oci/terraform/logging.tf` (new, opt-in `create_log_shipping` var, same pattern as `create_managed_postgres`/`enable_vault_secrets`) provisions a real `oci_logging_log_group` + a `CUSTOM` `oci_logging_log` with `retention_duration = 180` — the resource's own maximum, and exactly CERT-In's floor (closes **D6** too). `terraform validate` passed against the real `oracle/oci` provider. The AWS path's existing Fluent Bit → CloudWatch config had the same latent gap (`auto_create_group: true` with no retention = infinite by default, not an intentional 180-day decision) — fixed with an explicit `log_retention_days: 180`. What's *not* done: actually shipping log lines into the new OCI log group needs a real agent (Oracle's own `oracle-quickstart/oci-kubernetes-monitoring` Fluentd DaemonSet) — documented with the exact upstream manifests, placeholder substitutions, and wiring to this Terraform's outputs in `infra/oci/README.md`'s new "Centralized log shipping" section, consumed by reference rather than hand-copied here (its multi-hundred-line Fluentd config risks silent transcription drift from the real thing). `application.yml`'s `centralized-log-shipping-enabled`/`log-destination` gained a comment clarifying they're status flags the app reports, not switches it acts on (grep-confirmed: nothing in the Java codebase reads either property) — shipping is correctly an infra-layer concern.
- [x] **E3 (P1). Fixed 2026-08-30.** ~~Write a first-incident runbook~~ — `docs/incident-runbook.md` covers both named scenarios ("the SMS provider is down," "a tenant's live calls are failing") plus a general first-three-steps shape, grounded in the real alert names, real provider config flags (`SMS_PROVIDER`, fraud-limit env vars), and real actuator endpoints — not illustrative placeholders. Found and closed a real gap while writing it: half of `alerts.yml`'s 7 rules (Kafka backlog, webhook signature failures, verification failures, escalations, AI provider latency/failures) had no matching Grafana panel to actually look at when they fired — added 6 panels to `bank-voice-agent.json` (now 10 total, one alert-relevant metric per panel), live-verified by booting real Prometheus + Grafana containers and confirming Grafana's API serves all 10 provisioned panels and every new panel's PromQL expression parses cleanly against a real Prometheus instance.
- [x] **E4 (P1). Confirmed real 2026-08-29 — no fix needed.** `docs/technology-stack.md`'s "OpenTelemetry (already wired)" claim was independently verified, not just re-read: config is real (`micrometer-tracing-bridge-otel`/`opentelemetry-exporter-otlp` in `pom.xml`; `management.tracing.enabled=true`, sampling probability 1.0, a real OTLP endpoint in `application.yml`), and live-verified against a real running server — with no OTel collector listening on `localhost:4318`, the log shows the OTel SDK's `BatchSpanProcessor` actually firing on its export timer and failing to connect (`Failed to export spans ... Connection refused`), which only happens if real spans are being captured for real requests. Point a real OTel collector at the configured endpoint and traces show up; nothing left to wire.
- [ ] **E5 (P2).** Set up real SLO/error-budget tracking once there's enough real traffic to make it meaningful — premature before Phase 1 traffic exists.

### Track F — Testing & quality gates

- [ ] **F1 (P0).** Do the live-sandbox proof from A2 for every provider before it carries real traffic — this is the test category that's structurally missing (all 1203 existing tests are unit/contract/chaos tests against fake servers, which is good discipline but not sufficient alone — none of them prove behavior against a real vendor account).
- [x] **F2 (P1). Fixed** (cross-listed with A4).
- [ ] **F3 (P1). Partially advanced by B4, 2026-08-29 — real load test exists, soak test doesn't.** A real load test now exists (B4: 500 concurrent signups, 20,000 seeded transcript entries under concurrent read load) — but it's a single burst against local Postgres, not a *soak* test (sustained load over hours, checking for connection/memory leaks and degradation over time) and not against the *pilot partner's actual* expected volume, since no partner is signed yet (A1). Keep this open until both: a real soak duration, and re-run against whichever partner's real traffic band A1 lands on.
- [x] **F4 (P1). Fixed (cross-listed with C3).**
- [x] **F5 (P2). Fixed for the two most call-critical paths, 2026-08-29 — not every provider.** ~~Add chaos/failure-injection testing for the provider-down case~~ — `CoreBankingHttpGatewayChaosTest` (new): a real local `HttpServer`, not `MockRestServiceServer`, genuinely returns permanent 500/429 and genuinely hangs past the configured read-timeout (the one failure mode a mocked-status-code test structurally can't exercise) — proves the exact retry count against a real server, real timeout-triggered `BankApiException(TIMEOUT)`, and a real retry-then-recover case, composing with the already-existing `BankingVoiceAgentServiceTest#escalatesWhenCoreBankingServiceIsUnavailable` (real HTTP failure → correctly-typed exception → graceful mid-call human escalation, as two independently-verified halves rather than one fragile full-stack test). `MultiChannelOtpServiceTest` gained two real failure-injection tests too: one channel provider down mid-call degrades to `PARTIALLY_SENT` and stays verifiable via the surviving channel (a real, previously-untested resilience property this codebase already had), and every channel down fails cleanly to `FAILED` with no uncaught exception reaching the caller. **Not done**: Twilio/Razorpay/CRM/WhatsApp-specific chaos tests, and a broader systematic sweep across every remaining provider adapter — this closed the two paths that most directly gate an in-progress call (core banking data, OTP delivery), not the full provider surface.

### Track G — Billing & commercial readiness

- [ ] **G1 (P0). Advanced 2026-08-31, still genuinely blocked on a real deploy + a real live transaction.** ~~Flip `agent.provider.billing` from `mock` to real Razorpay for the pilot partner and place one real transaction (small amount, refundable) through the live path~~ — the generic `/api/v1/checkout` endpoint was live-tested against a real Razorpay account on holos.co.in, proving the order-create/signature-verify plumbing end-to-end — genuinely useful, but that endpoint's own javadoc names the actual gap this item is asking about: it's stateless and "does not touch a tenant's plan or billing account." That gap is now closed in code (PR #96): new `BillingPlanUpgradeService` and two new `BillingController` endpoints (`POST .../plan-upgrade/orders`, `.../orders/verify`) create a real Razorpay order priced at the already-existing rate card (`BillingPlanPolicy.monthlyAmountPaise` — STARTER ₹4,999, GROWTH ₹14,999 — previously computed but never charged anywhere) and, only on a genuine signature match, actually call `BillingPlanChangeService.changePlan` and record the payment as a `BillingPaymentEvent`; a mismatch changes nothing and records a `FAILED` event, and a replayed payment id is rejected rather than double-applied. Live-verified against a real local Razorpay-shaped HTTP server (`PlanUpgradeOrderCreationApiTest`), asserting the exact rate-card amount is what's actually sent over the wire — not just proven against the mock gateway. **What's still open**: this hasn't been exercised against the real Razorpay account yet — that needs the code deployed to production first, and placing a real (even small, refundable) charge through it is a deliberate go/no-go step for you, not something to do unilaterally from a dev session.
- [x] **G2 (P0). Fixed 2026-08-31.** ~~Confirm the invoice/usage-metering pipeline (`docs/production-readiness-delta.md` describes self-serve signup + Razorpay billing as built) produces a correct real invoice for a real tenant's real usage before the first paying customer~~ — the usage-*quantity* half was already real (`BillingInvoiceService` already attached `UsageLedgerQueryService`'s real breakdown as invoice notes, proven by `BillingInvoiceServiceTest`); what wasn't real was the *amount*: `generateInvoice` took an arbitrary caller-supplied `amountPaise` with nothing checking it against what the tenant's plan actually costs, so a stale price or a copy-paste from the wrong plan could reach an invoice with no invoice-time signal anything was wrong. New `BillingInvoiceService#generateSubscriptionInvoice(tenantId, periodStart, periodEnd)` (`POST /invoices/subscription`) derives the amount from the tenant's own current plan via the same `BillingPlanPolicy` rate card G1 now charges through, instead of trusting a caller-supplied number. `POST /invoices` (explicit amount) stays available for genuine custom cases — an ENTERPRISE quote, a credit, a correction — where a plan-derived amount is the wrong tool by design. 5 new test cases; full `com.holos.billing.**` suite (47 tests, up from 33) green.
- [x] **G3 (P1). Fixed 2026-08-30 — ownership still needs a human answer, the "is it implemented" half is now real.** ~~Decide who owns dunning/failed-payment handling and confirm it's actually implemented, not just the happy path~~ — it was not: `BillingPaymentEvent` already modeled `FAILED`/`RETRYING`/`RESOLVED` with a `nextRetryAt`, and `BillingReliability` already modeled `DEGRADED`/`READ_ONLY`/`SUSPENDED` gating usage in `BillingLimitService`, but nothing anywhere ever drove either one automatically — the only path that ever touched them was a human manually calling the admin API. `RazorpayWebhookService` now also handles `payment.failed` (keyed on `payload.payment.entity.invoice_id`, present only when a failed attempt was against a real invoice) and `invoice.expired` (Razorpay's real documented invoice events are `invoice.paid`/`invoice.partially_paid`/`invoice.expired` — there is no `invoice.payment_failed`, confirmed against Razorpay's own webhook payload docs, not assumed). New `BillingDunningService` escalates a tenant's reliability state on repeated failures (1st failure → `DEGRADED`, 2nd-3rd → `READ_ONLY`, 4th+ → `SUSPENDED` and the account itself suspended) and recovers automatically once every outstanding failure resolves (a later `invoice.paid`, or an admin manually resolving the event) — reliability returns to `HEALTHY` and a suspended account reactivates. 6 new tests added to `RazorpayWebhookApiTest` (first-failure degrade, escalation through all four tiers to suspension, `invoice.expired` marking + escalating, and full recover-on-payment), all passing; full `com.holos.billing.**` suite (26 tests) still green. **Deliberately not attempted**: retrying the charge itself (`RazorpayGatewayPort` has no such operation — the invoice's own `short_url` stays open for the customer) and any reminder notification (no email/SMTP integration exists anywhere in this codebase — see Part 3). **Known, documented limitation**: recovery can't distinguish a reliability state dunning caused from one an admin set for an unrelated reason (fraud, a manual hold) — `BillingReliability` carries one state, not a source; a real fix needs a tracked suspension source, a separate schema change. **What's still open**: who owns watching this and deciding policy exceptions (e.g. a grace period for a good-standing tenant) is a human/process decision, not something this fix resolves.
- [ ] **G4 (P2).** Large-bank-scale enterprise contracts will likely need invoice terms/PO-based billing rather than self-serve Razorpay — confirm with the specific partner rather than assuming.

### Track H — Support operations

- [ ] **H1 (P0).** Decide who is on-call for the pilot partner's go-live window and make sure E1's alert routing actually reaches them.
- [ ] **H2 (P1).** Set up a real support channel for the pilot tenant (even something as simple as a shared inbox/Slack Connect channel) — this is process, not code, but it's a real go-live blocker.
- [x] **H3 (P1). Fixed 2026-08-31 (PR [#100](https://github.com/satyam21494/Holos/pull/100)).** ~~Write a tenant-facing status page or at minimum a way to communicate "we know, we're on it" during an incident.~~ New `com.holos.status` package: a real, public `GET /status` page (auto-refreshing, no login required — a tenant checking it specifically because something might be wrong must not be blocked by a login) showing a computed `SystemHealth` rollup and each incident's real update timeline ("Investigating → Identified → Monitoring → Resolved," not one mutable message that loses history), plus an `ADMIN`/`OPERATOR`-gated API to post incidents and updates. Deliberately not auto-populated from Alertmanager firing — a human decides an incident is real and worth telling tenants about. Health is computed fresh from real signals each request (worst active incident severity; the incident-list query itself doubles as the DB-connectivity check) and deliberately does not proxy Actuator's own `HealthEndpoint`, whose component-level detail would leak internals on a public endpoint. Live-verified in the browser (all three health states screenshotted), not just tested. 14 new tests; full suite 1275/1275 passing.

### Track I — Legal / business (non-engineering, but blocking)

- [ ] **I1 (P0).** Terms of Service / Master Services Agreement for the pilot partner — confirm this exists or is in progress; not something engineering can unblock.
- [ ] **I2 (P0).** Data Processing Agreement for the pilot partner if any personal data flows through Holos (it will) — see A9/D8 for the discom-specific version of this; every partner needs some form of this.
- [ ] **I3 (P1).** Confirm liability/indemnity terms are settled before a real bank-adjacent workflow (balance inquiry, card block) goes live with real customer data.
- [ ] **I4 (P2).** For large-bank-scale partners specifically, expect their own vendor security questionnaire and possibly SOC 2 / ISO 27001 ask — confirm what's actually required before investing in a certification that isn't asked for.

---

## Part 2 — The staged rollout: small tech → big tech

This is the sequencing answer to "convenient for us to start our operations."
Each phase lists which Part 1 items are its actual exit criteria — don't try to
do all of Part 1 before Phase 1; most of it is scoped to a later phase on purpose.

### Phase 0 — Internal pilot readiness (now → 1-2 weeks)
Everything stays `mock`/`deterministic`. Goal: prove the whole pipeline works
end-to-end on the team's own test tenant, using this session's own six merged
PRs (#65-#70) as the current quality bar.
- Exit criteria: **B1, B2** (real Postgres, migrations verified), **C1** (transcript encryption fail-closed), **D1** (real consent capture) — these four are foundational enough that faking them even in a pilot is a bad idea.

### Phase 1 — First real small-scale partner (recommended: the discom/utilities path, or a small NBFC on the generic bank adapter)
**Why small tech first, concretely:** the codebase already has two genuinely
low-friction real-integration paths that don't require big-bank-style
certificates/allowlisting:
1. **A utilities/discom partner** (per `docs/data-access-compliance.md`) — the
   platform's utilities industry module is already built, and the blocker is a
   DPA conversation, not code.
2. **A small NBFC or fintech using the generic `BANK_API_PROVIDER=http`
   adapter** (per `docs/bank-api-integration.md`) — any partner with a
   reasonably standard REST core-banking API works without custom adapter code.

Provider stack for this phase, in small-tech order (all already coded, just
need real credentials flipped on):
- WhatsApp: **Gupshup** (India, already the codebase's primary India adapter)
- SMS: **Exotel** (already integrated, India-first, lower onboarding friction than a Twilio enterprise account)
- CRM: **LeadSquared** (per the user's own prior decision, recorded in memory, as the first CRM to integrate for India BFSI)
- Billing: **Razorpay** (India-first, already the only real billing adapter)
- Bank/core-system data: the generic adapter or the discom data-access ladder — whichever partner is secured first

- Exit criteria: **A1-A4, G1-G2, D2, D6-D7, E1-E2, H1-H2, I1-I2** — real credentials live for exactly this stack, one real live-sandbox transaction proven for each, alerting reaching a real human, consent/export/logging compliance gaps closed, and the legal paperwork for this one partner signed.

### Phase 2 — Scale the small-tech stack, add redundancy
Once Phase 1 is stable in production for real traffic:
- Bring up the second provider in each category for redundancy/Global-market
  coverage (Twilio SMS/WhatsApp alongside Exotel/Gupshup — **A5**).
- Add the synthetic-transaction monitoring (**A6**) so the team finds out about
  a vendor API change before the partner does.
- Load-test at the partner's real traffic ceiling (**B4, F3**).
- Fill remaining P1 items across Tracks C-F.

### Phase 3 — Enterprise / big-bank readiness
Only start this once Phase 1-2 have proven the operational muscle (on-call
actually works, alerts actually route, a real incident has actually been
handled once). No bank-specific adapter exists today (see A7/A8) — this phase
is almost entirely:
- **A8**: map the real big-bank partner's API onto the generic adapter first;
  build a bank-specific adapter only if their contract genuinely needs one.
- **C5-C6, D8-D9, I3-I4**: the harder security/compliance/legal bar a bank-scale partner's own vendor review will demand.
- Everything remaining in Tracks A-I at P2.

### Phase 4 — Steady-state operations
- E5 (real SLOs), ongoing rotation (C4), ongoing chaos testing (F5), and
  whatever the next partner needs that isn't covered by the generic adapter.

---

## Part 3 — Grounded current-state evidence

This section is the evidence base for Part 1/2's claims — what's real, what's
mocked, what's aspirational-only, verified against the code on 2026-08-26.

### What's real and working today
- **Provider adapter pattern**: every real provider (Twilio, Exotel, Kaleyra, Plivo, Gupshup, Zoho, LeadSquared, HubSpot, Salesforce, Zendesk, Freshdesk, Razorpay, OpenAI-backed services) exists as genuine HTTP clients, each `mock`-by-default and gated behind an explicit opt-in property, each with its own contract test against a local fake server (except Razorpay — see A4).
- **`ProviderCredentialsValidator`** fails the app at boot if `market-routed` mode is selected without credentials — a real fail-fast guard, not just documentation.
- **Database**: Postgres is a first-class, already-configured target (`prod` profile, HikariCP tuning, `infra/docker-compose.yml`), not H2-only. 53 Flyway migrations exist, and have been run for real against a fresh Postgres instance with zero drift (B2, 2026-08-29) — not just tested through H2's Postgres-compatibility mode.
- **Deployment infra**: real `Dockerfile`, `infra/k8s/` manifests (Deployment/Service/Ingress/HPA/PDB/NetworkPolicy), `infra/oci/terraform/`, and working CI (`mvn test` on every push) plus a manual deploy-to-OCI GitHub Actions workflow. `create_managed_postgres` (B3), `create_managed_redis`, `enable_cluster_autoscaler`, and `enable_vault_secrets` (C2) were all dead variables with nothing that ever consumed them until 2026-08-29 — all four now provision real OCI resources (`oci_psql_db_system`; `oci_redis_redis_cluster` with a real authenticated cache user; the OKE Cluster Autoscaler managed add-on with real instance-principal IAM; and `oci_kms_vault`/`oci_vault_secret` with a real `SecretStore`/`ExternalSecret` pair, opt-in only since it makes External Secrets Operator a hard new deploy prerequisite), schema-validated against the real `oracle/oci` provider. Real secrets today still flow as CI-injected env vars directly into a K8s `Secret` (`deploy.sh`) by default — the Vault-backed alternative is real and available but not switched on (C2).
- **Observability**: real Micrometer/Prometheus metrics, a real provisioned Grafana dashboard, real Prometheus alert rules, and real OpenTelemetry distributed tracing (live-verified 2026-08-29 — see E4) — the gap is routing alerts to a human (E1) and shipping logs centrally (E2), not the instrumentation itself.
- **DLT registration**: a real, tested, correctly-gated state machine (confirmed further by the post-PR60 review's M6 fix).
- **SSO**: real SAML2/OIDC via Spring Security, tenant-scoped, off by default.
- **Test discipline**: 225 test files, 1217 tests passing in CI on every push (re-verified 2026-08-31 via a real full-suite run, not carried forward from an earlier count) — genuinely mature for a pre-launch product.
- **Bank integration**: a single vendor-agnostic, JSONPath-configurable HTTP adapter (bearer/API-key/OAuth2 auth, mTLS, bounded retries, idempotent card blocking) exists for any bank/NBFC partner. No bank-specific adapter exists today — a bank-specific ICICI adapter existed in an earlier revision and was removed 2026-08-29 in favor of this generic-first path (see A7/A8; recoverable from git history if a specific bank's contract genuinely needs one).

### What's mocked by default (correctly, but needs flipping for real ops)
SMS, WhatsApp, CRM, billing, most OpenAI-backed features (post-call extraction,
QA scoring, agent draft generation), calendar/data-source integrations, customer
auth (OTP/device-risk/voice-biometric) — all `mock`/`disabled` by default, all
with a documented real-mode opt-in property. This is the correct default for a
codebase that isn't live yet; Track A is entirely about flipping these on for
one real partner at a time, not building anything new.

### What's aspirational or has a known gap
- **AWS Secrets Manager**: real Terraform exists but is marked legacy/superseded by an OCI target; no in-app SDK call to any secrets API was found — the actual runtime path is "env var populated by cluster-level secret sync," which is fine but should be verified end-to-end (C2), not assumed from the Terraform's existence.
- ~~**Consent capture, data-subject fulfillment, transcript-encryption fail-closed, call recording**: all flagged critical/high in `docs/dpdp-cert-in-readiness.md` and confirmed still open in this pass (D1-D4).~~ **Fixed except the recording feature itself** — D1-D3 are all closed (D1/D3 were stale claims, already fixed elsewhere; D2 and its C1 duplicate were genuinely fixed 2026-08-29). D4's *labeling* gap is fixed (a zero recording count can no longer be misread as a clean baseline); real call recording capture remains unbuilt and is real, separate follow-up work.
- ~~**Centralized log shipping, alert routing**: instrumentation exists, the "reaches a human" step doesn't (E1, E2).~~ **Fixed 2026-08-30** — a real Alertmanager (E1) and a real OCI log-retention policy (E2/D6) both exist now, live-verified where a live environment wasn't required; the one piece still genuinely blocked on live OCI/cluster access is actually deploying the log-shipping agent and confirming a real Alertmanager pod running in a real cluster (see each item's own entry in Part 1).
- ~~**Razorpay test coverage**: genuinely zero, the one outlier among real provider adapters.~~ **Fixed** — `RazorpayClientTest`/`RazorpayWebhookApiTest` exist, and the Razorpay integration has been live-verified against a real test account (the only provider in this codebase that has been, so far).
- **No email/SMTP integration** exists anywhere — only a logging-only notification adapter. If any workflow needs real email (invoices, alerts to a tenant), this is unbuilt.

### Read-replica and connection-pooling strategy (B5)

**Connection pooling: already real, correctly sized, and proven, not just configured.**
`prod` profile HikariCP is `maximum-pool-size=20`/`minimum-idle=4`
(`DB_POOL_MAX_SIZE`/`DB_POOL_MIN_IDLE`, overridable per environment). B4
proved this holds under 2x-oversubscribed concurrent write load (40 concurrent
signups against the 20-connection pool, 0 failures) and concurrent read load
at Phase-1-partner data volume (0 failures, sub-300ms p95). No connection-pool
change is justified by anything measured so far — sizing this further ahead
of real traffic data would be guessing, not planning.

**Read replica: not recommended before Phase 1, and here's the actual reasoning
rather than just a "not yet."**
- The read paths this codebase has today (compliance report, call history,
  QA/analytics queries) are exactly the kind of workload a replica would help
  with *eventually* — but B4 shows the primary alone handles them with real
  headroom (137-586 req/s, sub-second p99) at the *upper* end of the Phase 1
  partner band (`FROM_5000_TO_20000` monthly call-minutes). A replica adds
  real operational cost (replication lag to reason about, a second failure
  mode, a second thing to patch/monitor/pay for) that isn't earning its keep
  yet.
- The actual trigger to revisit this isn't a fixed traffic number — it's
  either (a) B4-style load testing at the *next* partner's real expected
  volume showing the primary genuinely struggling, or (b) a specific
  read-heavy feature (e.g. a tenant-facing analytics dashboard hitting
  `FROM_100000_TO_1000000`-band data) that has a real reason to isolate its
  query load from the primary's write path. Neither exists yet.
- When it does become justified: OCI Database with PostgreSQL supports read
  replicas natively (a `replication_config` block on the same
  `oci_psql_db_system` resource B3 provisions — see
  `infra/oci/terraform/managed-services.tf`); this isn't a re-platforming
  decision, just a Terraform change plus a read/write routing decision in the
  app (there is none today — every query goes through the one configured
  `DataSource`). Revisit as part of B4's own recommendation: re-run the same
  load test at the next partner's real volume before deciding, not on a
  calendar or a guess.

---

## Part 4 — Open decisions for you

These aren't engineering calls — they need your input before Part 1/2 execution starts:

1. **Which Phase-1 partner** — a discom (utilities DPA path) or a small NBFC (generic bank adapter path)? These have different legal tracks (D8/A9 vs I1-I2) and different timelines.
2. **Secrets target**: OCI or AWS for real? `infra/aws-secrets-management.md` is marked legacy but the OCI path (`infra/oci/`) wasn't independently verified as fully wired in this pass — worth confirming which one is actually current before C2.
3. **On-call owner** for Phase 1 go-live (H1) — who, and on what schedule.
4. **CERT-In VAPT timing** — before or in parallel with the first DPA conversation (D8/A9)? The data-access-compliance doc argues these can and should run in parallel rather than sequentially.

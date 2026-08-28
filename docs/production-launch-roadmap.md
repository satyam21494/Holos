# Holos Production Launch Roadmap

**Goal:** go from "code that works in CI against fake servers" to "real operations,"
starting with a low-friction small partner and working up to enterprise/bank-scale
integrations (ICICI-class). This document lists every action item first, then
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
- [ ] **A3 (P0).** Fix the one already-known live-account risk before it's exercised for real: `ZendeskCrmClient`'s requester payload (`phone` with no `email`) is explicitly flagged unverified against a live Zendesk instance (M7 in `docs/post-pr60-production-readiness-review.md`). If Zendesk is in the first-pilot stack, verify or fix this before go-live; if not, defer.
- [x] **A4 (P1). Fixed.** ~~Add integration test coverage for `RealRazorpayGatewayPort`/`RazorpayClient`~~ — `RazorpayClientTest`/`RazorpayWebhookApiTest` now exist, and were actually run against a real Razorpay test account (not just a local fake server), which caught a real bug (`notes` needed to be a JSON dictionary, not a string) before it could have shipped.
- [ ] **A5 (P1).** Once the first small provider is stable in production, add the second provider in the same category (e.g., if Gupshup/WhatsApp went first, bring up Twilio/WhatsApp for Global-market tenants) and repeat A2's live-sandbox proof for it.
- [ ] **A6 (P1).** Stand up a recurring (weekly or per-deploy) synthetic-transaction check against each live provider in use — one real SMS, one real WhatsApp send, one real CRM write, checked automatically — so a vendor-side API change is caught before a customer hits it.
- [ ] **A7 (P2).** Begin the ICICI Bank onboarding process (see `docs/icici-bank-integration.md`) — this is pure external process, not code: API subscription, credentials, certificates, IP allowlisting, sandbox customer data from ICICI's developer portal. The adapter code (balance/block-card/loan-EMI, all three ICICI portal APIs) is already built and contract-tested; nothing here is blocked on engineering.
- [ ] **A8 (P2).** For any other bank/NBFC partner besides ICICI, use the generic `BANK_API_VENDOR=generic` OAuth2 adapter (`docs/bank-api-integration.md`) rather than building a bank-specific one — confirm their API matches the canonical contract (customer lookup, balance, card actions) before committing to a custom adapter.
- [ ] **A9 (P2).** If pursuing the utilities/discom vertical as a channel (per `docs/data-access-compliance.md`), start the Data Processing Agreement conversation with a target discom's legal/DPO in parallel with — not after — the CERT-In-empanelled VAPT (§ Track D covers the VAPT itself). The DPA is the actual unlock; the VAPT is what gets you in the room to sign it.

### Track B — Database & data infrastructure

- [ ] **B1 (P0).** Point staging at the real Postgres config that already exists (`application.yml`'s `prod` profile block, `infra/docker-compose.yml`) instead of H2. This is a config flip, not new work — confirm it under real load once, don't assume the H2-tested path behaves identically.
- [ ] **B2 (P0).** Run all 50 Flyway migrations against a fresh real Postgres instance (not H2-in-PostgreSQL-compatibility-mode) and diff for any H2-only syntax that slipped through — compatibility mode catches most but not all drift.
- [ ] **B3 (P1).** Establish a real backup/restore procedure for Postgres (automated snapshot + a tested restore, not just "the cloud provider backs it up") and document the RPO/RTO.
- [ ] **B4 (P1).** Load-test the schema under realistic call/message volume for the target pilot partner's expected traffic — no evidence of load testing exists in this codebase today.
- [ ] **B5 (P2).** Plan a read-replica or connection-pooling strategy before the first big-bank-scale partner goes live — HikariCP is tuned in the `prod` profile but replica topology isn't addressed.

### Track C — Security & secrets

- [x] **C1 (P0). Fixed 2026-08-29.** ~~Fix the silent-plaintext-fallback gap~~ — `RedactedTextEncryptionConverter` now fails closed (`TranscriptEncryptionUnavailableException`, mapped to a `503`), the same pattern `EncryptedCredentialConverter` already used for provider credentials. `DurableCallSessionPersistence` calls `ensureConfigured()` before writing any transcript line.
- [ ] **C2 (P0).** Decide and implement the real secrets path for production: the Terraform/K8s tooling for AWS Secrets Manager + External Secrets Operator (or the OCI Vault equivalent referenced in `infra/oci/README.md`) exists as infrastructure automation, but no verification was done in this pass that it's actually wired end-to-end and tested. Confirm one real deploy pulls `PROVIDER_CREDENTIAL_ENCRYPTION_KEY`/`TRANSCRIPT_ENCRYPTION_KEY`/vendor credentials from the real secrets store, not a `.env` file.
- [x] **C3 (P1). Fixed 2026-08-29.** ~~Make the Trivy/SBOM vulnerability scan a blocking gate~~ — `exit-code: "1"` set, and the scan moved to run *before* the image build/push (it scans the filesystem, not a built image, so it never needed to run after) so a failing scan actually blocks the vulnerable image from reaching the registry, not just marks a CI run red after the fact. **Real, pre-existing finding surfaced by this change**: a local dry-run with the same config found 49 CRITICAL/HIGH CVEs in `pom.xml`'s dependency tree and 13 in `sdks/node/package-lock.json` — the next CI run on this branch (or main, once merged) will go red on these until they're actually remediated (dependency upgrades), which is real, separate follow-up work this change does not attempt. That's the point of the gate, not a bug in it — see the PR for the exact breakdown.
- [ ] **C4 (P1).** Decide on and implement credential rotation for provider secrets (Twilio/Exotel/Razorpay/etc.) — encrypted storage exists, a rotation *process* does not appear to.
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
- [ ] **D6 (P1).** Establish real India-region log retention meeting CERT-In's 180-day requirement — `LOG_DESTINATION` defaults to `stdout` with `centralized-log-shipping-enabled=false`, which doesn't satisfy this today.
- [ ] **D7 (P1).** Build the actual CERT-In 6-hour incident-reporting capability — this needs a real alerting pipeline (see Track E) wired to a process with a human on the other end, not just Prometheus alert rules sitting unrouted.
- [ ] **D8 (P2).** Get a CERT-In-empanelled VAPT done before pursuing any DPA-gated data-sharing partnership (discom, bank) that requires it — see A9.
- [ ] **D9 (P2).** Confirm NTP sync compliance on production hosts explicitly (likely satisfied by the host OS/cloud provider already, but unverified in-repo — a five-minute check, not a build item).
- [ ] **D10 (ongoing).** DLT registration itself is real, working code (`TenantDltRegistrationService`, gated correctly per the post-PR60 review's M6 fix) — the action item here is operational, not engineering: actually walk a real tenant through DLT registration on a real DLT platform (Jio TrueConnect/Airtel SmartPing) before their first real SMS send.

### Track E — Observability & incident response

- [ ] **E1 (P0).** Wire Prometheus alert rules (`infra/observability/alerts.yml`, real and already defined) to an actual on-call notification path (PagerDuty, Opsgenie, or even a monitored Slack channel to start) — right now alerts fire into nothing.
- [ ] **E2 (P0).** Stand up centralized log shipping (satisfies D6 too) — pick a destination (CloudWatch, Loki, whatever the deploy target supports) and flip `LOG_DESTINATION`/`centralized-log-shipping-enabled` on.
- [ ] **E3 (P1).** Write a first-incident runbook: what "the SMS provider is down" or "a tenant's live calls are failing" actually looks like in the dashboards that already exist (`infra/observability/grafana/`), and what the first three steps are.
- [ ] **E4 (P1).** Decide on distributed tracing — `docs/technology-stack.md` claims OpenTelemetry is "already wired," which was not independently confirmed in this pass. Verify, and if it's not actually wired, either wire it or stop claiming it in docs.
- [ ] **E5 (P2).** Set up real SLO/error-budget tracking once there's enough real traffic to make it meaningful — premature before Phase 1 traffic exists.

### Track F — Testing & quality gates

- [ ] **F1 (P0).** Do the live-sandbox proof from A2 for every provider before it carries real traffic — this is the test category that's structurally missing (all 1138+ existing tests are unit/contract tests against fake servers, which is good discipline but not sufficient alone).
- [x] **F2 (P1). Fixed** (cross-listed with A4).
- [ ] **F3 (P1).** Add a load/soak test for the pilot partner's expected call volume (cross-listed with B4).
- [ ] **F4 (P1).** Make the CI vulnerability scan blocking (cross-listed with C3).
- [ ] **F5 (P2).** Add chaos/failure-injection testing for the provider-down case (what happens when Twilio/Exotel/Razorpay 500s or times out mid-call) before enterprise-scale — partial coverage likely exists per-adapter's own error handling, but no systematic failure-injection suite was found.

### Track G — Billing & commercial readiness

- [ ] **G1 (P0).** Flip `agent.provider.billing` from `mock` to real Razorpay for the pilot partner and place one real transaction (small amount, refundable) through the live path.
- [ ] **G2 (P0).** Confirm the invoice/usage-metering pipeline (`docs/production-readiness-delta.md` describes self-serve signup + Razorpay billing as built) produces a correct real invoice for a real tenant's real usage before the first paying customer.
- [ ] **G3 (P1).** Decide who owns dunning/failed-payment handling and confirm it's actually implemented, not just the happy path.
- [ ] **G4 (P2).** Enterprise contracts (ICICI-scale) will likely need invoice terms/PO-based billing rather than self-serve Razorpay — confirm with the specific partner rather than assuming.

### Track H — Support operations

- [ ] **H1 (P0).** Decide who is on-call for the pilot partner's go-live window and make sure E1's alert routing actually reaches them.
- [ ] **H2 (P1).** Set up a real support channel for the pilot tenant (even something as simple as a shared inbox/Slack Connect channel) — this is process, not code, but it's a real go-live blocker.
- [ ] **H3 (P1).** Write a tenant-facing status page or at minimum a way to communicate "we know, we're on it" during an incident.

### Track I — Legal / business (non-engineering, but blocking)

- [ ] **I1 (P0).** Terms of Service / Master Services Agreement for the pilot partner — confirm this exists or is in progress; not something engineering can unblock.
- [ ] **I2 (P0).** Data Processing Agreement for the pilot partner if any personal data flows through Holos (it will) — see A9/D8 for the discom-specific version of this; every partner needs some form of this.
- [ ] **I3 (P1).** Confirm liability/indemnity terms are settled before a real bank-adjacent workflow (balance inquiry, card block) goes live with real customer data.
- [ ] **I4 (P2).** For ICICI-scale partners specifically, expect their own vendor security questionnaire and possibly SOC 2 / ISO 27001 ask — confirm what's actually required before investing in a certification that isn't asked for.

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
low-friction real-integration paths that don't require ICICI-style
certificates/allowlisting:
1. **A utilities/discom partner** (per `docs/data-access-compliance.md`) — the
   platform's utilities industry module is already built, and the blocker is a
   DPA conversation, not code.
2. **A small NBFC or fintech using the generic `BANK_API_VENDOR=generic` OAuth2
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

### Phase 3 — Enterprise / big-bank readiness (ICICI-class)
Only start this once Phase 1-2 have proven the operational muscle (on-call
actually works, alerts actually route, a real incident has actually been
handled once). The engineering work for ICICI specifically is **already done**
(three portal APIs, contract-tested) — this phase is almost entirely:
- **A7**: the external ICICI onboarding process itself (subscription, certs, IP allowlisting, sandbox data).
- **C5-C6, D8-D9, I3-I4**: the harder security/compliance/legal bar a bank-scale partner's own vendor review will demand.
- Everything remaining in Tracks A-I at P2.

### Phase 4 — Steady-state operations
- E5 (real SLOs), ongoing rotation (C4), ongoing chaos testing (F5), and
  whatever the next partner after ICICI needs that isn't covered by the
  generic adapter.

---

## Part 3 — Grounded current-state evidence

This section is the evidence base for Part 1/2's claims — what's real, what's
mocked, what's aspirational-only, verified against the code on 2026-08-26.

### What's real and working today
- **Provider adapter pattern**: every real provider (Twilio, Exotel, Kaleyra, Plivo, Gupshup, Zoho, LeadSquared, HubSpot, Salesforce, Zendesk, Freshdesk, Razorpay, OpenAI-backed services) exists as genuine HTTP clients, each `mock`-by-default and gated behind an explicit opt-in property, each with its own contract test against a local fake server (except Razorpay — see A4).
- **`ProviderCredentialsValidator`** fails the app at boot if `market-routed` mode is selected without credentials — a real fail-fast guard, not just documentation.
- **Database**: Postgres is a first-class, already-configured target (`prod` profile, HikariCP tuning, `infra/docker-compose.yml`), not H2-only. 50 Flyway migrations exist.
- **Deployment infra**: real `Dockerfile`, `infra/k8s/` manifests (Deployment/Service/Ingress/HPA/PDB/NetworkPolicy), `infra/oci/terraform/`, and working CI (`mvn test` on every push) plus a manual deploy-to-OCI GitHub Actions workflow.
- **Observability**: real Micrometer/Prometheus metrics, a real provisioned Grafana dashboard, real Prometheus alert rules — the gap is routing those alerts to a human (E1), not the instrumentation itself.
- **DLT registration**: a real, tested, correctly-gated state machine (confirmed further by the post-PR60 review's M6 fix).
- **SSO**: real SAML2/OIDC via Spring Security, tenant-scoped, off by default.
- **Test discipline**: 213 test files, ~1138+ tests passing in CI on every push (per this session's own verification runs) — genuinely mature for a pre-launch product.
- **Bank integration**: ICICI's three retail APIs are fully coded and contract-tested; a generic OAuth2 adapter exists for any other bank/NBFC.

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
- **Centralized log shipping, alert routing, distributed tracing**: instrumentation exists, the "reaches a human" or "actually verified wired" step doesn't (E1, E2, E4).
- **OpenTelemetry "already wired"** (claimed in `docs/technology-stack.md`): not independently confirmed in this pass — verify before relying on it.
- ~~**Razorpay test coverage**: genuinely zero, the one outlier among real provider adapters.~~ **Fixed** — `RazorpayClientTest`/`RazorpayWebhookApiTest` exist, and the Razorpay integration has been live-verified against a real test account (the only provider in this codebase that has been, so far).
- **No email/SMTP integration** exists anywhere — only a logging-only notification adapter. If any workflow needs real email (invoices, alerts to a tenant), this is unbuilt.

---

## Part 4 — Open decisions for you

These aren't engineering calls — they need your input before Part 1/2 execution starts:

1. **Which Phase-1 partner** — a discom (utilities DPA path) or a small NBFC (generic bank adapter path)? These have different legal tracks (D8/A9 vs I1-I2) and different timelines.
2. **Secrets target**: OCI or AWS for real? `infra/aws-secrets-management.md` is marked legacy but the OCI path (`infra/oci/`) wasn't independently verified as fully wired in this pass — worth confirming which one is actually current before C2.
3. **On-call owner** for Phase 1 go-live (H1) — who, and on what schedule.
4. **CERT-In VAPT timing** — before or in parallel with the first DPA conversation (D8/A9)? The data-access-compliance doc argues these can and should run in parallel rather than sequentially.

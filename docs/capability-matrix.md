# Capability matrix

The one current statement of what Holos can do, how far each capability has been proven, and where its
authoritative documentation lives. Other status documents are either runbooks for one capability or historical;
when they disagree with this file, fix this file first, then the other one.

**Reading the columns.** Each is a separate claim; a "yes" in one says nothing about the next.

- **Implemented**: `yes` the code does the whole job, `partial` it does part (the limit is named), `no` it does not.
- **Tested**: `auto` automated tests in this repository exercise it (stubs, local servers, in-process), `none` they do not.
  Automated tests prove Holos's side of a contract; they never prove a vendor still accepts the request.
- **Configured**: `on` works with the shipped defaults, `creds` needs provider credentials or tenant setup, `off`
  disabled until a flag is set. Provider-backed ports default to `mock` (`SMS_PROVIDER`, `WHATSAPP_PROVIDER`,
  `CRM_PROVIDER`, `CALENDAR_PROVIDER`, `DATASOURCE_PROVIDER`, `BILLING_PROVIDER`, `EMAIL_PROVIDER`,
  `BANK_API_PROVIDER`, `REALTIME_PROVIDER`), so a fresh deployment talks to no real vendor.
- **Live-verified**: `yes` it has been exercised against the real service (the evidence is named), `no` it has not.
  "no" is the default: nothing is live-verified until someone ran it against the real thing and wrote it down.
- **Source of truth**: the document or code to read and update for this capability. Human owners are not assigned in
  this repository; add a name to this column when the team decides.

Last reviewed: 2026-10-05. Counts of tests change; run `mvn test` and `python -m pytest` for current results.

## Agent building and release

| Capability | Implemented | Tested | Configured | Live-verified | Source of truth |
| --- | --- | --- | --- | --- | --- |
| Agent builder: graph editor, drafts, autosave, versions, traffic split | yes | auto | on | yes (versioning DRAFT→STAGING→PRODUCTION verified end to end, `holos-rebuild-plan.md`) | `docs/agent-template-studio-status.md` |
| Executable flow contract v1 and editor test sessions with per-turn traces | partial (node fields beyond the v1 contract are rejected, not silently dropped) | auto | on | no | `docs/code-cleanup-and-next-tasks.md` |
| Reviews, release history, rollback, revision conflicts | yes | auto | off (publication gate: `agent.versioning.review.required`, default false) | partial (approval, rollback and the edit-conflict banner exercised in a browser against a local app with mock providers, 2026-10-05; no real tenant) | `docs/code-cleanup-and-next-tasks.md` (task 7) |
| Vibe Studio (server proposal lifecycle) | yes | auto | on (deterministic generator by default; `VIBE_STUDIO_PROVIDER=openai` is optional and needs a key) | no | `docs/vibe-agent-studio.md` |
| Industry templates | partial (validated drafts and a safety scenario; no prebuilt per-template graphs or knowledge binding) | auto | on | no | `docs/agent-template-studio-status.md` |
| Simulation, evaluation, QA scoring | yes | auto | creds (simulation and evaluation run on defaults; model-based QA scoring is disabled until `agent.qa.scoring.provider=openai`) | no | `docs/retell-replication-spec.md` |
| Knowledge base: URL/file ingest, resync, answers | yes | auto | creds (default is mock embeddings and no answer generation; real ones need OpenAI) | no | `docs/industry-modules-and-multi-tenancy.md` |
| Custom tools, webhook tools, MCP | yes | auto | on | no | `docs/ready-made-integrations.md` |

## Voice and telephony

| Capability | Implemented | Tested | Configured | Live-verified | Source of truth |
| --- | --- | --- | --- | --- | --- |
| Media runtime gRPC path (audio in, text out, text in, audio out) | yes | auto (Python suite and a Java cross-language test) | creds (Sarvam, Deepgram, ElevenLabs keys; mock otherwise) | no (adapters not run against real accounts here) | `media-runtime/README.md` |
| End-of-turn detection | partial (silence-based energy VAD tuned by partial transcripts, plus barge-in on the LiveKit bridge; no neural or semantic model, no echo cancellation) | auto | on (`HOLOS_TURN_DETECTOR=auto`, `HOLOS_BARGE_IN_MS`) | no | `media-runtime/README.md` |
| LiveKit room bridge to the Java control plane | yes | auto | creds | partial (connectivity to a self-hosted LiveKit server with the mock loop; no SIP carrier, no real providers) | `media-runtime/README.md`, `docs/holos-rebuild-plan.md` Stage 6 |
| Outbound and inbound calls (Twilio, Exotel, Plivo) | yes | auto | creds | no | `docs/plivo-telephony.md`, `docs/milestone-4-voice-interface.md` |
| OpenAI realtime sessions | yes | auto | creds (`REALTIME_PROVIDER`, default mock) | no | `docs/milestone-3-ai-orchestrator.md` |
| Outbound campaigns and batch calling | yes | auto | creds | no | `docs/conversation-operations-and-sms.md` |
| Call recording metadata (audio itself is not stored by Holos) | yes | auto | off (`CALL_RECORDING_ENABLED`) | no | `docs/media-storage-strategy.md` |

## Messaging and integrations

| Capability | Implemented | Tested | Configured | Live-verified | Source of truth |
| --- | --- | --- | --- | --- | --- |
| SMS with DLT registration (Exotel, Kaleyra, Twilio, market routing) | yes | auto | creds (default mock) | no | `docs/conversation-operations-and-sms.md` |
| WhatsApp (Gupshup, Twilio, Meta direct) | partial (Meta direct lacks inbound webhook, template sync and signature validation) | auto | creds (default mock) | no | `docs/whatsapp-and-multichannel-otp.md`, `docs/direct-messaging-connectivity.md` |
| Multi-channel OTP with fraud limits | yes | auto | creds | no | `docs/whatsapp-and-multichannel-otp.md` |
| CRM: LeadSquared (first priority), Zoho, HubSpot, Salesforce, Zendesk, Freshdesk | yes | auto (stub-server contract tests) | creds (default mock; per-tenant connection) | no | `docs/ready-made-integrations.md` |
| Calendar: Google, Cal.com, Calendly | partial (Calendly books through POST /invitees per its public docs and needs the invitee email; never run against a live account) | auto (contract tests; booking uses the requested slot) | creds | no | `docs/ready-made-integrations.md` |
| Bank API and banking workflows (balance, card block, loan) | yes | auto | creds (default mock) | no | `docs/bank-api-integration.md`, `docs/milestone-2-banking-workflows.md` |
| Outbound request safety (SSRF guard, pinned DNS, bounded bodies) | yes | auto (adversarial cases) | on | no (not probed against a real network edge) | `docs/security-and-compliance.md` |

## Platform, safety and operations

| Capability | Implemented | Tested | Configured | Live-verified | Source of truth |
| --- | --- | --- | --- | --- | --- |
| Tenant isolation, RBAC, API keys, rate limits | yes | auto | on | no | `docs/security-and-compliance.md` |
| Consent capture, data-subject export and deletion, PII redaction in logs | yes | auto | on | yes (log redaction verified against a running server, `docs/dpdp-cert-in-readiness.md`) | `docs/dpdp-cert-in-readiness.md` |
| Billing and metering; Razorpay | yes | auto | creds (`BILLING_PROVIDER`, default mock) | partial (Razorpay verified against a test account; no real transaction) | `docs/production-launch-roadmap.md` (G1) |
| Metrics, dashboards, alert rules, OpenTelemetry tracing | yes | partial | on | yes (OpenTelemetry, 2026-08-29, roadmap E4); alert delivery to a human is not | `docs/incident-runbook.md`, `docs/production-launch-roadmap.md` |
| Status page | yes | auto | on | no | `docs/incident-runbook.md` |
| Operations and live-calls consoles | yes | auto (`OperationsApiTest`) | on | no | `docs/frontend-gap-analysis.md` |
| Console theme, focus and dialog contract | partial (shared contract file plus a static check; per-page CSS not consolidated; populated signed-in states not audited) | auto (`npm run check:ui`) | on | no | `docs/code-cleanup-and-next-tasks.md` (task 10) |

## Build and delivery

| Capability | Implemented | Tested | Configured | Live-verified | Source of truth |
| --- | --- | --- | --- | --- | --- |
| CI: tests, vulnerability and secret scan, SBOM, image publish to GHCR | yes | n/a | on | yes (it runs on every PR) | `.github/workflows/ci.yml` |
| Frontend bundles committed and checked fresh | yes | auto (CI rebuilds and diffs) | on | n/a | `package.json`, `.github/workflows/ci.yml` |
| Node and Python SDKs | yes | auto (smoke tests, drift check) | on | partial (regenerated from the running app's spec and smoke-tested against a local instance, 2026-10-05) | `sdks/README.md`, `sdks/versions.env` |
| Deployment: small OCI VM (primary), OKE, AWS, on-prem (optional) | yes | none | creds | no | `infra/oci/dev/README.md` (primary), `infra/oci/README.md` |

## Superseded documents

These describe earlier milestones or audits and are kept for history only: `docs/production-readiness-delta.md`,
`docs/post-pr60-production-readiness-review.md`, `docs/branch-consolidation-review.md`, `docs/phase-0-commitment.md`,
and the `docs/milestone-*.md` files. Where one contradicts a row above, the row wins.

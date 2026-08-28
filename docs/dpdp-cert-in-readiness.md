# DPDP + CERT-In Engineering Readiness

What is actually built, as of the code, for the two gates [data-access-compliance.md](data-access-compliance.md)
already names: the DPA (a contract, needs Indian counsel) and CERT-In empanelled VAPT (an audit,
needs an empanelled auditor). Neither of those instruments can be produced by this repository —
this document is the missing third piece: a control-by-control account of what the codebase
actually does today, so neither instrument gets drafted or scheduled against a claim this codebase
can't back up.

> Not legal advice, not a security certification, not a substitute for a real audit. This is an
> engineering self-assessment against the two frameworks named in Stage 9's own checklist item
> ("DPDP DPA + CERT-In VAPT process — organisational work, tracked here for visibility, not code").
> Dated to this commit; re-run it before it's relied on again, since the codebase moves.

This document does not repeat [data-access-compliance.md](data-access-compliance.md)'s legal
framing (Fiduciary/Processor split, the DPA clause list, the CERT-In ladder, cost/timing) or
[security-and-compliance.md](security-and-compliance.md)'s pre-production checklist (what to add
before launch). It answers the question neither of those does: for each control either document
assumes or requires, does the code actually do it, partially do it, or not do it at all.

## Part 1 — DPDP Act 2023: what the code actually does

| Obligation | Status | Evidence |
|---|---|---|
| Consent notice | **Built** | `VoiceCallController.twimlFor()` (`src/main/java/com/holos/controller/VoiceCallController.java:213-229`) always speaks a recording/automated-assistance notice before connecting the media stream. Real, unconditional, on every call. |
| Consent **capture** | **Fabricated — critical** | `CallSessionRecord.apply()` (`src/main/java/com/holos/sessions/CallSessionRecord.java:161-164`) unconditionally sets `consentPrompted = true` and `recordingConsentCaptured = true` on every session update, regardless of whether the caller said anything. There is no branch, no real signal captured. `ComplianceReport.sessionsWithRecordingConsent` will therefore always equal `totalCallSessions` — a rubber stamp, not evidence. See Part 3 §1. |
| Data-subject export/deletion request handling | **Fulfilled synchronously (fixed 2026-08-29)** | `ComplianceService.requestExport` now returns the real underlying data (session summary, transcript, recording metadata) in the response, not just an affected-row count. `requestDeletion` actually overwrites each row's own personal-data fields with a fixed tombstone (`CallSessionRecord.redactPii`/`CallTranscriptEntry.redact`/`CallRecordingMetadata.redact`), still refusing on legal hold. No scheduled job exists (fulfillment is synchronous at request time instead, which satisfies "within an SLA window" without needing one) -- if a future async/bulk fulfillment path is ever needed, that's separate, larger scope this fix doesn't attempt. |
| Storage limitation (`deletion-sla`/`export-sla`, 30d/7d) | **Dead config** | `agent.compliance.deletion-sla`/`export-sla` have zero Java consumers anywhere — not bound to any `@ConfigurationProperties`, not read via `@Value`. The SLA exists as a number in `application.yml` and `infra/k8s/base/configmap.yaml` and nowhere else. |
| Retention limits (`transcript-retention`, 180d) | **Tracked, not enforced** | The one `agent.compliance.*` key with a real consumer: `DurableCallSessionPersistence.java:44` computes `retentionUntil` from it. `CallSessionRepository.countExpiredRetentionWithoutLegalHold()`/`CallTranscriptEntryRepository.countExpiredRetention()` *count* expired-but-undeleted rows for the compliance report. Nothing purges them — no scheduled deletion job exists. |
| Retention limits (`recording-retention`, 365d) | **Dead config** | Zero Java usages anywhere, not even read into a field. |
| Data minimization for sensitive fields | **Built** | `TranscriptRedactor` (`src/main/java/com/holos/service/TranscriptRedactor.java`, tested via `TranscriptRedactorTest.java`) regex-redacts OTPs, PINs/CVVs, card-like numbers, and emails before text reaches persistence or the model. Covers the conversation-transcript path only, not arbitrary log statements elsewhere in the codebase. |
| Encryption at rest (transcripts) | **Real, fail-closed (fixed 2026-08-29)** | `RedactedTextEncryptionConverter` (`src/main/java/com/holos/sessions/RedactedTextEncryptionConverter.java`) does AES-256-GCM with a random 12-byte IV, applied to `CallTranscriptEntry.redactedText`. Previously silently stored plaintext if `TRANSCRIPT_ENCRYPTION_KEY` was unset (no fail-fast, no warning) -- now throws `TranscriptEncryptionUnavailableException` instead, matching `EncryptedCredentialConverter`'s own fail-closed pattern. See Part 3 §3. |
| Encryption at rest (caller phone number, customer id) | **Not built** | `CallSessionRecord.callerPhoneNumber`/`customerId` have no `@Convert` — plaintext in Postgres. |
| PII scrubbing in logs (`record-pii-in-logs`) | **Real, wired (fixed 2026-08-29)** | `PiiRedactingMessageConverter` (registered in a new `logback-spring.xml`) redacts every log message by default, reusing `TranscriptRedactor`'s own patterns (extracted into shared `PiiRedactionPatterns`). Verified live: a real request's email appeared as `[REDACTED_EMAIL]` in the actual log output by default, and unredacted with `RECORD_PII_IN_LOGS=true` set. |
| Access control on admin/compliance/tenant APIs | **Built** | RBAC (`PLATFORM_ADMIN`/`TENANT_ADMIN`/`AGENT_DESIGNER`/`ADMIN`/`OPERATOR`/`AUDITOR`/`SUPPORT_AGENT`/`SERVICE`/`INTEGRATION_SERVICE`), SSO (SAML2/OIDC, off by default), JWT bearer with a real role-claim-to-authority converter, and per-tenant self-serve API keys — all real, tested, built across Stages 8–9. `ComplianceController`'s own endpoints are `@PreAuthorize`-gated (`ADMIN`/`AUDITOR` for report/export, `ADMIN` only for deletion). |
| Default credentials | **Named gap, unchanged** | `security-and-compliance.md` already lists "Replace default basic-auth users with bank IAM/OIDC before production launch." Confirmed still true: `admin`/`{noop}admin` and three other accounts are live by default (`application.yml:283-295`) whenever their env vars aren't overridden — `{noop}` means unhashed plaintext comparison. Not a new finding, corroborating an existing one. |
| Audit trail immutability | **App-level only** | `OutboxEvent` (`src/main/java/com/holos/events/OutboxEvent.java:112-121`) computes a SHA-256 `immutableHash` over its own fields at `@PrePersist`, and core columns are `updatable = false` at the JPA level. Real, genuine tamper-evidence — but not database-enforced: none of the 29 Flyway migrations has a `REVOKE UPDATE/DELETE`, trigger, or rule on `outbox_events`. `JpaRepository.delete()`/`.deleteAll()` are inherited and simply never called today, not structurally prevented. `agent.compliance.immutable-audit-required` is, like `record-pii-in-logs`, a dead flag with zero code consumers. |
| No secondary use / no model training on customer data | **Architecturally plausible, not a written commitment** | No fine-tuning or training pipeline exists anywhere in the codebase that would ingest customer transcripts — LLM calls are per-request against provider APIs. This is an absence, not an enforced control; `data-access-compliance.md` §2 already flags that this needs to become a written contractual commitment, not rest on "nothing does it today." |
| Call recording | **Not implemented at all** | `CallRecordingMetadata` is never instantiated anywhere in `src/main/java` (`grep -rn "new CallRecordingMetadata("` is empty). No `<Record>` TwiML verb exists. `agent.compliance.recording-enabled` has zero consumers. The compliance report's recording fields (`recordingMetadataEntries`, `recordingsWithConsent`, `encryptedRecordings`) will always read `0` — which reads as "clean" rather than "not built." See Part 3 §4. |

## Part 2 — CERT-In readiness

A CERT-In empanelled VAPT can only be performed by an actual empanelled auditor; nothing in this
repository, including this document, can substitute for that engagement. What this repo can do —
and did, as part of this pass — is an internal security self-review: the `security-review` skill
was run against the most recent merged change (Stage 9's on-prem packaging PR) and returned no
confirmed findings above the review's own confidence threshold. That is evidence the review
*process* works, not evidence the platform is VAPT-clean — a real empanelled audit covers the whole
system, not one PR's diff, and needs to be commissioned per the ladder in
`data-access-compliance.md` §4/§6.

Against the CERT-In Directions (April 2022) `data-access-compliance.md` §3 already cites as applying
directly to us:

| Requirement | Status |
|---|---|
| Security logs retained within India for 180 days | **Not met.** `LOG_DESTINATION` defaults to `stdout` (`application.yml`), `centralized-log-shipping-enabled` defaults to `false`. No log-shipping destination, retention policy, or India-region guarantee is configured anywhere in this repo today — not in the app config, not in `infra/on-prem`, `infra/aws`, or `infra/oci`. |
| Incident reporting to CERT-In within 6 hours | **Not met.** No incident-response runbook or alerting pipeline in this codebase is wired to that specific SLA. `security-and-compliance.md` already lists "add alerting for failed verification spikes, webhook signature failures, escalation spikes, and audit outbox backlog" as a still-open item — the alerting this SLA would depend on doesn't exist yet, let alone a 6-hour-clocked escalation path to CERT-In itself. |
| Clock synchronization to NTP | **Likely satisfied, not verified.** Almost certainly true by default via the underlying container/host OS, but nothing in this repo configures or asserts it explicitly. |

Dependency and vulnerability scanning, relevant to any VAPT scoping conversation: `.github/workflows/ci.yml`
runs a Trivy filesystem scan (`scan-type: fs`, `severity: CRITICAL,HIGH`) on every push/PR and
generates an SPDX SBOM on every build — real and running. It is **not a blocking gate**: no
`exit-code` is set, so a CRITICAL finding does not fail the build; the SARIF upload is
`continue-on-error: true` (PR runs have a read-only token, so upload fails harmlessly there). There
is no Dependabot/Snyk-style continuous dependency-version alerting configured.

## Part 3 — Priority-ordered findings, not fixed in this pass

This pass was explicitly scoped as organizational/documentation work, matching the plan's own
framing of this checklist item — none of the following were changed. In priority order for a
follow-up engineering pass:

1. **Critical — fix consent rubber-stamping.** ~~`CallSessionRecord.apply()` hardcoding
   `consentPrompted`/`recordingConsentCaptured` to `true` unconditionally~~ **Fixed as of a later
   pass than this document (verified 2026-08-29, re-checking the code rather than trusting this
   doc's own claim before touching anything else nearby).** `CallSessionRecord.apply()` now derives
   both flags from `CallSession.isConsentDisclosed()`/`isRecordingProceeded()`, which
   `BankMediaStreamHandler.startSessionIfNeeded` sets `true` only for `TWILIO`/`EXOTEL` sessions,
   and only after reasoning through (with its own documented, live-verified proof) that reaching
   that WebSocket event is itself evidence the consent-disclosure `<Say>` verb already played. This
   document's own claim above was stale; left the strikethrough in place rather than silently
   deleting a wrong claim, so a future reader can see what changed and why.
2. **High — build or remove the export/deletion SLA enforcement.** **Fixed (2026-08-29).**
   Fulfilled synchronously instead of via a scheduled job — `ComplianceService.requestExport` now
   returns the real data (session/transcript/recordings), and `requestDeletion` actually redacts
   each row's personal-data fields (`CallSessionRecord.redactPii`/`CallTranscriptEntry.redact`/
   `CallRecordingMetadata.redact`) rather than only timestamping the request. Real, related gap
   found and closed along the way: `legalHold` had a consumer (the deletion refusal check) but no
   way to ever become `true` anywhere in this codebase — now fully closed too, not just made
   testable: `PUT`/`DELETE /api/v1/admin/compliance/legal-hold` let an `ADMIN` actually place and
   release a hold, with a real audit trail (who, when, a required reason) via
   `CallSessionRecord.placeLegalHold`/`releaseLegalHold` (V53 migration).
3. **High — fail fast on missing `TRANSCRIPT_ENCRYPTION_KEY`.** **Fixed (2026-08-29).**
   `RedactedTextEncryptionConverter` now throws `TranscriptEncryptionUnavailableException` (mapped
   to a `503` via `ApiExceptionHandler`, not an opaque `500`) when the key is missing or malformed,
   the exact pattern `EncryptedCredentialConverter` already used for provider credentials.
   `DurableCallSessionPersistence.saveMissingTranscriptEntries` calls
   `RedactedTextEncryptionConverter.ensureConfigured()` before writing any line, so a
   misconfigured deployment fails the whole transaction cleanly rather than partially writing a
   transcript. A pre-existing plaintext row (written before this fix, if any real deployment has
   one) is still read back rather than refused -- unlike the credential converter, this one had a
   real plaintext-fallback era, and refusing to read a row that predates the fix would turn "closed
   a gap" into "broke call history for old calls."
4. **Medium — resolve recording's status.** Either implement it for real (schema and report fields
   already exist) or remove the dead fields, so `ComplianceReport` can't read as "0 recording
   issues" when the real answer is "recording doesn't exist."
5. **Medium — wire `record-pii-in-logs` to a real logging filter.** **Fixed (2026-08-29).**
   `PiiRedactingMessageConverter`, registered via a new `logback-spring.xml`, redacts every log
   message's `%m`/`%msg`/`%message` rendering by default, reusing the same patterns
   `TranscriptRedactor` already used (extracted into shared `PiiRedactionPatterns`). Verified live
   against a real running server, not just tests: a real request's email appeared as
   `[REDACTED_EMAIL]` in the real log output by default, and unredacted once
   `RECORD_PII_IN_LOGS=true` was set. One real bug caught only by that live check: Spring Boot's
   default log pattern uses `%m` specifically, not `%msg`/`%message` — overriding only the latter
   two would have compiled cleanly and looked correct while silently never applying to real output.
6. **Low — consider database-level immutability** for `outbox_events` (a `REVOKE UPDATE, DELETE` or
   a trigger) on top of the existing application-level hash, closing the gap between "nothing calls
   delete today" and "nothing *can*."

## How to use this document

This is a snapshot, not a certification — re-run the underlying checks (grep the flags, re-read the
methods cited above) before relying on it again, since none of it is enforced by a test that would
fail if the code regressed. The actual next organizational steps remain exactly what
`data-access-compliance.md` §9 already lists: draft the DPA once with counsel (reusable across
customers), decide the no-training commitment in writing, and commission a CERT-In empanelled VAPT
at Stage 2 of that document's ladder — ideally after item 1 above is fixed, since "our consent
capture is fabricated" is not a sentence to say out loud to an auditor or a bank's legal team.

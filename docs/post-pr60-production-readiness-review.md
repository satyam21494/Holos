# Post-PR #60 production-readiness review

> **Status (2026-08-26): every finding in this document is closed except
> M8/M9,** which are open pending a product/design decision (not a code
> fix — see the MEDIUM section). That's all 3 CRITICAL, all 6 HIGH, 8 of 10
> MEDIUM, and all 7 LOW findings fixed, documented, or confirmed as needing
> no change. See "Fixed" notes inline under each finding below.

**Scope:** every commit merged to `main` between PR #60 (`30497e7`) and the current
tip (`cb25f47`) — 21 commits, 463 files, ~21.8k lines added. This is a large,
multi-author surface (commits from `satyam21494/codex/setup-surface-unification`
plus several pushed directly by this account) spanning telephony, WhatsApp/SMS,
CRM routing, billing, a governed tool catalogue, agent authoring, an LLM-powered
flow-generation feature, live-call supervision, simulation batch testing, and a
frontend/SSO unification pass.

**Method:** seven parallel reviews, each covering one subsystem, each reading
every changed file in full (not just diff hunks) against the codebase's own
established conventions — tenant isolation on every query, service-layer
validation, encrypted/never-re-shown credentials, forward-only version
promotion. Findings below are deduplicated and ranked. This document is
**findings and a remediation plan only** — no code has been changed yet.

**Commits reviewed** (oldest → newest):

```
c75ee1a  feat: add Holos operate workspace
b15ba87  Unify workspace shells and evidence-driven setup surfaces
1c8f84c  Derive tenant sessions and return SSO users to console
b79444e  Add single-prompt authoring, tool bindings, and publishing
f63af28  Add governed tool catalogue and custom tool nodes
f217bb6  Add durable simulation panel and batch testing API
b40b8c4  Add live call supervision and campaign contact progress APIs
a850f32  Expand billing APIs and navigation
9c37d21  Add preview tool catalogue and agent tool responses
edc9db9  Apply authenticated theme across static pages
8093fa1  Configure Plivo credentials and feature gates
2fb85aa  Document Plivo telephony routing and provider controls
4cbce20  Track telephony stream lifecycle across WebSocket and callbacks
67305b1  Add SMS provider delivery results and call metadata fields
52d94d3  Support rich WhatsApp message payloads across providers
d25411e  Add Zendesk and Freshdesk CRM routing
cb25f47  Add review-first Vibe Agent Studio flow generation
```

(Merge commits `7954d5e`, `0d475dd`, `df276c2`, `9e9b3f9` omitted — content
covered via their constituent commits above.)

---

## Executive summary

Tenant isolation — this codebase's core discipline — holds almost everywhere.
The exceptions are exactly the three places that matter most: **who can act on
a live call**, **who can register a tool that calls arbitrary URLs**, and
**whether a cross-tenant SIP transfer can be forged**. Those three are the real
blockers. Everything else is either a functional bug in a specific integration
(Freshdesk, Twilio WhatsApp buttons/lists, tool-node branching) or a design
gap that degrades gracefully today but needs closing before it's load-bearing
(rate limiting, webhook signatures, the simulation "durable" claim).

**3 CRITICAL, 6 HIGH, 10 MEDIUM, 7 LOW** findings below. None require a
rewrite — every fix is scoped to one file or one method. Estimated total
remediation: 2–3 focused days for CRITICAL+HIGH, another 1–2 for MEDIUM.

---

## CRITICAL — block production before anything else ships

### C1. Live-call supervision has no authorization check at all
`src/main/java/com/holos/monitoring/LiveCallController.java:47-68`

`takeover`, `transfer`, `accept`, `resume` carry no `@PreAuthorize`, unlike
`TenantUserRoleController` and every other privileged-action controller in the
codebase. `TenantContextInterceptor` only checks tenant *membership*, not
role — so any authenticated user of a tenant, including `AGENT_DESIGNER`, can
barge into or transfer **any live call on that tenant**, with no
supervisor/`TENANT_ADMIN` gate. The controller's own class Javadoc still says
"read-only... nothing here mutates a call's state" — stale and contradicted by
the four mutation endpoints this same commit added, which suggests the
endpoints were never reviewed as mutating, privileged actions.

**Fix:** add `@PreAuthorize(TenantAdminAuthorization.EXPRESSION)` (or a new
supervisor-role expression if `AGENT_DESIGNER` should retain some subset) to
all four endpoints; correct the class Javadoc; add a test asserting a
non-privileged role gets 403.

**Fixed.** `@PreAuthorize(TenantAdminAuthorization.EXPRESSION)` added to
`takeover`/`transfer`/`accept`/`resume`; class Javadoc corrected. New test
`agentDesignerIsRefusedOnLiveCallSupervisionButTenantAdminReachesTheHandler`
in `TenantRoleEnforcementTest` proves `AGENT_DESIGNER` gets 403 on all four and
`TENANT_ADMIN` reaches the handler (404 on an unknown session, proving the
gate passed). Note: H5 (operator identity still client-supplied) is separate
and remains open.

### C2. Custom-tool registration/deletion has no authorization guard
`src/main/java/com/holos/tools/ToolCatalogController.java:20-77`

This is a straightforward privilege-escalation bug: the pre-existing
`CustomToolController` (`/custom-tools`) requires `TENANT_ADMIN` to register a
tool, with an explicit Javadoc reason — *"registering a tool points the
platform at an arbitrary tenant-supplied URL that it will then call during
real conversations."* This new controller (`/tools`) calls the exact same
`CustomToolDefinitionService.register(...)` for `POST /tools/custom` and
disables a tool via `DELETE /tools/custom/{toolName}` — **with no
`@PreAuthorize` at all**. Base security config grants `/api/v1/tenants/**` to
`AGENT_DESIGNER` and `SUPPORT_AGENT` too, both roles the sibling controller
deliberately excludes. Any agent-designer or support-agent principal can now
register (or disable) an arbitrary outbound webhook tool through this second
door.

**Fix:** add the identical `@PreAuthorize(TenantAdminAuthorization.EXPRESSION)`
this sibling controller already uses to `ToolCatalogController`'s mutating
endpoints (read-only listing can likely stay open). Add a test proving
`AGENT_DESIGNER` gets 403 on both `POST /tools/custom` and `DELETE
/tools/custom/{toolName}`.

**Fixed.** `@PreAuthorize(TenantAdminAuthorization.EXPRESSION)` added to
`createCustomTool` and `disableCustomTool`; `list` stays open (the graph
builder's Tools panel needs it for `AGENT_DESIGNER`). New test
`agentDesignerIsRefusedOnCustomToolRegistrationAndDisableButTenantAdminSucceeds`
in `TenantRoleEnforcementTest` proves the 403/allowed split on both mutating
endpoints while confirming `list` remains reachable by a designer.

### C3. WhatsApp BUTTONS/LIST messages are non-functional for every Global-market tenant
`src/main/java/com/holos/provider/whatsapp/TwilioWhatsAppClient.java:91-96`

`formBody` routes `BUTTONS` and `LIST` message types into the same branch as
`TEMPLATE`, which requires `message.templateName()`. `WhatsAppMessage.buttons()`
/`.list()` never set `templateName`. Every Global-market tenant is routed to
this client by `MarketRoutedWhatsAppProviderPort` — so any BUTTONS/LIST send
throws `IllegalArgumentException` on every call, while the identical message
type works correctly for India tenants (routed to `GupshupWhatsAppClient`,
which has real quick-reply/list mapping). `TwilioWhatsAppClientTest` never
exercises either message type, which is how this shipped unnoticed. This is
the entire point of the commit ("rich WhatsApp message payloads") silently
non-functional on one of two providers.

**Fix:** implement Twilio's actual quick-reply/list content-template mapping
(Twilio WhatsApp buttons/lists use Content API templates, a different shape
from a freeform `TEMPLATE` send — this needs real API-shape work, not a
one-line fix). Add the missing test coverage mirroring
`GupshupWhatsAppClientTest`'s button/list cases.

**Fixed.** The real constraint here is provider-specific and can't be papered
over with one rule: Gupshup can send buttons/lists ad hoc (no template), but
Twilio genuinely requires a pre-approved Content Template (`ContentSid`) for
structured content even inside an open session — and
`WhatsAppDeliveryService.resolveTemplate` was unconditionally *forbidding* a
template on BUTTONS/LIST, which is what made a Twilio send structurally
impossible regardless of what the caller supplied.
- `WhatsAppMessage.buttons()/.list()` gained overloads that accept an optional
  `templateName` + `templateVariables` (the template entity already had
  `buttonsJson`/`listSectionsJson`/`providerTemplateId` columns built for
  exactly this, unused until now).
- `WhatsAppDeliveryService.resolveTemplate` now makes a template *optional*
  (not forbidden) for BUTTONS/LIST — supplying one resolves and validates it
  (must be `APPROVED`, same as TEMPLATE) and forwards the provider template id
  through; omitting one still works for ad-hoc-capable providers.
- `TwilioWhatsAppClient` still requires a template for BUTTONS/LIST (that's
  Twilio's real constraint, not a bug), but now fails with a clear, actionable
  message — *"requires a pre-approved Content Template... register one and
  resend"* — instead of a confusing generic "templateName is required."
New tests: `WhatsAppDeliveryServiceTest` (ad-hoc send succeeds, a supplied
template resolves and forwards, an unapproved template is rejected before any
send attempt) and two new `TwilioWhatsAppClientTest` cases (a supplied
template sends correctly; no template fails with the new actionable message,
for both BUTTONS and LIST).

---

## HIGH — fix before this code carries real traffic

### H1. WhatsApp/SMS delivery webhooks are unauthenticated
`src/main/java/com/holos/provider/whatsapp/WhatsAppController.java:44-48`,
`src/main/java/com/holos/sessions/SmsAndRecordingCallbackController.java:20-25`

Neither webhook verifies a provider signature or shared secret before trusting
the payload. The SMS controller's own class Javadoc claims signature
verification "stays in the configured provider adapter," but none of the new
provider clients contain inbound-webhook verification — they're outbound-send
only. The SMS webhook additionally allows lookup by `providerMessageId` with
**no tenant scoping** when `tenantId` is omitted. Anyone who can guess/observe
a `deliveryId` or `providerMessageId` can forge delivery status for another
tenant's message.

**Fix:** add signature verification per provider (Twilio/Gupshup/etc. each
have a documented webhook-signing scheme) before processing either callback;
require `tenantId` on the SMS webhook and reject if absent.

**Fixed, with a deliberate scope decision.** Both webhook endpoints are
shared across whichever market-routed provider actually sent a given message
(Twilio or Gupshup for WhatsApp; Twilio, Exotel, or Kaleyra for SMS) — a full
per-provider signature implementation across all of those without live
provider access to verify each scheme correctly risked either blocking real
traffic on a wrong implementation or giving false confidence on an
unverified one. Instead, both endpoints now require a shared secret
(`X-Webhook-Secret` header, checked via the existing
`TelephonySignatureValidator.isValidSharedSecret` — the same constant-time
pattern already used for the OpenAI realtime webhook and Exotel's voice
callback), configured via new `agent.whatsapp.webhook.*` /
`agent.sms.webhook.*` properties, off by default so this doesn't break an
existing deployment that hasn't provisioned a secret yet. The SMS webhook's
`tenantId` parameter is now required (was `required = false`, with an
unscoped `findById`/`findFirstByProviderMessageId` fallback when
absent) — blank/missing now fails with 400 before any lookup happens. Real
per-provider signature verification (Twilio's `X-Twilio-Signature` HMAC
scheme is already implemented and reusable via `TelephonySignatureValidator`
for voice; extending it here, plus Gupshup/Exotel/Kaleyra's own schemes, is
tracked as a follow-up, not done in this pass). New tests: `SmsAndRecording
CallbackApiTest` (no secret → 403, correct secret → 200 and status actually
updates, blank tenantId → 400) and `WhatsAppDeliveryWebhookApiTest` (same
no-secret/correct-secret shape).

### H2. Plivo SIP REFER has no cross-tenant ownership check
`src/main/java/com/holos/provider/plivo/PlivoSipReferController.java:20-21`,
`PlivoSipReferService.java:13`

`tenantId` is accepted (used only for the `@PreAuthorize` check) but never
passed into `transfer()`. The service validates domain suffix and E.164 format
of the target, but never confirms `sessionId`/`callId` actually belongs to the
calling tenant. A tenant admin on their own tenant could submit another
tenant's live call identifiers and trigger a transfer for a call they don't
own. Every *other* Plivo controller in this same PR threads `tenantId`
correctly through `TenantTelephonyCredentialResolver` — this one is the
exception. Blast radius today is limited (the default `SipReferCommandPort` is
`LoggingSipReferCommandPort`, a no-op), but the authorization hole is real and
becomes live traffic-affecting the moment a real transport is configured.

**Fix:** thread `tenantId` into `PlivoSipReferService.transfer()` and verify
`sessionId`/`callId` ownership via the existing session/call repository before
acting, matching the pattern the other Plivo controllers already use.

**Fixed.** Added a new `CallSessionOwnershipPort` (mirroring the existing
`SipReferCommandPort` shape, so it stays trivially fakeable in unit tests)
with a production adapter, `BankingVoiceAgentCallSessionOwnershipPort`, backed
by the same `BankingVoiceAgentService.findSession` lookup
`LiveCallMonitoringService` already uses for its own ownership check.
`transfer()` now takes `tenantId` and rejects before building any transfer
command if the session doesn't belong to that tenant. New test
`rejectsATransferForASessionThatDoesNotBelongToTheCallingTenant` in
`PlivoSipReferServiceTest` proves the command port is never invoked in that
case.

### H3. Freshdesk CRM client uses the wrong payload shape
`src/main/java/com/holos/provider/crm/FreshdeskCrmClient.java:44-46`

Nests requester data as `{"requester": {"name": ..., "phone": ...}}` —
Zendesk's shape, not Freshdesk's. Freshdesk's real `POST /api/v2/tickets`
takes `name`/`phone`/`email` as top-level fields and silently ignores
unrecognized keys, so every ticket created through this client will succeed
(200/201) while silently dropping the customer's identity. No test exists for
either new client, which is why this wasn't caught.

**Fix:** correct the payload to Freshdesk's actual schema; add
`FreshdeskCrmClientTest`/`ZendeskCrmClientTest` and a routing test in
`TenantRoutedCrmSyncPortTest` for both new providers, matching the existing
per-provider test discipline (Zoho/HubSpot/Salesforce/LeadSquared all have
one).

**Fixed.** `FreshdeskCrmClient.sync` now sends `name`/`phone` as top-level
ticket fields instead of nesting them under a `requester` object — Zendesk's
shape, which Freshdesk would have silently accepted (ignoring the
unrecognized key) while dropping the customer's identity from every ticket.
Added `FreshdeskCrmClientTest` and `ZendeskCrmClientTest` (both previously
missing entirely), each verified against a real local `HttpServer`, plus
three new `TenantRoutedCrmSyncPortTest` cases: Zendesk routes only to the
Zendesk client, Freshdesk routes only to the Freshdesk client, and a
misconfigured (client-not-wired) Zendesk connection fails with a clear
`IllegalStateException` rather than a `NullPointerException`. Zendesk's own
payload shape was left unchanged — M7 (phone-only requester, unverified
against a live Zendesk instance) is a separate, lower-severity finding and
remains open.

### H4. Simulation batch runner discards the entire run on one failure — contradicts "durable"
`src/main/java/com/holos/simulation/SimulationService.java:100-144`

`runBatch` wraps the whole batch loop in one `@Transactional` method. The
`catch (RuntimeException)` block calls `run.fail(...)` and saves it, then
**rethrows** — which propagates out of the transactional method and triggers
Spring's default rollback-on-unchecked-exception for the *entire* transaction,
including the run row itself and every already-passed test case's result. One
transient failure (a flaky LLM/tool call) discards the whole run with **no
run row persisted at all** — the opposite of "durable." Not covered by
`SimulationServiceTest` (no test exercises the exception path).

**Fix:** persist the run row and each result outside the failure-prone
transaction boundary — e.g. `REQUIRES_NEW` for the run-row insert and each
per-case result save, so a mid-batch failure marks that one case failed
without losing the run or prior results. Add a test that forces a mid-batch
exception and asserts the run + prior results survive.

**Fixed.** `runBatch` is no longer `@Transactional` at all — every write it
causes now goes through a new `SimulationRunPersistence` collaborator bean,
whose `startRun`/`saveResult`/`completeRun` are each `@Transactional(REQUIRES_NEW)`
and commit independently. This has to be a *separate bean*, not just more
`@Transactional` methods added to `SimulationService` itself: Spring's
transaction proxy only intercepts calls that go through the bean proxy, and
`SimulationService` calling them on `this` from within its own class would be
self-invocation — which silently bypasses `REQUIRES_NEW` entirely (a real,
easy-to-miss Spring gotcha, called out explicitly in both classes' javadoc so
it isn't reintroduced later). Each test case now runs inside `runOneCase`,
which never throws — any failure reading the case's turns, executing it, or
saving its result is caught and turned into its own failed
`SimulationTestResult`, so the batch loop always proceeds to the next case.
New test: `SimulationRunDurabilityTest`, a real `@SpringBootTest` (a
Mockito-only unit test can't prove this — `REQUIRES_NEW` only does anything
through a real transaction-manager-backed proxy) that runs three cases with
`FlowTestSessionService` mocked to throw on the middle one, and asserts the
run completes with 2 passed/1 failed, all three results are independently
queryable afterward, and the run row itself persisted with status
`COMPLETED` — not lost, not `FAILED`.

### H5. Live-call `operator` identity is client-supplied, not authenticated
`LiveCallController.java:46,52,58,64`

`operator` is a `@RequestParam(defaultValue = "operator")` string, never
resolved from the authenticated principal. Combined with C1, this means the
audit trail for who took over/transferred/resumed a live call can't be
trusted even after the authorization gap is closed.

**Fix:** derive `operator` from the authenticated principal (same fix shape as
H6 below), not a request parameter.

**Fixed** — see H6 below for the shared mechanism; both landed together.

### H6. `appliedBy`/`rejectedBy` on Vibe Agent Studio are client-supplied
`src/main/java/com/holos/vibe/VibeFlowStudioService.java:107,153,167`

Status itself (VALIDATED/APPLIED/REJECTED) can't be forged — there's no
client-settable status field, so this isn't an authorization bypass. But the
audit trail for exactly the "human review gate" this feature's safety story
depends on can be attributed to any name the caller supplies. The same
pattern pre-exists for `promotedBy`/`publishedBy` in `AgentController`, so
this is systemic, not newly introduced — but it's worth closing here first
since Vibe Studio explicitly markets itself as "review-first."

**Fix:** derive `appliedBy`/`rejectedBy` from the authenticated principal
across both `VibeFlowStudioService` and `AgentController`'s promote/publish
paths, as one consistent follow-up.

**Fixed, across all three call sites in one pass.** New shared helper
`com.holos.security.AuthenticatedActor.resolve(authentication, suppliedFallback)`:
when a real, server-verified `Authentication` is present (not null, not
anonymous), its name always wins over whatever the client sent; the
client-supplied value is used only as a fallback when security is disabled
(`agent.security.enabled=false`), where there's no real identity to derive
from — the same bypass `TenantAdminAuthorization` already grants at the
authorization layer, now mirrored here for audit identity. Wired into:
- `LiveCallController` — `operator` on all four mutating endpoints (H5).
- `AgentController.promote`/`.publish` — `promotedBy`/`publishedBy` (the
  "systemic, not newly introduced" half of H6, closed as the doc's own
  recommendation suggested, alongside Vibe Studio rather than left open).
- `VibeFlowStudioController.generate`/`.apply`/`.reject` — `requestedBy`/
  `appliedBy`/`rejectedBy` (H6's original target).

None of the underlying services changed — each controller resolves the actor
and passes the resolved value through, so `VibeFlowStudioService`'s own
`actor(...)` fallback-to-`"vibe-studio"` defaulting for a still-blank value is
untouched. New tests in `TenantRoleEnforcementTest`: a forged `promotedBy` in
a promote request is discarded in favor of the authenticated principal's real
name; same for `operator` on live-call takeover and for `requestedBy`/
`appliedBy` on Vibe Studio generate/apply — each asserts the response reflects
the real identity, not the attacker-supplied one.

---

## MEDIUM

> **Status (2026-08-26): M1–M7 fixed, M10 acknowledged (no code change needed).
> M8/M9 need a product/design decision before any code changes — not made
> unilaterally here.** Details per item below.

| # | Finding | File(s) | Status |
|---|---|---|---|
| M1 | No rate limiting on the LLM-backed `/vibe/generations` endpoint — no rate-limiting infra exists anywhere in the codebase, and this is the first endpoint that spends real money per call. | `VibeFlowStudioController.java:25-33` | **Fixed** |
| M2 | `CallSession` takeover/accept/resume have no state-machine guard (`acceptTakeover` succeeds with no prior request) and no synchronization on the shared `ConcurrentHashMap<String, CallSession>` — concurrent supervisors race with silent last-write-wins. | `CallSession.java:600-629`, `BankingVoiceAgentService.java:95` | **Fixed** |
| M3 | Simulation batch runs the entire batch — including every LLM-backed turn — inside one long-lived transaction, holding a JDBC connection for the whole duration. Connection-pool exhaustion risk under concurrent runs. | `SimulationService.java:100-144` | **Fixed** (as a side effect of the H4 fix) |
| M4 | `FlowGraphToolNodeExecutor.successorOf` ignores `FlowEdge.when()` and always takes the first outgoing edge regardless of the tool's actual result status — `FlowGraphInterpreter` resolves this correctly elsewhere, this executor doesn't. Breaks any tool node built with conditional branching. | `FlowGraphToolNodeExecutor.java:203-208` | **Fixed** |
| M5 | `WhatsAppDelivery.receipt()` allows status to regress (e.g. DELIVERED → an earlier state) on a replayed/out-of-order webhook — `SmsDelivery.receipt()`, added in the same PR pair, correctly guards against this. Inconsistent discipline between two ledgers built together. | `WhatsAppDelivery.java:42` vs `SmsDelivery.java:40-44` | **Fixed** |
| M6 | The new direct SMS send path (`SmsDeliveryService`) never checks `TenantDltRegistrationService` before sending — a tenant with no completed DLT registration can still attempt an India SMS through this newer, more direct path, unlike the compliance-gate convention `TenantDltRegistrationController` establishes elsewhere. | `SmsDeliveryService.java:16-21` | **Fixed** |
| M7 | Zendesk requester payload sends `phone` with no `email` — Zendesk's standard ticket-requester path typically expects `name`+`email`; phone-only requester creation generally needs Talk/Text channel provisioning. Unverified against a live/sandbox Zendesk instance. | `ZendeskCrmClient.java:40-42` | **Fixed (2026-08-29)** — see note below |
| M8 | `authenticated-theme.css` (loaded last, equal specificity) redefines `--product-amber`/`--product-coral`/`--product-danger` to `var(--product-text)` on every authenticated page — collapsing warning/danger/error UI states to plain text color app-wide. May be intentional ("monochrome except signal") but silently defeats the distinct-palette system `b15ba87` built one commit earlier. **Needs an explicit decision, not a silent fix.** | `authenticated-theme.css:68-70` | **Open — needs your call** |
| M9 | Three parallel CSS token systems now coexist for the same pages (`product-shell.css`, `workspace-shell.css`, `authenticated-theme.css`), each defining different hex values for same-named tokens, resolved only by `<link>` order. Design-system fragmentation risk, not a bug today. | `workspace-shell.css:9-87`, `authenticated-theme.css:9-100` | **Open — needs your call** |
| M10 | Scope creep: the commit titled "Add SMS provider delivery results and call metadata fields" also introduces an entire call-queue subsystem, a supervisor-control subsystem, and a generic SMS workflow engine — none of which are "call metadata." Each looks individually reasonable on inspection, but this is worth flagging for review-scoping discipline going forward. | `67305b1` (multiple files) | **Acknowledged** — retrospective commit-hygiene note, not a bug; no code change applies |

**M1** — New `InMemoryRateLimiter` (a per-key sliding window, the first piece of
rate-limiting infrastructure in this codebase — explicitly scoped to close
this specific gap, not built as a general distributed rate limiter; a
multi-instance deployment would need a shared store instead, noted as a real
follow-up) gates `VibeFlowStudioController.generate` per tenant, on by
default (`agent.vibe-studio.rate-limit.max-per-hour`, default 20 — generous
enough not to bite a normal authoring session). Rejects with 429 and records
`bank_voice_agent_rate_limit_rejected_total`. New tests: exceeding the limit
within the window gets 429; a second tenant's budget is unaffected by the
first tenant's limit.

**M2** — `requestTakeover`/`transferToHuman`/`acceptTakeover`/`resumeAi` are
now `synchronized` and each checks the session's current `OperatorState`
before mutating it via a new `requireOperatorState` guard, throwing a new
`CallSessionOperatorStateException` (409, mapped in `ApiExceptionHandler`
the same way `AgentVersionPromotionException` already is) on an invalid
transition. New tests: accepting a takeover that was never requested is
rejected; resuming AI without a prior human takeover is rejected; a second
concurrent takeover request while one is already in progress is rejected
without disturbing the first operator's request; accepting a
customer-initiated transfer (not just an operator-initiated takeover) still
works.

**M3** — No separate fix needed: `runBatch` losing its `@Transactional`
annotation in the H4 fix (PR #67) means no method in this class now holds a
transaction across an LLM/tool call — every write is a short, independent
`REQUIRES_NEW` transaction via `SimulationRunPersistence`. Confirmed by
inspection (`grep '@Transactional' SimulationService.java` — `runBatch`
itself carries none) rather than a new fix.

**M4** — `FlowGraphToolNodeExecutor.run` now resolves edges the same way
`FlowGraphInterpreter.run` does — `edgeFor`/`unconditionalEdgeFrom` mirroring
that class's own private methods exactly, with matching per-status semantics
for COMPLETED/HANDED_OFF/REJECTED/NEEDS_*. New tests: a completed tool
follows the edge conditioned on COMPLETED rather than whichever edge was
declared first; a denied tool follows a REJECTED-conditioned edge when one
exists.

**M5** — `WhatsAppDelivery.receipt` now guards against regressing a terminal
DELIVERED status, identical to `SmsDelivery.receipt`. New tests:
a late out-of-order webhook can't undo DELIVERED; a normal pre-delivery
status update still works.

**M6** — `SmsDeliveryService` now takes `TenantMarketProfileProvider` and
`TenantDltRegistrationRepository`; a message is blocked
(`dlt_registration_not_active`) before any send attempt unless the tenant is
`GLOBAL`-market (DLT doesn't apply) or has an `ACTIVE` DLT registration — the
same terminal status `OnboardingService` already uses for the "register for
DLT" checklist step. New tests (`SmsDeliveryServiceTest`, previously
nonexistent for this service): no registration → blocked; an in-progress
(non-ACTIVE) registration → blocked; an ACTIVE registration → sends
normally; a GLOBAL-market tenant bypasses the gate entirely without even
querying the registration repository.

**M7 — fixed (2026-08-29).** Read Zendesk's own developer docs
(developer.zendesk.com) directly rather than continuing to guess. Two real
findings: the ticket-creation `requester` object's documented shape really is
`{name, email}` — `phone` was never a valid field there, confirming the
original suspicion — and `POST /api/v2/users/create_or_update` (Zendesk's own
upsert endpoint) matches an existing user "by e-mail address or external ID"
only, with no phone-based match at all. Fix: `ZendeskCrmClient` now upserts
the requester via `create_or_update` keyed on `external_id` set to the
customer's phone number (the same "no native phone match, key off a
platform-owned field" shape `SalesforceCrmClient` already uses via a custom
External ID field), then creates the ticket referencing that requester's real
id via `requester_id` — a confirmed, documented, optional integer ticket
field — instead of the ambiguous inline object. `ZendeskCrmClientTest`
rewritten for the two-call flow. Still not verified against a live/sandbox
Zendesk instance (none available in this environment) — built and tested
against Zendesk's documented contract, the same rigor applied to the
LeadSquared activity-logging gap closed the same way.

**M8/M9 — deliberately not touched.** Both are visual/design-system
questions the original finding itself flagged as needing a decision, not a
silent code change: is the authenticated-page color collapse in
`authenticated-theme.css` intentional ("monochrome except signal") or a bug
that should be reverted, and should the three parallel CSS token systems be
consolidated (a real, regression-risk-bearing refactor across many pages)?
Picking a side on either unilaterally risks undoing a deliberate design
choice or, in the other direction, leaving a real accessibility regression
(warning/danger states reading as plain text) in place. Flagged for your
call — happy to implement either direction once decided.

---

## LOW

> **Status (2026-08-26): all 7 LOW findings closed** — L1-L4 and L6 with real
> fixes/tests, L5 with a javadoc-only fix, L7 confirmed as needing no change.
> Details below.

- **L1 — Fixed.** `TelephonyStreamLifecycleService.transition` has no handling for a `DataIntegrityViolationException` on the unique-constraint race when two concurrent callbacks both see "no existing row" for a brand-new stream. Untested. (`TelephonyStreamLifecycleService.java:159-166`)
  `started`/`stopped`/`failed`/`callback` now go through a new `retrying(...)` wrapper that catches `DataIntegrityViolationException` and retries the whole operation exactly once. Critically, both the original attempt and the retry go through a self-injected `ObjectProvider<TelephonyStreamLifecycleService>` (the Spring proxy), not `this` — the renamed-and-now-`public` `applyTransition` (formerly private `transition`) stays `@Transactional`, so each attempt gets its own genuinely fresh transaction and persistence context rather than retrying inside a possibly flush-corrupted one. New test: a race that loses on the first insert retries once and folds onto the winner's row.
- **L2 — Fixed (coverage only; no wiring added).** `providerCallback()` (the "trust the stream, not a client-supplied tenant id" defense) is dead code — nothing wires an inbound webhook controller into it yet. Fine as scaffolding, but zero coverage today. (`TelephonyStreamLifecycleService.java:90-99`)
  Added tests proving it resolves the real tenant from the known stream (not a client-supplied one) and fails clearly for an unknown stream rather than guessing. Still not wired into any controller — that's separate, real feature work (an actual inbound Plivo/Twilio raw-stream webhook), not attempted here.
- **L3 — Fixed.** `applyCallback`'s boolean return value is unused by its only caller — not a bug, but a footgun for a future caller who assumes it's authoritative.
  `applyTransition` now actually consults it (`applied && previous != status-after`) rather than deriving "did this change" purely from a separate before/after comparison. The two facts aren't quite the same thing (a rejected callback can never have changed status, so today this is logically redundant) but consulting both is what makes the return value meaningful for whoever reads this code next, and protects against `applyCallback`'s own blocked-cases logic changing later without this call site's assumption being revisited. New tests: a rejected callback on a terminal stream doesn't publish; an idempotent same-status resend updates metadata but doesn't publish either.
- **L4 — Fixed.** No test coverage for `OpenAiVibeFlowGenerator.parse()`'s malformed/adversarial-output branches (non-textual content, unparseable JSON, out-of-allowlist workflow key). The code itself fails closed correctly; the gap is coverage, not behavior.
  New `OpenAiVibeFlowGeneratorTest` (this class had zero tests of any kind before, not just for the failure branches) — 8 cases against a real local `HttpServer`: happy path, non-200 status, non-textual content, unparseable inner JSON, malformed envelope, out-of-allowlist workflow key, blank API key, and title/summary/safety-notes bounding. All pass against the existing implementation unchanged — confirms the fail-closed behavior was already correct, exactly as the finding said.
- **L5 — Fixed (javadoc only).** CRM abstraction naming drift: `CrmProvider`/`CrmSyncPort` now cover Zendesk/Freshdesk support-desk ticketing under an interface and Javadoc that still describes only "CRM." Docs already say "CRM and support desks" — code identifiers haven't caught up.
  Updated both classes' javadoc to name support-desk ticketing explicitly and cross-reference each other. No rename of the interface/enum itself — that's a larger, separately-worth-doing refactor (tracked, not done here) once more support-desk providers exist to justify it.
- **L6 — Investigated, documented, no code change.** `ConversationController` has no `@PreAuthorize` at all, unlike `BillingController`. Plausibly intentional (read/write meant for `SUPPORT_AGENT`), matching `AgentController`'s own unguarded-at-class-level pattern — flagged for a consistency check, not a clear bug.
  Confirmed intentional: this matches `AgentController`'s own established split (open to any authenticated tenant member for authoring/operating work, `@PreAuthorize` only on the one genuinely tenant-admin-tier action). Conversation session/message read-write is operational work, not tenant administration — nothing in this controller rises to the bar that would warrant gating it. Added a class-level javadoc note explaining this explicitly so it isn't re-flagged as an oversight.
- **L7 — No change needed.** Hardcoded `#07090b` in `setup-shell.css`/`operate.css` for text-on-signal-button — confirmed consistent with a pre-existing pattern already in `product-shell.css`, not a new regression.

---

## What's genuinely solid (read this before assuming the worst)

- **Tenant isolation holds almost everywhere.** Every repository method across billing, CRM, custom tools, Vibe Studio, campaign progress, and telephony credentials consistently scopes by tenant. The three gaps above (C1, C2, H2) are the exceptions, not the pattern.
- **SSRF protection for custom tools is real, not documented-only** — enforced both at registration (`PrivateAddressGuard`) and at every actual invocation (`WebhookToolInvoker`), scheme-restricted, redirects refused. DNS-rebinding gap is explicitly acknowledged in comments rather than hidden.
- **Tool governance metadata is actually enforced at runtime**, not just descriptive — `authLevel`/`idempotency`/`confirmationRequired` all route through `ToolAuthorizationService` before invocation; `NON_IDEMPOTENT` tools are hard-capped to one attempt.
- **Vibe Agent Studio's LLM containment is well-designed**: the model can only select from a server-constructed workflow allow-list, its narrative text (title/summary/safety notes) is cosmetic-only and never gates anything, the graph is independently re-validated at apply time (catching registry drift between generation and review), and apply/reject use pessimistic locking — genuinely race-safe.
- **Billing math is careful**: paise as `long`, `BigDecimal` with explicit clamping for quota math, invoice amounts deliberately never derived from usage-quantity math to avoid drift.
- **SSO session derivation is server-side and assertion-bound** — tenant identity comes from `TenantApiKeyPrincipal`/OAuth2/SAML registration IDs populated by Spring Security's own verified machinery, never a client-supplied field, with real cross-tenant-403 tests added alongside the change.
- **Credential handling is consistently clean** across every new provider (Plivo, Zendesk, Freshdesk, WhatsApp, SMS) — never logged, never re-shown, encrypted at rest, matching the established Twilio/Exotel/Zoho/HubSpot pattern exactly.
- **No committed secrets** were found anywhere across all seven reviews (one hit, `workspace-demo.js`'s `hl_preview_only_...`, is a clearly-labeled mock).
- **Every commit went through a PR merge** — no direct-to-main bypass of review, despite the branch-naming pattern looking that way at first glance.

---

## Recommended order of work

1. ~~**C1, C2, H2** — the three authorization gaps.~~ **Done** — PR #65.
2. ~~**C3, H1, H3** — the three "feature is silently broken/insecure for a subset of users" bugs (Twilio WhatsApp buttons/lists, unauthenticated delivery webhooks, Freshdesk payload).~~ **Done.**
3. ~~**H4** — the simulation durability fix.~~ **Done.**
4. ~~**H5, H6** — the audit-trail identity fixes.~~ **Done.**
5. ~~**M1–M7, M10**~~ **Done.** M8/M9 remain open — need your product/design call before any code change (see the MEDIUM section for the specific question).
6. ~~**L1–L7**~~ **Done.**

Nothing left to do in this document except M8/M9.

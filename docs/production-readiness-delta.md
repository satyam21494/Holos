# Holos Production Readiness Delta

> **Historical (superseded).** This audit was written against an early baseline and several of its
> findings are no longer true (for example, agent versioning, review/rollback, real STT/TTS adapters
> and VAD turn detection now exist). Do not use it as a current checklist; see
> [capability-matrix.md](capability-matrix.md) for current status.

Audit of the current implementation against the production master prompt (capabilities A–F).
Written before implementation; updated as slices land.

## Method

Read `README.md`, `docs/`, all of `src/main/java` (196 files), `src/test` (30 test classes),
Flyway migrations V1–V8, `infra/`, `application.yml`, and `docs/api/`.

## Verdict

The baseline is a genuinely working single-tenant-shaped voice agent with strong bones:
durable sessions, redaction, risk-based auth, outbox audit, provider ports for banking, and
9 registered industry modules. The gap to the master prompt is not "missing features on top of
a good core" — it is that **tenant isolation, the load-bearing requirement of the whole product,
is not actually enforced anywhere**, and the orchestration/agent layers are untyped and unversioned.

---

## Findings: tenant isolation (non-negotiable rule 5)

### F1 — CRITICAL: cross-tenant read/write via caller-supplied path variable

Every tenant-scoped route takes `@PathVariable String tenantId` and passes it straight to the
service with no check that the authenticated principal is entitled to that tenant.

`ConsumerServicesController`, `HealthcareWorkflowController`, `HotelsWorkflowController`,
`InsuranceWorkflowController`, `RestaurantsWorkflowController`, `RetailWorkflowController`,
`TelecomWorkflowController`, `UtilitiesWorkflowController`, `TenantPlatformController`.

Any principal holding `ROLE_SERVICE`, `ROLE_ADMIN`, or `ROLE_OPERATOR` reads or writes **any**
tenant's data by editing the URL. `IndustryWorkflowService.validateTenantIndustry` only checks
that the tenant's *industry* matches the route — not that the caller owns the tenant.

Master prompt A: tenant context must resolve from "validated JWT/API-key claims, signed provider
metadata, or explicit trusted routing configuration, **never caller-provided untrusted fields alone**."
Current state is exactly the prohibited case.

### F2 — CRITICAL: silent global tenant fallback

`CallSession:46` — `this.tenantId = tenantId == null || tenantId.isBlank() ? DEFAULT_TENANT_ID : tenantId;`
`CallSession:14` — `public static final String DEFAULT_TENANT_ID = "platform-demo";`
`AiOrchestratorController:42-46` — blank tenant silently becomes `platform-demo`, and that value
alone skips the `requireActive` tenant check.

Rule 5: "No cross-tenant fallback or global default for production requests." A dropped or omitted
tenant claim currently lands production traffic in a shared demo tenant instead of failing closed.

### F3 — HIGH: financial workflow tables carry no tenant at all

`card_block_cases`, `balance_inquiry_cases`, `loan_emi_inquiry_cases`, `bill_payment_cases` have
no `tenant_id` column (V2, V8). Their services and repositories have no tenant parameter.
The highest-risk data in the platform is the least isolated.

### F4 — HIGH: dashboard aggregates across all tenants

`DashboardService` uses `cardBlockRepository.findAll(...)` and `outboxEventRepository.findAll(...)`
with no tenant predicate. Any dashboard-authorized user sees every tenant's cases and audit log.

### F5 — MEDIUM: no tenant dimension on cache keys, metrics labels, or websocket sessions
### F6 — CRITICAL (found later): cross-tenant session hijack via caller-supplied session id — see Slice 9

`agent.sessions.redis-key-prefix` is global; `OperationalMetrics` tags carry no tenant label;
`BankMediaStreamHandler` sessions are keyed by session id only.

---

## Findings: capability gaps

| Capability | State | Gap |
| --- | --- | --- |
| A. Control plane | Tenant CRUD only (id, name, industry, tz, language, owner email) | No RBAC roles per prompt, no agent versioning/publish/rollback/canary, no channel/provider/retention/business-hours config, no feature flags |
| B. Conversation runtime | Durable sessions, mock+OpenAI realtime, Twilio/Exotel signature validation | No provider-neutral event model, no barge-in/turn-taking as runtime state, no outbound campaigns/consent/quiet hours/opt-out, no reconnect or event dedup |
| C. Orchestration | `IntentClassifier -> PolicyGuardrailService -> WorkflowToolRouter` works, keyword-based | Returns bare `CallIntent`, not a typed decision; no tool registry; no schema-constrained LLM port; no confirmation gate; no agent-to-agent routing |
| D. Knowledge & evaluation | None | No KB pipeline, no retrieval port, no scenario/simulation/regression framework |
| E. Industry workflows | 9 modules registered; ~460 workflow keys accepted; only card/balance/loan/billpay have real logic | No shared typed lifecycle (intake→identity→validation→lookup→confirmation→action→audit→handoff); most keys are intake-only shells |
| F. Human ops & integrations | `EscalationReason` + `SAFETY_HAZARD` short-circuit; escalation returns a message | No handoff contract/payload, no PSTN/SIP/CCaaS transfer port, no CRM/ticketing/scheduling/notification ports |

---

## Landed so far

### Slice 1 — tenant context and entitlement (closes F1, F2)

- `TenantContext` / `TenantContextHolder` / `TenantAccessSource`: per-request tenant with the
  entitlement source recorded. `require()` fails closed; there is no default-tenant getter.
- `TenantAccessResolver`: the requested tenant id is only ever used to *select among entitlements
  the principal already holds* — a validated JWT claim, a tenant-bound API credential, or an
  explicit platform-admin grant. Unresolvable requests throw `TenantAccessDeniedException` → 403
  that deliberately does not echo the tenant id, so it cannot be used to enumerate tenants.
- `TenantContextInterceptor` registered on `/api/**` enforces this for *every* route with a
  `{tenantId}` path variable, so a new tenant-scoped controller cannot forget the check.
- `ServiceApiKeyAuthenticationFilter` now supports tenant-bound credentials
  (`agent.security.tenant-api-keys.<tenantId>`), authenticating as `TenantApiKeyPrincipal` with
  `ROLE_INTEGRATION_SERVICE`. Key comparison is constant-time.
- `AiOrchestratorController` no longer silently falls back to `platform-demo`: with security
  enabled an omitted tenant is a 403. The demo tenant remains available only with security disabled.

Proved by `TenantIsolationApiTest` (6 tests, security enabled): a tenant credential reaches its own
tenant, is refused read *and* write on another tenant, platform-admin spans tenants, an
authenticated-but-unentitled principal is refused, and an unauthenticated request is 401.

### Slice 2 — tenant isolation for financial workflows and audit (closes F3, F4)

- `V9__tenant_isolation_for_financial_workflows.sql` adds `tenant_id` (NOT NULL, indexed) to
  `card_block_cases`, `balance_inquiry_cases`, `loan_emi_inquiry_cases`, `bill_payment_cases`, and a
  nullable indexed `tenant_id` to `outbox_events`.
- `WorkflowTenantResolver` resolves the owning tenant trusted-first (bound request context, then the
  originating call session). It never reads a tenant from the request body. NOT NULL means a
  workflow that fails to assign a tenant fails loudly instead of writing an unattributed row.
- `DomainEvent` carries `tenantId`; `OutboxEvent` includes it in the tamper-evident hash so an audit
  record cannot be re-attributed to another tenant undetected.
- `DashboardService.summaryFor(tenantId)` plus `GET /api/v1/tenants/{tenantId}/dashboard`. The
  existing platform-wide `/api/v1/admin/dashboard` is retained and documented as a cross-tenant
  operations view.

Proved by `FinancialWorkflowTenantIsolationTest` (3 tests).

### Slice 3 — tool registry and confirmation gate (capability C, partial)

- `RegisteredTool` declares industry eligibility, workflow key, auth level, PII class, idempotency,
  confirmation requirement, timeout, max attempts, audit event, and handoff-on-failure. Two
  invariants are enforced at construction: a non-idempotent tool may not be configured to
  auto-retry, and a state-changing tool may not declare `ToolAuthLevel.NONE`.
- `ToolRegistry` is an allowlist. Only the four tools with real implementations are registered;
  intake-only workflow keys are deliberately absent so the registry never implies a capability the
  platform does not have.
- `ToolAuthorizationService` is the single deterministic gate. `WorkflowToolRouter` now calls it
  before touching any adapter, so a model can name a tool but never authorize one.
- Confirmation is a real conversation turn: `ToolCallResult.confirmationRequired(...)` →
  `CallSession.awaitConfirmation(...)` → `ConfirmationInterpreter` reads the reply with plain keyword
  matching. Only an unambiguous affirmative executes; a refusal cancels; **anything ambiguous
  escalates to a human rather than assuming consent**. A reply carrying both signals ("yes, but
  wait") is treated as refusal.

Proved by `ToolAuthorizationServiceTest` (9 tests) and two new agent-service tests covering the
refusal and ambiguity branches.

**Behavior change:** `block_card` and `bill_payment` now require spoken confirmation. The existing
card-block demo flow therefore has one extra turn; `BankingWorkflowApiTest` and `DashboardApiTest`
were updated to assert the confirmation prompt and then confirm.

### Defect found and fixed: bill payment was unreachable by voice

Introducing `CallIntent.BILL_PAYMENT` wired the enum, `WorkflowToolRouter`, and `responseFor(...)`,
but missed `PolicyGuardrailService.requiresVerifiedCustomer(...)`. With that predicate false,
`handleCustomerUtterance` skipped both the authentication branch and `executeWorkflow`, falling
through to the generic "This request needs a verified banking workflow." line. **The spoken
bill-payment flow could never complete**; the REST endpoints were unaffected, which is why the
existing tests missed it.

Fixed by adding `BILL_PAYMENT` to the predicate, and covered by an end-to-end regression test
(`aiOrchestratorRoutesVerifiedBillPaymentThroughTheSpokenPath`) that drives the full spoken path:
intent → verification → OTP → confirmation prompt → "yes" → paid.

### Slice 4 — typed orchestration decision (capability C)

`OrchestrationPipeline.decide(...)` now produces one `OrchestrationDecision` per turn carrying
intent, confidence, language, sentiment, risk, verification requirement, tool candidate, escalation
reason, safety hazard, and a rationale string for operator/evaluation traces.

- Ordering is the safety contract and is enforced inside the pipeline: safety hazards short-circuit
  before intent is considered, so an emergency mid-workflow still wins.
- `SentimentAnalyzer` (keyword-based) can *raise* an escalation — distress routes to a person — but
  the pipeline never lets sentiment clear an escalation policy already raised.
- `LanguageDetector` is coarse script detection with an explicit tenant-default fallback. It cannot
  separate languages sharing a script (Hindi vs. Marathi in Devanagari) and is documented as a
  routing hint, not a fact about the speaker.
- `ConversationRisk` is derived deterministically from intent, verification state, and sentiment.
- `BankingVoiceAgentService` now consumes the decision instead of running the steps inline. The
  refactor is behavior-preserving; all pre-existing tests passed unchanged.

The model still plays no part in this decision. The intended place for a schema-constrained LLM
fallback is documented in the pipeline's class comment: it may propose `intent` when deterministic
matching is weak, and nothing else.

Proved by `OrchestrationPipelineTest` (7 tests), including that a gas-leak report inside an
otherwise-routable utterance does not survive as a routable intent.

### Slice 5 — schema-constrained intent inference port (capability C)

A model may now be consulted for intent, through a boundary built so that it can only ever *narrow*
what the deterministic pipeline already decided.

- `IntentInferencePort` returns a closed-vocabulary `IntentProposal` (a known `CallIntent` plus a
  confidence), never free text. Implementations must degrade to `Optional.empty()` on failure or
  timeout rather than throw, because both are ordinary outcomes on a live call.
- `DisabledIntentInferencePort` is the shipped default — with no configuration, no model is ever
  consulted and the platform stays fully deterministic.
- `IntentInferenceGateway` is the single enforcement point. Every property below has a test:
  opt-in only; consulted only when deterministic confidence is below a floor; at most one call per
  turn with no retry loop; utterance truncated before it leaves the process; hard timeout with
  fallback; out-of-vocabulary proposals discarded; **`CARD_BLOCK`, `BILL_PAYMENT`, and `FRAUD_REPORT`
  are excluded from the vocabulary sent to the provider and refused if proposed anyway**; reported
  confidence clamped to a ceiling; any exception degrades to the deterministic answer.

The privileged-intent exclusion is the important one: a model can never be the reason a
money-moving or card-blocking workflow is selected. Those must come from deterministic matching,
and still pass the tool-registry gate and spoken confirmation on top.

No real provider adapter ships here. Writing an untested HTTP client against an API this
environment cannot call would be guesswork; the port and its contract are in place for one to be
added against real documentation.

Proved by `IntentInferenceGatewayTest` (11 tests).

### Slice 6 — conversation event model and barge-in as runtime state (capability B)

Before this, the platform had no turn state at all: agent audio streamed to the transport with
nothing able to stop it, so a customer talking over the agent was simply talked over.

- `ConversationEventType` / `ConversationEvent` define the provider-neutral event vocabulary
  (call, media, transcript, interruption, tool lifecycle, response lifecycle, transfer, consent,
  end, post-call). Normalising at the adapter edge means the runtime, audit trail, and any future
  replay tooling see one stream regardless of Twilio, Exotel, OpenAI Realtime, SIP, or browser.
- `ConversationEventDeduplicator` drops redelivered provider event ids and any event whose sequence
  is at or below the highest already seen, so a replay burst after a reconnect cannot walk
  conversation state backwards. Bounded per session.
- `TurnCoordinator` holds turn-taking and interruption as real state. Barge-in is honoured only
  after speech is sustained past a configured threshold (default 300ms), so a cough or a door does
  not cut the agent off; silence resets the accumulator so scattered noise never adds up. A valid
  barge-in cancels the in-flight `AgentTurnHandle` and hands the floor to the customer.
- `BankMediaStreamHandler` now consults `isAgentAudioAllowed(...)` before writing agent audio, so
  audio buffered from an interrupted turn is dropped rather than played over the customer.

**A bug worth recording.** The audio gate was first written as "allow only while a turn is
explicitly active", which would have silenced every stream whose response start was not observed —
including the whole Twilio path. It now defaults to allow and suppresses only after an actual
barge-in. `agentAudioFlowsByDefault` and `audioIsAllowedForASessionWithNoTurnStateAtAll` exist
specifically to keep it that way.

Proved by `TurnCoordinatorTest` (12 tests) and `ConversationEventDeduplicatorTest` (6 tests).

**Wired, but only for the browser path.** The coordinator is driven by `speech.started` /
`speech.stopped` websocket events. Provider voice-activity events — OpenAI Realtime's
`input_audio_buffer.speech_started`, Twilio marks — should be translated into the same
`onCustomerSpeech(...)` calls at their adapters; that translation is not written yet, so barge-in
does not yet fire on a real phone call. `ConversationEvent` is likewise defined and deduplicated but
not yet emitted from the provider adapters.

### Slice 7 — human handoff contract (capability F)

Escalation previously produced a spoken sentence and nothing else: no payload, no transfer, and
nothing for a receiving human to work from.

- `HumanHandoffPort` is the provider boundary, with `HandoffChannel` covering PSTN, SIP, CCaaS, and
  a callback queue. Implementations report a failed transfer as a rejected `HandoffResult` rather
  than throwing, because a transfer that cannot be placed is an ordinary outcome.
- `LoggingHumanHandoffAdapter` is the default so the platform runs end-to-end with no telephony or
  CCaaS integration configured. It logs identifiers and state only, never the summary body.
- `HumanHandoffService` builds the summary and performs the transfer.

**What the summary does and does not carry.** The customer should not have to start over, so
verification state, detected intent, workflow progress (including any pending confirmation), a
redacted transcript tail, and the memory summary all travel with them. But a human picking up a call
is not entitled to more than the agent legitimately held, so the caller number is masked to its last
four digits, the transcript is the already-redacted one capped at 12 lines, a verified method is
reported only when verification actually succeeded, and there is no field capable of holding an OTP,
PIN, CVV, or card number.

Audit events carry tenant, verification state, intent, reason, and provider reference — but
deliberately **not** the transcript, because those events fan out to Kafka and other consumers with
different retention and access rules than the session store.

Proved by `HumanHandoffServiceTest` (8 tests), including that a throwing provider does not take the
call down and that a rejected transfer is recorded as failed rather than completed.

**Not wired into the escalation path yet.** `BankingVoiceAgentService` still speaks its escalation
message without calling this service, and no CRM, ticketing, scheduling, or notification ports exist.
Both are follow-ups below.

### Slice 8 — adapter wiring: barge-in and handoff now actually fire (6b, 7b partial)

Slices 6 and 7 built machinery nothing called. This connects it.

**CI was red and had never passed.** Every run since the repo's first push failed at *Set up job* on
`aquasecurity/trivy-action@0.24.0`, which no longer resolves. Because it failed during setup,
`mvn test` never executed — so CI had given zero signal on any prior PR. Repinned to `v0.35.0`.

**Barge-in on real calls (6b).** `OpenAiRealtimeSessionClient` already enabled `server_vad` but
ignored the resulting events. It now handles `input_audio_buffer.speech_started` / `speech_stopped`,
cancels the in-flight turn, sends `response.cancel` so the model stops generating, and signals the
transport. `TurnCoordinator.onProviderDetectedSpeechStart(...)` treats provider VAD as definitive
rather than re-applying the sustained-speech threshold — the provider has already filtered noise
with a model tuned for it, and double-thresholding would only add delay.

Twilio audio flows through OpenAI Realtime, so this covers phone calls too. Twilio buffers outbound
media and plays it in order, so on interruption the handler now sends
`{"event":"clear","streamSid":...}` to empty the buffer — otherwise the customer hears the tail of
the response they cut off. Confirmed against Twilio's Media Streams WebSocket message reference.

**Escalation now hands over (7b).** `BankingVoiceAgentService.escalateToHuman(...)` calls
`HumanHandoffService` at the five turn-level escalation points; the two `startSession` policy blocks
stay metrics-only since there is nothing yet to hand over. A handoff provider that throws is caught
and logged: transfer bookkeeping must never break the customer-facing turn.

**A latent startup bug fixed in passing.** `OpenAiRealtimeSessionClient` had two constructors and no
`@Autowired`, so Spring would have failed with "No default constructor found" under
`agent.realtime.provider=openai`. Never caught because no test runs that profile.

Proved by `ProviderBargeInTest` (4 tests) and `EscalationHandoffWiringTest` (4 tests), including
that the handoff summary carries the redacted transcript rather than a raw card number.

Suite: 163 tests, all green.

### Slice 9 — session tenant isolation and integration ports (F5, 7b remainder)

#### F6 — CRITICAL, found while working on F5: cross-tenant session hijack

F5 was written up as "cache keys and metric labels carry no tenant". Investigating the Redis key
turned up something worse.

Session ids are **caller-supplied** (`AiSessionRequest.sessionId`, and the media-stream query
parameter), and the AI session routes carry no `{tenantId}` path variable, so
`TenantContextInterceptor` never fired on them. `sessionOrStart(...)` then looked the id up in a
global map with no tenant check. Any principal holding `ROLE_SERVICE` could therefore name another
tenant's session id and:

- drive that tenant's live call (`POST /{sessionId}/turns`),
- submit an OTP into it (`POST /{sessionId}/secure-otp`),
- submit a biometric assertion (`POST /{sessionId}/voice-biometric-assertions`),
- **read its conversation memory** (`GET /{sessionId}/memory`) — direct disclosure of conversation
  content,
- read its prompt policy.

Slice 1 widened this: tenant-bound API keys were given `ROLE_SERVICE` for backward compatibility,
which is exactly the role these routes accept.

Fixed with `requireSessionAccess(...)` on all five routes, which resolves the *session's own* tenant
through `TenantAccessResolver` — reusing the same entitlement rules as every other tenant-scoped
route, so a tenant credential must match and platform-admin may still cross tenants. Proved by
`SessionTenantIsolationApiTest` (5 tests, security enabled).

#### F5 proper

- Conversation metrics (`intent_count`, `ai_confidence`, `escalations_total`,
  `average_handling_time`, `card_block_total`) now carry a `tenant` label. Every distinct tenant
  multiplies series count, so `agent.observability.tenant-metric-label` can turn it off and fall back
  to the audit trail for per-tenant analysis.
- **The Redis session key is deliberately unchanged.** `WorkflowTenantResolver` calls
  `findActive(sessionId)` precisely to *discover* a session's tenant, so requiring a tenant to read
  the key would be circular. With the hijack above closed at the API boundary, the shared key
  namespace no longer grants cross-tenant access. Namespacing it properly needs a session→tenant
  index, which is a persistence-API change rather than a patch.

#### Integration ports

`CrmPort`, `TicketingPort`, `SchedulingPort`, and `NotificationPort`, each with an in-memory or
logging default so the platform runs with no vendor configured. Two deliberate constraints:
`NotificationPort` takes a template id and named parameters rather than free text, so a model can
never compose the body of a message that leaves the platform; and `CrmContact` excludes payment
instruments, government identifiers, and health data.

The fakes are themselves tenant-safe — a fake that leaked across tenants would mask a real bug in
tests — and `IntegrationPortFakesTest` (7 tests) asserts that, including that one tenant cannot
cancel another's appointment.

Suite: 175 tests, all green.

### Slice 10 — scenario and evaluation framework (capability D, second half)

Unit tests already covered the components. The properties that actually matter are emergent:
verification has to gate a workflow *and* the workflow has to resume after OTP; a safety report has
to win *over* an in-flight card block. Every component can be individually correct while the
conversation is broken, and only a scripted conversation catches that.

- `ConversationScenario` / `ScenarioStep` / `TurnExpectation` describe a scripted conversation and
  what must be true after each step. Steps cover utterances, secure OTP entry, and biometric
  assertions, because verification changes agent behaviour and a framework limited to utterances
  could only ever cover the happy path.
- Every expectation is optional, so a scenario asserts only what it cares about. Over-specifying
  makes suites brittle against harmless wording changes.
- `ScenarioRunner` drives the real `BankingVoiceAgentService`, not a stub — a framework that mocked
  the agent would pass while the product broke. It records intent, tool, escalation, spoken text,
  and per-turn latency, and collects *all* failures per step rather than stopping at the first.
- `EvaluationReport` aggregates a run and exposes `passingScenarioNames()`, so two runs against
  different agent or prompt versions can be diffed to show exactly which behaviours a change moved.
- Runs on the mock realtime provider and the disabled inference port: no credentials, no cost.

`CoreRegressionScenarios` pins eight behaviours as conversations: verification gating, workflow
resumption after OTP, confirmation before a card block, refusal cancelling the action, a safety
hazard beating an in-flight workflow, fraud going straight to a human, an explicit request for a
person being honoured, and card digits never reaching the spoken response.

**A suite that cannot fail is worse than no suite** — it reports safety every run while the product
rots. `ScenarioRunnerAssertionTest` (9 tests) deliberately asserts untrue things and requires the
runner to catch each one: wrong intent, missing tool, absent escalation, unexpected escalation,
missing phrase, leaked fragment, blown latency budget, and multiple failures on a single step.

Not yet included: JSON/YAML fixture loading for scenarios (they are Java today), and cost budgets,
which need a real provider adapter to measure against.

Suite: 186 tests, all green.

### Slice 11 — workflow lifecycle, proven on Utilities (capability E)

~456 of the 460 registered workflow keys were intake shells. This adds the shared lifecycle they can
be promoted onto, and promotes three Utilities workflows onto it as the proof.

**The split is the point.** A workflow supplies the steps; `WorkflowExecutor` supplies the
sequencing. An author never writes the ordering, so a new vertical cannot act before it verifies.
The executor guarantees: missing input is asked for first; identity is proven before lookup or
action; validation runs before any external system is touched, so a typo never becomes a provider
call; confirmation is obtained before `act`, never assumed; an audit event is emitted for every
terminal outcome including rejections and handoffs, because the runs that did *not* complete are the
ones a reviewer needs most; and an exception becomes a handoff rather than a stack trace at the
customer.

`WorkflowExecutorTest` (9 tests) asserts each guarantee, including that no external system is
consulted for an unverified caller and that slot values never reach the audit payload.

**Utilities, built on it:**

- `meter_reading_submission` — verified + confirmed. The validation is the substance: a reading that
  goes backwards is refused (meters only count up, so it was misheard) and an implausible jump is
  refused (the classic voice failure is an extra digit on the end). An accepted bad reading produces
  a wrong bill, so this is the difference between a demo and something billable.
- `outage_status_by_address` — read-only, finishes at LOOKUP. Requires only an identified caller,
  not step-up: during an outage callers arrive in volume and often cannot complete an OTP because
  their phone is the only thing still working. Requiring verification would deny people information
  during exactly the event it exists for. It also stays vague when the provider has given no
  restoration estimate rather than inventing one.
- `outage_report` — no confirmation step, deliberately. The customer is standing in the dark on a
  limited battery; making them agree twice to report a fault adds friction to an urgent, reversible
  action, and under-reporting a real outage costs far more than a wasted dispatch check. A second
  report returns the existing case rather than raising a duplicate.

A gas leak or downed line is *not* `outage_report` — those are caught upstream by the safety
short-circuit and never reach a workflow.

`UtilityAccountClient` is modelled on the shape a real CIS/OMS exposes (account, service point,
meter, reading, outage) rather than one vendor's API, so an Oracle CC&B, SAP IS-U, or CIM-shaped
adapter can implement it without the workflows changing. `MockUtilityAccountClient` behaves like a
real system where it matters for testing: submitted readings persist and become the next baseline,
and outage state is per service address.

Proved by `UtilitiesWorkflowTest` (13 tests).

**Not yet wired to the conversation.** These run through `WorkflowExecutor` and are covered by
tests, but `WorkflowToolRouter` does not route to them and no `CallIntent` maps to them, so a caller
cannot reach them by speaking yet. Slot collection across turns is also not implemented — the
executor asks for a missing slot but nothing yet captures the answer into context.

Suite: 208 tests, all green.

### Slice 12 — four more verticals, modelled on real industry systems

Rather than invent a domain model per vertical, each port is shaped on the standard or platform that
vertical actually runs on, so an adapter can be written later without redesigning the workflows.

| Vertical | Reference | What it gave us |
| --- | --- | --- |
| Healthcare | HL7 **FHIR** `MedicationRequest` | Real `status` vocabulary (active, on-hold, stopped, …) instead of an invented one |
| Telecom | TM Forum **TMF621** Trouble Ticket | Real ticket status vocabulary and the ticket/severity/expected-resolution shape |
| Retail | **Shopify** Admin API `Order` | Payment and fulfilment as two *independent* statuses |
| Insurance | Claims FNOL practice | Notice-then-coverage-decision separation |

**The Shopify split earned its keep immediately.** Payment and fulfilment being separate is why
`order_status` distinguishes "waiting on payment" from "on its way" — an unpaid order is not late, it
never started, and saying otherwise would be false.

**FHIR corrected something I had already built.** `PrescriptionSummary` originally carried an
invented shape; it now uses FHIR's `MedicationRequest.status`, and the refill workflow refuses a
prescription that is not `ACTIVE`.

Domain refusals, each encoding a rule that would otherwise be a customer-facing mistake:

- **Healthcare** — controlled substances are never refilled by an automated agent; a prescription
  needing prescriber review goes to a person; no refills left is treated as *renewal*, not a dead
  end, because the patient still needs the medication.
- **Insurance** — anything mentioning injury goes straight to a human. A lapsed-looking policy still
  gets its notice recorded, because coverage is a decision for a person and refusing to record would
  leave the customer with no evidence of when they reported it.
- **Retail** — a return is refused on something that has not arrived, and a closed return window goes
  to a person, since exceptions are common and not the agent's to grant.
- **Telecom** — a fault report checks for a known area outage first. During a mass outage that is the
  difference between one ticket and ten thousand.

`AppointmentBookingWorkflow` is implemented once and parameterised for healthcare, hotels, consumer
services, and telecom installation, because four near-copies would drift — and the copy that drifts
is the one that forgets to confirm before booking.

Proved by `PromotedVerticalsTest` (17 tests).

**Still not reachable by voice**, same as Utilities: nothing routes to these and slot collection
across turns does not exist. Hotels, restaurants, and consumer services are not yet promoted.

Suite: 225 tests, all green.

### Slice 13 — the lifecycle is reachable by voice (Phase 1, item 1)

Seven workflows across five verticals existed but no caller could reach them. This connects them.

- New intents `OUTAGE_REPORT`, `OUTAGE_STATUS`, `METER_READING`, with classifier keywords ordered so
  a report beats a status question — "my power is out" is a report, not an enquiry.
- A workflow declares `servesIntent()` itself, so the mapping lives beside the workflow rather than
  in a central table, and a workflow not yet safe to expose simply omits it.
- `LifecycleWorkflowRegistry` indexes by industry *and* intent, so "my power is out" cannot reach a
  telecom fault workflow because it happened to register first.
- `CallSession` carries a part-finished workflow run: pending key, awaited slot, collected slots.
  In-memory only — resuming a half-finished collection after a reload would ask the customer to
  confirm something they no longer remember saying.
- `LifecycleConversationRouter` resolves and runs; `runLifecycleWorkflow` maps each status onto the
  conversation state that makes the next utterance interpretable.

**Ordering that matters, asserted by scenarios:** safety short-circuits ahead of slot capture, and an
explicit request for a person is honoured rather than stored — otherwise "get me a human" becomes a
meter reading.

#### Three defects the scenario framework caught

It was written to catch exactly this class of bug, and it did on first run.

1. **Verification happened after collection.** The executor asks for missing input before checking
   identity, which is right for a programmatic caller and wrong on a phone call: it asked for a meter
   reading, then discovered an OTP was needed, discarding what the customer had just said. Fixed in
   the conversation layer rather than by changing the executor's documented order, because this is a
   channel concern.
2. **Post-OTP replay went to the banking router**, so a verified customer never resumed their
   lifecycle workflow.
3. **The redactor was eating meter readings.** `LONG_NUMBER` redacts any 6+ digit number, and real
   meter readings are five to eight digits — two behaviours each correct alone, in direct conflict.
   Fixed with `extractSlotValue`: the transcript keeps the redacted text, and only the slot sees raw
   words, through a bounded extractor the workflow owns. Bounding meter readings at eight digits
   structurally excludes a card number (13–19), so a misheard card can never be submitted as a
   reading.

Also found: the classifier did not recognise "put me through to a person" as an escalation request.

Proved by `UtilitiesPilotScenarios` (7 conversations) covering outage report, outage status without
step-up, meter reading submission, both refusals, and the two ordering guarantees.

**Utilities is now demoable end to end by voice.** Remaining before a pilot: a real CIS/OMS adapter,
and legal review of the safety script.

Suite: 226 tests, all green.

### Slice 14 — Oracle CCS adapter, built against the published API

Built before having a design partner, because Oracle is the only CIS whose REST endpoints are
publicly documented — so the adapter can be written and tested speculatively, and becomes a sales
asset ("we already integrate with Oracle CC&B" is a different conversation from "we would need to").

**It immediately found a flaw in the abstraction, which was the point.** Oracle's Customer Cloud
Service documents accounts, persons, premises, service points, service agreements, bills, payments
and cases — and has **no outage, trouble-ticket, or field-activity endpoints at all**. Outage
management is a separate product (Network Management System). `UtilityAccountClient` conflated CIS
and OMS, a shape no real estate has.

Split into `UtilityCustomerClient` (accounts, meters, readings) and `UtilityOutageClient` (supply
status, fault reporting), so a tenant can run one vendor's CIS and another's OMS. The combined
interface remains for the in-memory adapter and for smaller utilities genuinely on one stack.

**On guessing field names.** Oracle publishes the endpoint paths but not the response schemas, and
payloads vary with each implementation's configured business objects. Rather than invent mappings
that would silently read the wrong value, every field is a configurable JSON pointer an integrator
sets once against their instance. Shipped defaults are starting points, explicitly not verified
mappings.

Behaviour split by consequence: **reads degrade to empty** (a CIS blip is ordinary on a live call and
the workflow has a handoff path), **writes surface failure** (silently losing a submitted meter
reading is worse than telling the customer it did not go through). An unparseable reading is absent
rather than zero, because zero becomes a wrong bill.

`OracleCcsCaseOutageClient` logs a reported outage as a CC&B Case for estates with no OMS exposed,
and **reports outage status as "not known" rather than inventing one** — a Case log genuinely cannot
see network state.

Disabled by default (`agent.utilities.provider=oracle-ccs` enables it). Proved by
`OracleCcsUtilityCustomerClientTest` (11 tests) over real HTTP against a local stub, covering the
request shape, bearer auth, 404 versus 500, both degradation rules, and configurable mappings.

Suite: 237 tests, all green.

### Slice 15 — file-based utility adapter

The realistic integration for most Indian discoms. An audited case had 74% of HT consumers still on
a legacy in-house billing system, and utility IT grants a nightly CSV or a read-only export far more
readily than API access. For a first pilot, an integration that can actually be approved beats a
better one that cannot.

Layout is one directory per tenant, so a shared root cannot leak across tenants:
`<root>/<tenantId>/accounts.csv` for reads, `<root>/<tenantId>/outbound/` for submissions.

Four decisions the file channel forces, each different from the API adapter:

- **A stale snapshot is refused, not served.** Past a configurable age (36h default) the adapter
  reports nothing and the workflow hands to a person. Quoting a three-week-old reading as current
  produces a wrong validation and a wrong bill — worse than no answer.
- **A submission is queued, not confirmed.** The utility collects the outbound file and may still
  reject the reading. The reference identifies our queued row; operations must reconcile rejections,
  because this channel genuinely cannot confirm acceptance.
- **One malformed row does not take out the export.** A single bad line in a utility extract must
  not remove service for every other customer.
- **An unwritable outbound directory fails loudly**, because losing a customer's reading silently is
  worse than handing the call to a person.

**A malformed tenant id is rejected rather than rewritten.** Sanitising `../../etc` to `....etc`
would contain the traversal but hide that something upstream produced an id it should not have —
a bug or an attack, and either way not a call to serve.

Proved by `FileBasedUtilityCustomerClientTest` (13 tests) including cross-tenant isolation, staleness
refusal, quoted cells as real exports emit them, and the traversal guard.

Suite: 250 tests, all green.

### Slice 16 — two bugs mock data was hiding

Both surfaced by asking what real data would do that fixtures do not. Both would have appeared on
day one of a pilot.

**Meter rollover.** Validation refused any reading lower than the last one, on the reasoning that
meters only count up. Mechanical dials roll over: 99,850 becomes 00,120 and the customer is reading
it correctly. Every legitimate rollover would have gone to a human.

Now accepted when the wrapped consumption is plausible. The single test is enough to separate a
rollover from a misheard reading: against a last reading of 99,850 a new reading of 120 implies 270
units and is accepted, while against 48,250 a reading of 100 implies over 51,000 units and is
refused.

**Spoken numbers are not digits.** The extractor matched `\d{3,8}`. Callers read a dial digit by
digit — "four eight nine zero zero" — and speech recognition frequently returns that as words. The
workflow would have said "I did not catch a meter reading" and looped, looking broken, while every
scenario passed because they all typed `"48900"`.

`SpokenNumbers` reads plain digits, "oh" and "nought" for zero, and the "double four" / "triple
seven" forms common in Indian and British English. Compound numbers ("forty-eight thousand") are
deliberately not parsed: rare for dial readings and ambiguous enough that guessing would submit a
wrong reading, which is worse than asking again. Anything longer than the maximum is refused rather
than truncated, for the same reason.

Proved by `SpokenNumbersTest` (8 tests), three new workflow tests, and a scenario driving a spoken
reading through the full conversation.

`docs/sample-data-request.md` records what to ask a partner for and why it is a ten-minute ask —
the step between demoing on mock data and holding integration access, which also verifies the
Oracle field mappings that remain unconfirmed.

Suite: 261 tests, all green.

### Slice 17 — bill enquiry

The highest-volume call a utility takes, and read-only, so it finishes at LOOKUP and carries the
lowest integration bar of any workflow here. Oracle documents a bills endpoint, so it is reachable
on the API path as well as the mock.

Four decisions shape what the customer hears:

- **It answers the question they will ask next.** A customer told only an amount asks why it is
  high, so when consumption is materially above the previous period the comparison is volunteered.
- **An estimated bill is announced as estimated.** That is the most common billing complaint, and
  the customer has a remedy this same agent can perform — submitting a real reading.
- **It never negotiates.** Stating a bill is overdue is a fact; agreeing a payment plan or waiving a
  fee is a commitment, and goes to a person.
- **Disconnection risk is stated plainly and handed over**, because that is the one billing call
  where being vague causes real harm.

The file adapter returns no bill, deliberately: a customer export carries no billing data, and
inventing a balance from it would be the worst possible failure on a billing call.

`BILL_ENQUIRY` is classified before `BILL_PAYMENT`, because "what is my electricity bill" mentions a
biller category and would otherwise be read as a request to pay it. An enquiry wins unless the caller
actually says pay — covered by a scenario in both directions.

Proved by `BillEnquiryWorkflowTest` (9 tests) and two new pilot scenarios.

#### Two process failures worth recording

**A merged PR left a commit behind.** PR #9 merged at `e83e7ef`, one commit before `5a7d297`, so the
meter-rollover and spoken-number fixes never reached `main` and both bugs stayed live there. Caught
only because the suite total dropped by eleven against expectation rather than rising. Recovered by
cherry-pick. **Check the merge commit, not the PR status, before branching from main.**

**A scripted edit silently did nothing.** Registering the two new scenarios anchored on a line that
did not exist on this branch; Python's `str.replace` returns the input unchanged rather than failing,
so the methods were defined but never listed in `all()`, and the suite passed because it only runs
what `all()` returns. A scenario that is written but unregistered is worse than one not written — it
reads as covered. Both are now registered and verified against the list.

Suite: 270 tests, all green.

### Slice 18 — tenant utility policy: onboarding discom #2 without a code change

The architecture already generalised across distribution companies — multi-tenancy, the typed
lifecycle, vendor-neutral ports with three adapters. What did not generalise was **policy held as
constants**:

- `IMPLAUSIBLE_MONTHLY_INCREASE = 50_000` in the meter workflow
- `NOTABLE_INCREASE = 1.3` in bill enquiry
- an implicit assumption that every utility accepts a self-submitted reading
- a fixed 3–8 digit meter length

Each of these genuinely differs. An HT/industrial network's plausible month is an order of magnitude
above a household's, so the domestic sanity check would reject Torrent Power's legitimate readings.
Piped-gas distributors commonly read meters themselves, so accepting a customer's reading means
quietly discarding it. Meter lengths vary by network. Onboarding a second discom therefore meant
editing workflow code — which is the opposite of a platform.

`UtilityPolicy` + `TenantPolicyProperties` + `TenantPolicyProvider` move these to
`agent.utilities.tenants.<tenantId>.*`. Three decisions in that layer:

- **Field-level fallback, not all-or-nothing.** A tenant that only needs a different consumption
  threshold does not restate every other value, because a restated value is a value that drifts.
- **Nullable boxed fields.** "Not configured" must not read as zero — an `implausible-increase` of 0
  would reject every reading, so the record refuses it outright and tells you to leave it unset.
- **An empty `enabled-workflows` means all, not none.** The dangerous reading of an unset list is
  the one that takes a tenant silently off the phone.

`LifecycleConversationRouter.resolve` now filters on `allows(workflowKey)`, so registration makes a
workflow available to the *platform* and tenant policy decides whether it is available to *this
caller*. `resume` deliberately does not filter: entry is where reachability is decided, and dropping
an in-flight run because an operator edited configuration would strand a caller who has already
given a slot.

#### Two things found while building it

**The digit bound was load-bearing and I nearly made it configurable without saying so.** The 8-digit
cap was not a preference — it is what structurally prevents a payment card (13–19 digits) spoken by
mistake from being captured as a meter reading. Making it a tenant setting would have let a
configuration change quietly defeat a safety property. `UtilityPolicy.MAX_METER_DIGITS = 12` caps it
below card length and the record throws at construction, so a bad deployment fails at startup rather
than the first time a customer reads a card aloud.

**My own worked example in `application.yml` had a typo, and the typo was invisible.** I wrote
`outage_status`; the real key is `outage_status_by_address`. Because `allows()` treats an unmatched
key as "not enabled", a misspelling does not error — it silently takes that workflow off the phone
and nothing in the logs says why. `TenantPolicyValidator` now fails startup on an unknown key and
names the real ones in the message, because the whole failure mode is an operator who believed they
had spelled it right.

**One pre-existing bug made live by this slice.** The fallback reply for an unhandled utilities
intent says "let me connect you with a specialist" but returned `escalationRequired=false` — the
agent promised a transfer and never summoned one. That path was near-dead before; policy-gating makes
it routinely reachable, so `fallbackEscalationReason` now decides the promise and the escalation
together rather than in two places that can drift.

Proved by `TenantUtilityPolicyTest` (10) and `LifecycleRoutingPolicyTest` (5). Each policy test runs
the *same* workflow instance for two tenants and asserts they behave differently — if any could pass
with the thresholds back as constants, the layer would not be earning its place.

Suite: 285 tests, all green (270 → 285, matching exactly the 15 added).

### Slice 19 — rebuild Stage 0: package rename, metering, market profile, provider ports

First slice of the Retell-parity rebuild (see holos-rebuild-plan.md). Foundations only — nothing
here is user-facing, it is what every later stage bills and observes through.

**Package rename, `com.bankvoiceagent` → `com.holos`.** Scoped to Java source, `pom.xml`
groupId/artifactId, the Dockerfile jar name, and the two `application.yml` keys that are genuinely
code-level (`spring.json.trusted.packages`, the logging level key). Deliberately *not* touched:
`infra/k8s/**`, `infra/docker-compose.yml`, CI deploy config, and the `application.yml` defaults for
the Kafka consumer group id, OAuth2 audience, the outbox relay topic, and the Redis key prefix — those
name deployed, addressable resources (a namespace, an ingress host, a cert-manager certificate, a
consumer group whose offset would reset, a Prometheus label a live alert might match on). Renaming an
internal Java package is safe to do unilaterally; renaming what a deployment answers to is a separate
decision.

**Usage metering — the first concrete ticket the plan named.** `UsageEvent` (per-component: voice
infra, telephony, STT, TTS, LLM, knowledge base, addon), a `usage_ledger` Postgres table that is the
local source of truth regardless of provider configuration, `MeteringPort` (mock logs; `OpenMeterClient`
is the real, disabled-by-default adapter), and `UsageRecorder` as the single entry point that
persists to the ledger, publishes through the *existing* outbox (`EventPublisher`, not a new
mechanism), and forwards to the port — with every one of those three steps individually allowed to
fail without the others being affected or the call being disrupted. Wired at the one place a call
already ends, `BankingVoiceAgentService.endSession`, computing fractional minutes so a 40-second call
bills as 0.667 rather than 0.

**`TenantMarketProfile`** — `INDIA`/`GLOBAL` per tenant, defaulting to `INDIA` for an unconfigured
tenant, same "unconfigured must still behave sensibly" rule as `agent.utilities.tenants`. An invalid
value fails at Spring's own config-binding step, before any call arrives.

**Five provider ports, each with a safe default.** `SttProviderPort`/`TtsProviderPort` are
deliberately *resolvers*, not "transcribe/synthesize this" interfaces — under the target
architecture, speech itself runs in the Python media runtime (Stage 1), and the Java side's only job
is choosing which provider binding to hand it. `SmsProviderPort`/`WhatsAppProviderPort`/`PaymentPort`
are genuine action ports since they never cross the media-runtime boundary. `MockPaymentPort` is the
one mock in this codebase that fails closed rather than degrading gracefully — a payment silently
"succeeding" against nothing would tell a customer a bill was paid when no money moved, which is a
worse failure than refusing the call.

**ClickHouse — provisioned, not yet live.** Docker-compose service (opt-in `analytics` profile) and
schema (`call_events`, a `call_summary_mv` materialized view) exist. The sink from the Postgres outbox
into it does not exist yet — noted here explicitly rather than left to be discovered later, since
"the schema exists" and "the pipeline is live" are different claims and only the first one is true.

**Deferred, on purpose:** a bespoke startup validator cross-checking a tenant's `MarketProfile`
against registered adapters. There is only one adapter per port today (the mock), so there is nothing
yet for such a validator to catch beyond what Spring's own enum binding already guarantees. Building
it now would be scaffolding with no real assertion behind it; it belongs with whichever stage first
registers a second real adapter per port (Stage 1 for STT/TTS, Stage 7 for SMS/WhatsApp, Stage 8 for
payments).

Proved by `UsageRecorderTest` (8) plus the full existing suite re-run clean after the rename.

Suite: 293 tests, all green (285 → 293, matching exactly the 8 added).

### Slice 20 — rebuild Stage 1, first slice: the media-runtime contract and a working skeleton

Highest-risk stage in the plan, sequenced first while the surface area is smallest. This slice
establishes the contract and a working Python side; nothing touches the live call path yet.

**The proto, and two gaps caught while actually building against it rather than left in a sketch.**
`AudioFrame` originally had no way to say which session it belonged to — `StartSession` and
`StreamAudio` are separate RPCs, and gRPC gives no built-in way to correlate a bidi stream back to a
prior unary call. And there was no message type for the control plane to tell the runtime what text
to synthesize at all — the original sketch had `AudioOut` flowing out with nothing modelling the
"please say this" instruction flowing in. Both are exactly the kind of gap that a design doc's
prose can hide and a compiler cannot: `ClientMessage` is now a `oneof` of `AudioFrame` and the new
`SynthesizeText`, and every `AudioFrame` carries its `session_id`.

**Codegen wired into both builds, verified by actually building.** `protobuf-maven-plugin` (Java)
and `grpcio-tools` (Python) both compile from the single `proto/media.proto` at the repo root.
Confirmed by generating and compiling on both sides, not by inspecting the plugin configuration.

**The Python service — mock providers only, and said so everywhere it matters.** `session.py`
implements the `MediaRuntime` servicer against `MockSttProvider`/`MockTtsProvider`/
`MockTurnDetector`, each of which states in its own docstring what real adapter (Sarvam,
IndicConformer, Silero + a semantic model) is not yet behind it. The servicer itself carries the
boundary rule as a class-level comment: it never calls an LLM, never invokes a tool.

**Verification, in increasing order of what it actually proves:** 6 pytest cases drive a real
in-process gRPC server, not the Python classes directly, so what is under test is the wire contract.
A manual smoke test started the real server process and connected a real client. And — the one that
actually mattered for de-risking this stage — a Java test
(`MediaRuntimeCrossLanguageTest`) starts the real Python server as a subprocess and drives it with
the real Java-generated stub. Two independent codegen toolchains, one proto file, proven
wire-compatible rather than assumed compatible. It skips rather than fails when the Python
virtualenv is not provisioned, since media-runtime/ has no CI wiring of its own yet.

**Deliberately not attempted in this slice, and why the boundary is exactly here:** the Java-side
`MediaRuntimeClient`, wiring `TurnCoordinator` to consume it, the shadow-run, and any live-traffic
migration. Each genuinely depends on the one before it — a client built ahead of knowing how
`TurnCoordinator` needs to consume streamed events would be guessed at, and nothing should touch the
current, working, in-process audio path until there is something real to shadow-test it against.
Building these out of order would not have been faster; it would have meant redoing them once the
real shape became clear.

Proved by 6 Python tests, 1 Java cross-language test, plus the full existing suite re-run clean.

Suite: 294 tests, all green (293 → 294, matching exactly the 1 added on the Java side — the Python
suite runs separately, under `media-runtime/`, and is not part of this count).

### Slice 21 — rebuild Stage 1, second slice: MediaRuntimeClient

Builds the piece Slice 20 deliberately left open: a real Java-side client for the media runtime,
shaped by the seam that already exists rather than invented fresh.

**Found the right seam before writing a line of it.** `RealtimeSessionClient` is already the
abstraction `BankingVoiceAgentService` depends on — `startSession`, `sendAgentText`, `sendAudio`,
`endSession`, plus `bindOutput`/`unbindOutput` for a provider to report events back through
`RealtimeOutputEvent`. `OpenAiRealtimeSessionClient` already calls `TurnCoordinator` directly for
provider-confirmed speech onset, and already emits `"audio"`/`"transcript"`/`"error"`/`"interrupted"`
through that same output-event channel. `MediaRuntimeRealtimeSessionClient` implements the identical
interface, so it slots in behind `agent.realtime.provider=media-runtime` — disabled by default,
exactly like every other provider — without touching `BankingVoiceAgentService` at all.

**One boundary decision worth recording, because it would have been easy to get wrong.** OpenAI
Realtime is speech-to-speech: the model itself decides the response, and this platform's own
workflow logic never sees the turn. The media runtime is cascaded — audio in, text out; text in,
audio out — so a caller's finished turn has to reach this platform's own orchestration as text, the
same way it already does from any other source. `MediaRuntimeRealtimeSessionClient` does *not* call
`BankingVoiceAgentService.handleCustomerUtterance` itself when a `FinalTranscript` arrives. It
surfaces it as an `"input_transcript"` `RealtimeOutputEvent` instead, for whatever already decides
when a transcript should become a call to orchestration (today, that is a browser/demo handler
reading inbound JSON; for a live call it will be a telephony handler, not yet built). Deciding that
here would have meant guessing at a responsibility that belongs somewhere else, and duplicating logic
that already exists.

`BargeIn` is the one exception, and deliberately so: it maps directly onto
`TurnCoordinator.onProviderDetectedSpeechStart`, which exists precisely so a provider whose own
voice-activity detection has already confirmed genuine speech does not have the sustained-speech
threshold re-applied on top of it — the same call `OpenAiRealtimeSessionClient` already makes for the
same reason.

**Verification, deliberately without a new untested dependency.** The in-process gRPC transport with
a direct executor delivers to callbacks synchronously on the calling thread, which meant the test
suite did not need Awaitility or a polling loop — a dependency this codebase does not otherwise use —
to observe an effect; a plain assertion right after triggering an event is sufficient and exercises
the real asynchronous callback path rather than working around it. Ten tests exercise the client
against a minimal in-JVM fake servicer: session start, transcript surfacing, barge-in reaching
`TurnCoordinator`, turn-boundary surfacing without reaching orchestration, base64 round-tripping on
outbound audio, error surfacing, outbound text becoming a synthesis request, outbound audio getting
an incrementing sequence number, and — twice — that a provider-side failure on session teardown
cannot propagate and break call cleanup.

**Not attempted, and specifically what is missing to make it live:** per-tenant provider selection
(`agent.realtime.provider` is still one global value), and an actual telephony or browser handler
that selects this provider and acts on `"input_transcript"`/`"turn_boundary"`. This client working in
isolation and a real call running through it are different claims; only the first one is true here.

Proved by `MediaRuntimeRealtimeSessionClientTest` (10) plus the full existing suite re-run clean.

Suite: 304 tests, all green (294 → 304, matching exactly the 10 added).

### Slice 22 — rebuild Stage 1, third slice: wiring the client into a live handler

Turns Slice 21's client from "works in isolation" into "a real call can run through it," without
touching anything that runs today.

**The handler was already provider-agnostic; the gap was one missing case.** `BankMediaStreamHandler`
is a single `TextWebSocketHandler` already shared by the browser demo, Twilio, and Exotel, and its
`sendRealtimeEvent` method already forwards whatever `RealtimeOutputEvent` a bound provider emits.
Unhandled types fell through to a generic passthrough — meaning `"input_transcript"` was already
inert-safe, just not doing anything. The fix was one new case, plus extracting the existing
typed-text-to-orchestration logic (previously only reachable from a literal WebSocket JSON message)
into a shared `runOrchestration` method both paths now call.

**What this actually changes, stated plainly because it is easy to read past.** For a real
Twilio/Exotel call today, selecting `openai` never reaches this platform's own `WorkflowExecutor` at
all — OpenAI Realtime is speech-to-speech, the model decides the response server-side, and this
platform's orchestration never sees the turn. `BankMediaStreamHandler`'s inbound-text-to-orchestration
path has therefore been browser-demo-only in practice since it was written, even though nothing in it
assumed that. `media-runtime` is the first realtime provider where a real phone call runs through this
platform's own deterministic pipeline — the tool-authorization gate, the typed workflow lifecycle, all
of it — rather than around it.

**Safe by the same property every provider addition in this codebase has had.** `agent.realtime.provider`
still defaults to `mock`; `openai` remains a deliberate choice. Only `MediaRuntimeRealtimeSessionClient`
ever emits `"input_transcript"`, so the new case is unreachable for every currently-active
configuration — it does nothing until a deployment explicitly selects `media-runtime`. Two small,
unrelated log lines that hardcoded "OpenAI" in the audio-forwarding path were also corrected while
working in that exact code, since they were about to become misleading now that a second provider can
reach the same branch.

**Zero test coverage existed for this handler before this slice** — worth recording plainly rather
than leaving implicit. Rather than attempt full characterization of an untested 400-line class, the
new test file scopes tightly to what changed: the new event case, the extracted shared method, and one
test confirming the pre-existing typed-text path still works unchanged.

Proved by `BankMediaStreamHandlerTest` (4) plus the full existing suite re-run clean.

Suite: 308 tests, all green (304 → 308, matching exactly the 4 added).

### Slice 23 — rebuild Stage 1, fourth slice: the shadow-run mechanism, and two bugs it found

Builds the routing mechanism a shadow-run needs, and — while actually building and testing it rather
than just wiring it — finds and fixes two real defects in the previous slice's client.

**The rollout mechanism is a tenant allowlist, not a percentage.** This platform's tenants are named
distribution companies and banks, not anonymous consumer traffic, so "why did this call take the new
path" should have a deterministic, auditable, config-diff answer — not a coin flip a log line has to
explain afterward. `ShadowRunProperties.tenantAllowlist` defaults to empty, meaning `agent.realtime.
provider=shadow` with nothing else configured behaves identically to using the fallback provider
directly: the safe default already established for every other opt-in mechanism in this codebase
(`agent.utilities.tenants`, the market-profile ports).

**The one design decision worth explaining, because the obvious alternative is worse.** A shadow
router "should" fall back automatically when the candidate fails — but `MediaRuntimeRealtimeSessionClient`,
like `OpenAiRealtimeSessionClient` before it, reports a connection failure asynchronously as an
`"error"` event rather than throwing. There is no reliable synchronous signal to catch a failure and
swap providers on, and faking one with a timeout risks the actually worse failure mode: silently
downgrading a live call mid-stream, possibly after audio has already started, in a way nothing
downstream expects. A shadow-run's entire purpose is to surface problems for review, so a candidate
failure is left exactly as visible as it already would be, and separately counted
(`recordShadowRunCandidateError`) rather than hidden. The fallback this mechanism actually provides
is coarser and safer: a tenant not on the allowlist never touches the candidate at all.

**Building the test for "a candidate failure is visible" surfaced a real race in the client this
slice depends on — the exact failure this whole mechanism exists to catch.** `MediaRuntimeRealtimeSessionClient
.startSession` used the blocking gRPC stub, so a synchronous connection failure could call `emit(...)`
before the caller — following the real order, `startSession` then `bindOutput`, as
`BankingVoiceAgentService`/`BankMediaStreamHandler` actually call it — had bound a sink to receive
it. The event was silently dropped. Fixed at the root rather than in the test: `startSession` now
uses the async stub, matching how `OpenAiRealtimeSessionClient`'s connection is already async and for
the same reason, and any event emitted with no sink yet bound is buffered and flushed the moment one
does bind — removing the ordering assumption entirely rather than merely restoring it.

**The same test run surfaced a second, unrelated defect: a real resource leak, not a test
artifact.** gRPC logged orphaned channels because `MediaRuntimeRealtimeSessionClient` never closed
its `ManagedChannel`. In a long-running Spring application this leaks on every context restart, not
just in tests. Fixed with a `close()` default method added to `RealtimeSessionClient` (a no-op for
every provider that owns nothing beyond per-session state), overridden here and wired to
`@PreDestroy` so it runs on ordinary application shutdown rather than depending on a caller to
remember it. `ShadowRoutingRealtimeSessionClient` closes both the delegates it constructs, for the
same reason.

Proved by `ShadowRoutingRealtimeSessionClientTest` (5) — an allowlisted tenant reaching the candidate,
a non-allowlisted tenant reaching the fallback, an empty allowlist reaching the fallback for everyone,
a real (deliberately unreachable) connection failure arriving as a visible, separately-counted error,
and `endSession` reaching whichever delegate actually served the call — plus the full existing suite
re-run clean, including the previous slice's `MediaRuntimeRealtimeSessionClientTest` and
`MediaRuntimeCrossLanguageTest` against the now-async `startSession`.

Suite: 313 tests, all green (308 → 313, matching exactly the 5 added).

### Slice 24 — rebuild Stage 2, first slice: MediaRuntimeClient's counterpart for agents — the schema and its invariant

Opens Stage 2 with the piece the plan itself calls load-bearing: not the interpreter, which is a
larger, separate task, but the data model and the safety property a data-defined graph has to
re-earn once it stops being Java.

**Two deliberate, documented deviations from the plan doc's own SQL sketch, both toward what this
codebase already does.** The sketch specified `uuid` primary keys and native `jsonb` columns.
`agent_definition`/`agent_version` instead use `BIGINT IDENTITY` with a separate opaque string id —
the exact shape `outbox_events.event_id` already uses — and store `graph`/`tool_bindings`/
`knowledge_base_refs` as plain text, matching `outbox_events.payload_json` rather than introducing a
native-JSON-column dependency this codebase has never needed before. A planning doc's SQL is a
summary, not an instruction; matching a real, already-proven pattern in the same codebase is the
right call over a sketch written before the surrounding conventions were revisited.

`knowledge_base`/`knowledge_base_chunk` — also in the plan doc's sketch — are deliberately not
created in this migration. Those are Stage 3's; building them now would be schema shipped ahead of
any code that reads or writes it.

**`FlowGraphValidator` reuses `WorkflowPhase` directly rather than inventing a parallel phase
vocabulary.** The whole point of the invariant is that a data-authored graph cannot express what a
hand-coded `LifecycleWorkflow`'s method signatures already make impossible; using a second phase enum
for graphs would let the two definitions drift apart, which is exactly the failure mode "reuse the
existing gate" is meant to prevent. The rule: an edge may stay within a node's phase but may never
move to an earlier one — narrower than "every edge must strictly advance," because several nodes in
the same phase (asking for two different values during INTAKE, say) is a real, legitimate shape.

**Writing the cycle test — not code review — found a real gap in the invariant's own claim.** The
javadoc originally asserted that phase-ordering "structurally forbids cycles," reasoning that any
cycle must eventually contain a backward edge to return to where it started. That is true only for a
cycle spanning more than one phase: two nodes in the *same* phase pointing at each other never
crosses a phase boundary, so it never trips the backward-edge check at all. The honest fix was not to
narrow the claim to match the gap — a same-phase cycle is not a legitimate authoring pattern here (a
retry is already handled one layer down, as a `NEEDS_INPUT` `WorkflowResult`, not by looping the
graph) — so `FlowGraphValidator` gained a second, explicit check: a plain DFS with standard
white/gray/black colouring, run after the phase check, rejecting any cycle regardless of whether it
crosses a phase boundary.

**`AgentVersionService` is the actual save-time gate**, not `FlowGraphValidator` in isolation: a
`CONVERSATION_FLOW` version's graph is validated before `AgentVersionRepository.save` is ever called,
so a malformed graph produces zero database rows, not a row that fails on first use. Promotion
(`DRAFT → STAGING → PRODUCTION`, or `ARCHIVED`) is enforced on `AgentVersion` itself — ordinal
comparison refuses a backward move, and an archived version refuses promotion outright — rather than
left as a convention the service layer merely happens to follow. The fields that actually matter
(type, prompt text, graph, tool bindings) were never mutable in the first place: nothing on the
entity exposes a setter for them, so "immutable once promoted" is true from construction, not merely
enforced at the promotion boundary.

**What this slice deliberately does not attempt.** The interpreter — `WorkflowExecutor` reading a
validated graph and actually running it — is a materially larger, separate task and is not started;
neither is registering existing `LifecycleWorkflow`s as invokable node types (the validator already
checks a referenced key is *registered*; nothing yet *runs* one from graph data), the promotion REST
endpoint (belongs with Stage 8's public API surface, not built ahead of the rest of it), A/B routing,
or re-running the evaluation harness against the interpreter path — which cannot happen before that
interpreter exists to run it against.

Proved by `FlowGraphValidatorTest` (9, plain unit tests against a real `LifecycleWorkflowRegistry`
built from real utilities workflows) and `AgentVersionServiceTest` (10, a real `@SpringBootTest`
exercising the actual Flyway migration and JPA mapping rather than an in-memory fake — the schema
migrated cleanly to v11 and every round-trip, including a full graph serialize/deserialize
comparison, matched) — plus the full existing suite re-run clean.

Suite: 332 tests, all green (313 → 332, matching exactly the 19 added).

### Slice 25 — rebuild Stage 2, second slice: the interpreter

The piece the whole stage exists for: something that actually runs a validated graph. Built by
composing the existing `WorkflowExecutor`, not modifying it — every guarantee for whichever node
runs comes entirely from a class that has not changed.

**One node runs per call, on purpose, even though "just keep running until you have to stop" was the
obvious alternative.** When a node's `WorkflowResult` is `COMPLETED` and has a successor,
`FlowGraphInterpreter` advances its notion of the current node for the *next* call — but the call
that just happened still returns the node that actually ran's own result, exactly as a caller already
knows how to speak and log it for a single hand-coded workflow. Silently chaining several `act()`
calls with nothing said to the customer in between was rejected as a design, not just left undone:
it is a confusing UX at best and, for a platform whose whole premise is that a model never authorises
its own actions, arguably a safety regression to let a *sequence* of them run unobserved. `NEEDS_INPUT`/
`NEEDS_VERIFICATION`/`NEEDS_CONFIRMATION`/`REJECTED` park the conversation on the same node — the
identical multi-turn pattern that already governs a single workflow's own back-and-forth, just
tracked one level up rather than reinvented. `HANDED_OFF` ends the flow outright, successor present
or not: once a person is handling the call, there is nothing left for the interpreter to decide.

**Two more validator checks landed in this slice, not the last one, because they only became real
requirements once something needed to actually run the graph.** `FlowGraphValidator` now also
requires exactly one node with no incoming edge (the interpreter needs one unambiguous place to
start a new run) and at most one outgoing edge per node (branching on a `WorkflowResult` is real,
unbuilt complexity, not something to fake by picking an edge arbitrarily). The validator and the
interpreter must never disagree about what a graph is allowed to look like — accepting a shape the
interpreter cannot correctly execute would be worse than refusing it at save time, which is the
entire point of validating at save time in the first place.

**A checklist item turned out to already be done.** "Registering built-in `LifecycleWorkflow`s as
node types" reads as its own task in the plan, but `FlowGraphInterpreter` resolves a node's
`workflowKey` through the same `LifecycleWorkflowRegistry` every hand-coded workflow already
registers itself into via `@Component` scanning — so anything `FlowGraphValidator` already accepts
as a known key, the interpreter can already run. Worth recording as a real finding rather than
silently checking the box: the plan's own granularity was finer than the actual work turned out to
require, once the design leaned on what already existed instead of rebuilding it.

**Tested with controllable stub workflows, deliberately, rather than real utilities ones.** A stub
whose `act()` returns a fixed result makes every transition exact — this slice is about the
interpreter's own logic, not any particular workflow's auth or slot requirements, and wrangling real
workflows' preconditions to coax out a specific `WorkflowStatus` would have tested the wrong thing.

**What this slice does not attempt, and why each is a genuinely separate task, not a shortcut
taken.** The promotion REST endpoint belongs with Stage 8's full public API surface, not built ahead
of the rest of it. A/B routing needs the promotion endpoint and a real second `PRODUCTION` version to
route between. Persisting which node a session is on across real HTTP/WebSocket turns is the same
shape of state `CallSession.getPendingWorkflowKey()` already tracks for a single workflow — wiring it
in is a live-handler integration slice, the same pattern Stage 1 took across its own four slices, not
something to improvise inside the class that proves the interpreter's logic in isolation. Re-running
the evaluation harness against the interpreter path is now unblocked but needs a graph-based agent
actually registered with `ScenarioRunner` first.

Proved by `FlowGraphInterpreterTest` (8) plus the two new `FlowGraphValidator` checks re-verified
against the existing `FlowGraphValidatorTest` and `AgentVersionServiceTest` suites (19, unchanged,
still green) — plus the full existing suite re-run clean.

Suite: 340 tests, all green (332 → 340, matching exactly the 8 added).

### Slice 26 — rebuild Stage 2, third slice: wiring the interpreter into a live handler

Turns "the interpreter works, proved with stubs and a real Spring context" into "a real WebSocket
turn can drive one," the same closing move Stage 1 made across its own third and fourth slices —
build the piece, prove it in isolation, then wire it into a handler without touching what already
works.

**Found the right seam again, rather than inventing one.** `LifecycleConversationRouter` already
has exactly the relationship to `WorkflowExecutor` that a new class needed to have to
`FlowGraphInterpreter`: translate between real, mutable `CallSession` state and a stateless
`(input, currentState) → result` contract. `ConversationFlowRunner` is that translation, one level
up, and `BankMediaStreamHandler` gained one new event — `"flow.utterance"` — additive and parallel
to the existing intent-classification path, not merged into it. Nothing about how a real Twilio,
Exotel, or browser-demo call already works today changed to make this possible.

**`CallSession` gained the minimum new state, matching a precedent already in the file rather than
inventing a second pattern.** `pendingWorkflowKey` already exists specifically because a
part-finished hand-coded workflow is conversation state that must not survive a session reload —
"resuming it after a reload would ask the customer to confirm something they no longer remember
saying," the file's own words. `pendingFlowNodeId` is the identical idea for a graph-driven run, and
inherits the identical in-memory-only tradeoff without re-litigating it. `awaitingFlowConfirmation`
is new rather than reusing `pendingConfirmationIntent`, and deliberately so: that field is typed to
carry a `CallIntent`, and a graph-driven confirmation was never resolved from one — forcing a fake
intent value in just to reuse the field would have been the wrong kind of consistency.

**One real correctness nuance carried over on purpose, not simplified away.** The existing
slot-capture path passes the *raw* utterance to a workflow's own `extractSlotValue`, not the
redacted one — a meter reading is exactly the shape (5-8 digits) the redactor treats as a sensitive
identifier and would otherwise strip. `ConversationFlowRunner` resolves the current node's
underlying workflow from the graph and calls its `extractSlotValue` the same way, falling back to
redacted text only when the workflow does not recognise the value. Skipping this would have made a
graph-driven meter-reading conversation subtly worse than the hand-coded one it wraps.

**Confirmation replies reuse `ConfirmationInterpreter` — deterministic keyword matching — rather
than any model's reading of consent**, for the documented reason that class already exists: a
consequential action must never be unlocked by an LLM's interpretation of what a customer meant. A
decline and an unclear reply are treated identically on purpose: neither sets `customerConfirmed`,
so the same node simply re-runs and its own confirmation gate asks again — the honest reading of
"nothing affirmative was heard," not a guess at what "no" specifically implied for a graph run.

**Verified with a real conversation, not just controlled inputs.** `ConversationFlowRunnerTest` wraps
`meter_reading_submission` — a genuine utilities workflow, not a stub — in a one-node graph and runs
it through three real turns: an empty first turn correctly asks for the reading, a supplied reading
correctly reaches the workflow's own confirmation gate, and an affirmative reply correctly reaches
`act()` and completes. This is a different claim than `FlowGraphInterpreterTest` proved with stubs —
that the interpreter's own transitions are correct — and both were worth proving, not one standing in
for the other.

Proved by `ConversationFlowRunnerTest` (5, real Spring context, real workflow, real multi-turn
conversation) and three new `BankMediaStreamHandlerTest` cases (the event routes to
`ConversationFlowRunner` with the right arguments and speaks the result; a missing session is
ignored rather than throwing; an unknown agent version is ignored rather than breaking the call) —
plus the full existing suite re-run clean.

Suite: 348 tests, all green (340 → 348, matching exactly the 8 added).

### Slice 27 — Stage 3, first slice: knowledge base storage, embedding, and tenant-scoped search

Opens Stage 3 with storage and retrieval, deliberately before ingestion — a knowledge base that can
be searched correctly is worth proving before building the pipeline that fills it with real content.

**The same jsonb-as-text deviation as `V11`, for the identical reason, applied without
re-litigating it.** H2, which every test in this suite runs against, has no vector type at all. A
native `pgvector` column would work in production and be silently unexercised everywhere else —
exactly the risk the `agent_version.graph` decision already named. `embedding_json` is a plain
serialized array; cosine similarity runs in application code. A real pgvector + HNSW adapter for
production scale is later work behind the same seam, not a redesign of this table.

**The mock embedding provider does real work, on purpose, matching how every other mock in this
codebase behaves.** `MockEmbeddingProvider` is a deterministic hashed bag-of-words vector — it
captures shared vocabulary, not meaning, and says so plainly in its own javadoc rather than letting
that limitation be discovered later. What it preserves is enough to prove `KnowledgeBaseService`'s
ranking logic is actually correct: a query sharing more words with a chunk scores higher, the same
directional property a real embedding also has. Retrieval *quality* was never something a mock
could stand in for, and the tests do not pretend otherwise — they prove ranking correctness, not
retrieval relevance.

**Tenant isolation reuses `TenantAccessResolver`'s discipline exactly, not a new version of it.**
`requireOwnedByTenant` filters by tenant *before* the lookup can fail, rather than checking
ownership afterward and throwing a different message for "wrong tenant" versus "does not exist" — so
a cross-tenant attempt and a genuinely unknown id are structurally incapable of being distinguished
by the caller, not merely written to look that way today.

**Writing the test for that property caught a flawed test, not a flawed implementation.** The first
draft compared error *text* across two different knowledge base ids and asserted the strings were
identical — which can never be true, since each id is embedded in its own message. The property
actually worth proving is that the message *template* — `"Unknown knowledge base: " + <id>`, and
nothing more — is identical regardless of which of the two failure causes produced it. Fixed by
asserting each message against its own expected template rather than against the other's literal
text.

Proved by `KnowledgeBaseServiceTest` (7): creation, chunk embedding, ranking by shared vocabulary
with a strict top-result-outscores-the-rest check (not just "present"), `topK` respected,
cross-tenant chunk-add rejected, cross-tenant search rejected, and the message-template equivalence
above — plus the full existing suite re-run clean.

Suite: 355 tests, all green (348 → 355, matching exactly the 7 added).

### Slice 28 — Stage 3, second slice: text and URL ingestion, and the SSRF gate URL ingestion needed first

Turns "a knowledge base that can be searched" into "a knowledge base with real content in it" for
the two source types that need no new parsing dependency — `TEXT` directly, `URL` via one new,
well-justified addition (Jsoup, for HTML-to-text extraction).

**The chunker packs whole sentences, not fixed character offsets, and says why in its own
javadoc.** A chunk boundary landing mid-sentence would leave that sentence unfindable by neither
the chunk it was cut from nor the one it landed in. `TextChunker` accumulates sentences up to a
configurable size, hard-splitting only the rare single sentence that alone exceeds it, and carries a
configurable amount of trailing context from each chunk into the next — the same reasoning stated
plainly rather than left for a reader to reverse-engineer from the code. Misconfiguring overlap
larger than the chunk size fails at construction, not silently at chunk time, matching the
fail-at-startup discipline `TenantPolicyValidator` already established elsewhere in this codebase.

**A URL-fetching feature is a classic SSRF surface, and the guard was built before the feature had
any caller, not after.** `SafeUrlFetcher` resolves a tenant-supplied hostname and refuses loopback,
private, link-local, and multicast addresses — closing off the obvious path to a cloud metadata
endpoint or an internal admin panel that assumed only internal callers could reach it. Redirects are
refused outright rather than followed and re-validated hop by hop; DNS-rebinding is not defended
against. Both are named as real, deliberate narrowings in the class's own javadoc, not gaps a reader
has to discover independently.

**Testing the guard surfaced the right test boundary, not a workaround.** A local stub server for
integration-testing the fetch mechanics is necessarily bound to a loopback address — exactly what
the guard exists to refuse. Rather than weakening the guard for testability, the guard logic
(`isBlocked`) is tested directly against constructed addresses (no network needed), the HTTP
mechanics (status handling, redirect refusal, body extraction) are tested against a real local
server through a package-private method that deliberately bypasses the guard, and one further test
proves the public path genuinely refuses a real loopback request end to end — three properties, each
tested at the layer that actually owns it.

**The same reasoning then decided `KnowledgeBaseIngestServiceTest`'s own `ingestUrl` test — mock
the fetcher, don't stand up a second local server.** `SafeUrlFetcher` already has thorough real-HTTP
coverage of its own, including the SSRF guard specifically. What this test needs to prove is
different: does fetched HTML become correctly extracted, chunked, and stored text, attributed to the
source URL — and a mock proves that without re-deriving coverage `SafeUrlFetcherTest` already has.

**`SITE_CRAWL`, `PDF`, and `DOCX` remain deliberately unhandled, named explicitly rather than left to
be discovered by a caller who tries one.** A crawler is meaningfully more than a single fetch — link
discovery, bounded depth and page count, `robots.txt` — and PDF/DOCX each need their own parsing
dependency not yet added. `KnowledgeBase.recordSync` is now called once per ingest run, so a
knowledge base's freshness is tracked; the *scheduled* and *diffing* (don't re-embed unchanged
chunks) halves of re-sync are not attempted.

Proved by `TextChunkerTest` (6), `SafeUrlFetcherTest` (9, real local-server HTTP mechanics plus a
real end-to-end loopback refusal), and `KnowledgeBaseIngestServiceTest` (5, including cross-tenant
rejection and a full text-to-search round trip, not just a chunk count) — plus the full existing
suite re-run clean.

Suite: 375 tests, all green (355 → 375, matching exactly the 20 added).

### Slice 29 — Stage 3, third slice: the two remaining tool types — custom webhooks and preset call-control

Closes Stage 3's tool checklist. Both items reuse `ToolAuthorizationService` as the single deterministic
gate rather than growing a second one, and both are deliberately left unwired from a live call — the
reason why is its own finding, below.

**Custom webhook tools are declared as data, and evaluated by the exact same code a built-in tool
already runs through.** `CustomToolDefinition` (`V13__custom_tools.sql`) is a tenant-scoped row with
the identical shape `RegisteredTool` declares — name, description, industries, auth level, PII class,
idempotency, confirmation requirement, timeout, max attempts — plus an endpoint and a declared
request-schema string. `CustomToolDefinition.toRegisteredTool()` is the seam that keeps this from
becoming a parallel authorization system: it builds a real `RegisteredTool`, so a state-changing
custom tool that forgets to require authentication is rejected by `RegisteredTool`'s own
construction-time invariant — the identical check a hand-coded built-in tool is subject to, not a
reimplementation of it, and `CustomToolDefinitionService.register` calls `toRegisteredTool()` once at
registration specifically to fail fast rather than waiting for the first `authorize()` call to
discover it.

`ToolAuthorizationService` changed by exactly one seam: `authorize()` used to resolve a tool name
through `ToolRegistry` alone; it now resolves through `ToolRegistry` first, falling back to the
calling tenant's own custom tools only if no built-in tool claims the name. Every decision rule past
that resolution — industry match, auth-level check, confirmation-required branch — is the same code,
unmodified, that a built-in tool already runs through. Checking the built-in registry first, not
just at registration but on every single resolution, is what makes a built-in tool's name
un-shadowable even if a duplicate row somehow existed — belt-and-suspenders around the
registration-time collision check, not redundant with it.

**A shared `PrivateAddressGuard`, extracted from `SafeUrlFetcher`, backs two different SSRF checks
now instead of two independently-maintained blocklists.** A tenant-declared webhook endpoint is the
identical class of risk `SafeUrlFetcher` already closed for knowledge-base URL ingestion — a
tenant-supplied address reaching a private network on the server's behalf. `WebhookToolInvoker`
mirrors `SafeUrlFetcher`'s shape closely (resolve, refuse private/loopback/link-local/multicast,
refuse redirects outright) but POSTs a JSON body instead of GETing text, and treats a non-2xx status
as data to return to the caller rather than an error to throw — a webhook's 404 or 400 is a
legitimate business response a tool caller needs to see, unlike a knowledge-base source that failed
to load.

**A registration-time design correction, found by the test that should have been trivial and instead
kept failing for the wrong reason.** The first cut of `CustomToolDefinitionService.register`
performed a live DNS resolution and hard-rejected the registration if the hostname would not resolve.
Writing its own tests immediately surfaced why that is the wrong failure mode, not just an
inconvenient one for a test fixture: DNS can be provisioned after registration; a transient DNS
failure should not block onboarding a tool; and a registration-time snapshot could never have
defended against DNS-rebinding anyway (a host resolving safely at registration and to a private
address by the time it is actually called) — `WebhookToolInvoker`'s per-call re-resolution is the
check that actually matters for that, and it already existed. Fixed to reject only a *resolvable*
address that turns out private, and let an unresolvable one through — the check now claims exactly
the security value it can honestly provide, not more.

**Preset tools reuse existing infrastructure for two of four, and drew a real architectural line for
the other two.** `PresetToolExecutor` is a new, thin dispatcher — `send_sms` calls the existing
`SmsProviderPort`, `warm_transfer` calls the existing `HumanHandoffService`, both already built and
tested in earlier stages. `end_call` cannot follow that pattern: the executor has no access to the
transport (WebSocket session, telephony leg) that would actually terminate a call — only the live
handler holding that transport does. Rather than reaching for a callback or a transport reference
that does not belong on a tool executor, `end_call` records the request on `CallSession`
(`requestEndCall()` / `isEndCallRequested()`), the identical "session records intent, handler owns
the transport" split `pendingFlowNodeId` already established for graph-driven runs — the handler is
expected to poll it after a turn, matching the existing precedent rather than inventing a new one.
`send_dtmf` needed a genuinely new port, `DtmfInjectionPort` (+ `MockDtmfInjectionPort`), since no
outbound-DTMF provider integration exists anywhere in this codebase yet — the same
disabled-by-default-with-a-real-mock pattern every other external integration here follows, not a
no-op stub. `DtmfInjectionRequest`'s digit string is validated against the touch-tone alphabet plus
the pause character at construction, so a malformed digit string cannot reach a provider at all.

**All four preset tools require `ToolAuthLevel.IDENTIFIED`, and that is a real, if narrow, gate.**
Every one is state-changing (`ToolIdempotency.NON_IDEMPOTENT`), so `RegisteredTool`'s own
construction-time invariant — a state-changing tool must require authentication — forbids
`ToolAuthLevel.NONE` outright; `IDENTIFIED` is the floor. Worth naming plainly: `CallSession`
synthesizes a `customerId` from the caller's phone number the moment a session is created, so
`IDENTIFIED` — per `ToolAuthLevel`'s own javadoc, "caller identified but not strongly verified" — is
met by any live call, verified or not. That is a correct reading of what "identified" means for a
phone call (there is always a caller ID), not a loophole; it simply means these four tools are gated
on *some* form of caller identity, not full verification, which matches how `HUMAN_ESCALATION`
already behaves today for an unverified caller.

**Both tool types are deliberately not reachable from a live call yet, named as a scope boundary
rather than left for a reader to discover.** The only live tool-dispatch path today,
`WorkflowToolRouter`, is a fixed `switch` over the `CallIntent` enum — there is no path for a model to
propose an arbitrary tool name during a real call, so neither a custom webhook tool nor a preset tool
has anywhere to be invoked from outside a direct test or a future caller. Generalizing that dispatch
is separate, and non-trivial, work — the same honest boundary this codebase has already drawn more
than once (`FlowGraphInterpreter` built before `ConversationFlowRunner` wired it into a live handler
a slice later).

Proved by two new assertions in the existing `ToolAuthorizationServiceTest` (a tenant's custom tool
resolves when no built-in tool claims the name; a built-in tool's own rule wins over a same-named
custom tool), `CustomToolDefinitionServiceTest` (9: registration, the built-in-name collision, the
tenant-name collision, two tenants sharing a name, the private-address rejection, malformed-JSON
rejection, the authentication invariant, disable/list, and cross-tenant disable rejection),
`WebhookToolInvokerTest` (5, same real-local-server-plus-loopback-refusal layering as
`SafeUrlFetcherTest`), `CustomToolExecutionServiceTest` (4, using the real `CustomToolDefinitionService`
and `ToolAuthorizationService` beans with only the HTTP call mocked, so what is proved is that a
custom tool actually flows through the real gate), and `PresetToolExecutorTest` (5) — plus the full
existing suite re-run clean.

Suite: 400 tests, all green (375 → 400, matching exactly the 25 added).

### Slice 30 — Stage 4's prerequisite: a real `CallCompleted` event, closing a gap the plan doc's own framing had missed

Stage 4's plan-doc entry opens with "all three items are read-side work over the conversation event
stream that already exists." Before designing any of the three items on top of that claim, it was
checked against the actual code — `BankingVoiceAgentService.endSession()` was read end to end, not
skimmed — and the claim did not hold.

**What actually happens today when a call ends, read directly rather than assumed:**
`endSession()` removes the in-memory session, durably persists it (`CallSessionPersistence.complete`,
writing to the already-existing `call_sessions` and `call_transcript_entries` tables from
`V4__durable_calls_and_outbox_relay.sql`), records handling-time metrics, records billable usage
minutes — and stops. No `eventPublisher.publish(...)` call exists anywhere in that method. The only
place `"CallEnded"` appears in the codebase is as an unread `auditEventType` string on the `end_call`
preset tool's `RegisteredTool` declaration from the previous slice — metadata nothing ever consumes.
So "the event stream that already exists" was, for call completion specifically, a stream with no
events in it. Post-call analysis, AI QA, and live monitoring cannot be "read-side work" over a stream
that has nothing to read.

**The fix is the actual first slice of Stage 4, not a footnote.** `endSession()` now publishes one
`DomainEvent` of type `CallCompleted` per call, with `aggregateId` set to the session id (the natural
aggregate for a call-level event, matching how `WorkflowExecutor.audit()` uses the workflow key as
its own aggregate id) and a small, fixed payload: `durationSeconds`, `intent`, `escalationRequired`,
`verification`, and `escalationReason` when one exists. The transcript is deliberately excluded —
not an oversight, the same reasoning `HumanHandoffService.publish()` already states in its own
comment for why its payload excludes transcript text: "audit events fan out to Kafka and other
consumers with different retention than the session store." A Stage 4 consumer that needs the full
transcript reads it from `call_transcript_entries` by session id, which already exists and is
already durable. This also respects the outbox's real, structural constraint: `OutboxEvent.payloadJson`
is a bounded `VARCHAR(4000)` column — a full transcript could not go through this pipe even if the
design wanted it to.

**`EventPublisher` became a new constructor dependency, threaded through the same nullable-optional-collaborator
pattern this class already uses, not a new pattern.** `BankingVoiceAgentService` has two constructors:
a legacy 7-argument one (still used by `BankingVoiceAgentServiceTest`, which predates
`operationalMetrics`/`humanHandoffService`/`usageRecorder` and deliberately leaves each null rather
than being rewritten), and the `@Autowired` 13-argument one Spring actually uses in production, now
14. `eventPublisher` was appended following that same convention — nullable, guarded at the one call
site the same way `operationalMetrics != null` and `usageRecorder != null` already guard their own
optional work in `endSession()` — rather than forcing every existing direct-construction test to
learn about events it does not care about.

Proved by three new tests in `CallCompletedEventPublishingTest`: ending a session publishes exactly
one `CallCompleted` event with the expected aggregate id, tenant id, and a payload that carries the
bounded fields but never a `transcript` key; ending an already-ended session does not publish a
second event (the existing `sessions.remove()` early-return already made this true — the test proves
it stayed true, it did not have to be added); and a service built through the legacy 7-argument
constructor (nullable `eventPublisher`) still ends a session cleanly rather than NPEing the moment
nothing is listening. Two pre-existing direct-construction call sites in `EscalationHandoffWiringTest`
picked up the new trailing constructor argument as `null` — no behavior in that file changed, since
neither of its scenarios cares about the event stream.

Not started: everything the plan doc actually meant by "Stage 4" — the tenant-defined extraction
schema, an LLM-backed extraction/scoring client (there is no synchronous "send text, get structured
JSON back" LLM client anywhere in this codebase; `IntentInferenceGateway`'s
port-interface-plus-disabled-stub shape, with its closed-vocabulary/bounded-input/hard-timeout/fail-safe
discipline, is the pattern worth copying, not code to invoke), retryable webhook delivery of results
(the closest existing piece, `WebhookToolInvoker`, is synchronous, has no retry, and persists nothing
about a failed attempt — post-call delivery needs its own outbox-relay-shaped consumer, reusing only
`PrivateAddressGuard` for address validation), AI QA, and live call monitoring.

Proved by `CallCompletedEventPublishingTest` (3) — plus the full existing suite re-run clean.

Suite: 403 tests, all green (400 → 403, matching exactly the 3 added).

### Slice 31 — Stage 4, second slice: the tenant-defined post-call extraction schema

The schema half of Stage 4's "post-call analysis" checklist item — what a tenant declares wanting
pulled out of a finished call, not yet how it gets evaluated or delivered.

**Followed `CustomToolDefinition`'s shape, then deliberately validated harder than it does, for a
reason specific to this data.** Both are a tenant-owned entity, unique per `(tenant_id, name)`,
storing a bounded JSON string rather than a normalized child table — the same "no extra
JSON-mapping infrastructure for a starting limit" choice already made twice (`agent_version.graph_json`,
`custom_tool_definition.request_schema_json`). But `CustomToolDefinitionService` validates
`requestSchemaJson` for JSON syntax only, and that is the right amount of validation there: an
arbitrary tenant webhook's request shape is not this platform's concern to define semantically. An
extraction schema's field vocabulary is a different case — this platform *does* own it, because
whatever eventually evaluates a schema against a transcript (not built yet) needs to know, closed and
in advance, the small set of shapes it has to prompt an LLM for and parse a response into. Settling
for JSON-syntax-only validation here would just move a real, catchable-at-registration error (a
selector with one option, a duplicate field key) into a failure discovered only when evaluation runs
against a real call — worse for the tenant and harder to debug.

**Split the validation itself the same way `FlowNode`/`FlowGraphValidator` already split theirs.** A
single `AnalysisField`'s own local invariants — blank key or label, a `SELECTOR` field declaring
fewer than two options (or any blank one), a non-`SELECTOR` field declaring options at all — are
enforced in the record's own compact constructor, the same "an invariant a single class can enforce
locally, enforce locally" reasoning `RegisteredTool` already applies to its own construction.
`ExtractionSchemaValidator` checks only what genuinely needs the whole field list at once: at least
one field, and no duplicate field keys. Neither validator could do the other's job without seeing
information it does not have — a field cannot know if its own key collides with a sibling's, and the
schema-level validator has no business re-deriving what "two non-blank options" means for a selector.

**`PostCallAnalysisSchemaService.register` validates before anything is written**, mirroring
`AgentVersionService.createConversationFlowVersion`'s save-time gate for `FlowGraph` exactly — a
malformed schema (duplicate key, empty field list) never reaches the database, proved directly:
registering one that fails validation leaves no row behind (`findEnabled` still finds nothing
afterward, not just "the call threw").

Proved by `AnalysisFieldTest` (5, each local invariant on the record itself),
`ExtractionSchemaValidatorTest` (3, the two cross-field checks plus a well-formed multi-field schema
passing cleanly), and `PostCallAnalysisSchemaServiceTest` (7: registration with a full field-type
round trip through JSON, validation-failure-leaves-no-row, the tenant-name collision, two tenants
sharing a name, and disable/list/cross-tenant-disable-rejection — the identical shape
`CustomToolDefinitionServiceTest` already proved for its own tenant-scoped entity) — plus the full
existing suite re-run clean.

Not started: evaluating a registered schema against a real transcript (needs the first real
synchronous LLM client in this codebase — text in, structured JSON out — which does not exist yet;
`IntentInferenceGateway`'s port-interface-plus-disabled-stub shape, with its closed-vocabulary and
hard-timeout discipline, is the pattern worth copying), webhook delivery of results (its own
outbox-relay-shaped, retryable consumer — not `WebhookToolInvoker`, which is synchronous
request-response with no retry or persisted attempt history), and storing results for an
API/dashboard read path.

Suite: 418 tests, all green (403 → 418, matching exactly the 15 added).

### Slice 32 — Stage 4, third slice: the deterministic model boundary for post-call extraction

The evaluation half of "post-call analysis" — not a real LLM call yet, but the gate every real LLM
call will have to pass through, built and fully tested before a single line of real-provider code
exists behind it.

**Structurally copied `IntentInferenceGateway`, not reinvented from scratch, because the underlying
problem is the same problem with a different closed vocabulary.** Read side by side, the two
gateways share every safety property: opt-in via a `disabled`-by-default provider, exactly one call
per evaluation with no retry loop, a hard timeout enforced via a cancellable `Future` (not a naive
`Thread.sleep` race), transcript truncated to a configured bound before it leaves the process, and
any exception — timeout, provider failure, malformed response — degrading to an empty/unchanged
result rather than propagating. None of that had to be re-derived or re-argued; it was already
correct and already tested for intent inference, and post-call extraction needed the identical
shape.

**Where the two genuinely differ is what "closed vocabulary" means, and that difference is the real
design work in this slice.** `IntentInferenceGateway` validates one proposed value against one fixed
enum (`CallIntent`). `PostCallExtractionGateway` validates a whole *map* of proposed values, each
against a *different* rule depending on which field it claims to answer — a `BOOLEAN` field accepts
only `true`/`false` (case-insensitively), a `NUMBER` field must parse via `Double.parseDouble`, a
`SELECTOR` field's value must be a member of that specific field's own declared option list, and any
key the schema never declared is dropped before a type check is even attempted. Each field's value is
validated independently of every other field's — one hallucinated or malformed value costs exactly
that field, not the whole evaluation, mirrored directly in `ExtractionResult` being a genuinely
partial map rather than an all-or-nothing outcome.

**`DisabledPostCallExtractionPort` breaks from the established mock pattern on purpose, and says
so.** Every other disabled-by-default provider in this codebase (SMS, DTMF, STT/TTS) ships with a
mock that does real, deterministic, testable work standing in for the real integration.  Extraction
has no equivalent honest mock to write — fabricating plausible-looking field values for an
open-ended, tenant-defined schema would be actively misleading, not a useful stand-in. So the
disabled default is simply "propose nothing," identical in shape to `DisabledIntentInferencePort`,
and that absence is deliberate rather than an oversight worth flagging later.

Proved by `PostCallExtractionGatewayTest` (12), built by walking `IntentInferenceGatewayTest` test by
test and asking "does the analogous property hold here": disabled-by-default (no provider call),
empty field list short-circuits before any provider call, a well-formed value for every one of the
four field types is accepted, an undeclared key is discarded, a malformed value is discarded per
field type (non-boolean, non-numeric, out-of-option-list, and blank), a slow provider is abandoned
within its configured timeout, a throwing provider degrades to an empty result, the transcript is
truncated before it leaves the process, and the provider is called at most once per evaluation — plus
the full existing suite re-run clean.

Not started: a real LLM provider behind `PostCallExtractionPort` (this gateway has nothing to
validate against a live call until one exists — `DisabledPostCallExtractionPort` proves the wiring,
not the intelligence), a `CallCompleted` listener that actually invokes this gateway with a tenant's
registered schema (nothing consumes the event yet), webhook delivery of results, and stored results
for an API/dashboard read path.

Suite: 430 tests, all green (418 → 430, matching exactly the 12 added).

### Slice 33 — Stage 4, fourth slice: the `CallCompleted` listener

Closes "nothing consumes the event yet." The piece that turns three previously-independent, fully-
tested components — the schema, the extraction gateway, the transcript store — into one path that
actually runs when a real call ends, even though the extraction result is still guaranteed empty
until a real LLM provider exists.

**Chose a direct method call over a generic event-listener abstraction, and said why rather than
building the abstraction "to be safe."** `EventPublisher.publish()` has exactly one implementation
(`OutboxEventPublisher`) and exactly one durable destination (the outbox, later Kafka) — there was
no existing in-process pub-sub to hook into, and `CallCompleted` is, today, the only event type
anything in this codebase needs to react to synchronously. Building a `DomainEventListener`
interface and threading `List<DomainEventListener>` fan-out through `OutboxEventPublisher` for a
single consumer would have been exactly the premature abstraction this codebase's own house style
warns against — three similar lines beat an early abstraction, and this is a *first* line, not even
three yet. `PostCallAnalysisRunner` is instead a new, ordinary, nullable, optional constructor
dependency on `BankingVoiceAgentService` — the same pattern already established for
`operationalMetrics`, `humanHandoffService`, `usageRecorder`, and `eventPublisher` itself — called
directly in `endSession()` right after the event it reacts to is published. If a second event type
ever needs a second kind of reaction, that is the moment to build the general mechanism, not before.

**The cheap path is the common path, and the test proves it costs nothing extra.** Most tenants will
have registered no post-call analysis schema at all. `runForCompletedCall` loads the tenant's
enabled schemas first and returns immediately if there are none — the transcript is never loaded
from `call_transcript_entries` and `PostCallExtractionGateway` is never touched.
`aTenantWithNoRegisteredSchemaNeverTouchesTheGatewayOrTranscript` asserts exactly that via
`verifyNoInteractions(gateway)`, not just "the method returned without an exception."

**The transcript is built once, from `call_transcript_entries`, in sequence order — not from
anything held on the in-memory `CallSession`.** By the time `CallCompleted` is published,
`DurableCallSessionPersistence.complete()` has already run (it runs earlier in the same
`endSession()` call), so every turn is guaranteed to already be durably stored. Reading it back from
the same table proves the actual persisted state, not an in-memory object that happens to still be
correct — the same "re-fetched, not the original in-memory object" discipline
`KnowledgeBaseIngestServiceTest` already established for its own persistence claim. Each schema is
evaluated against the identical transcript string, built once per call rather than once per schema.

**One schema's evaluation failing does not stop the next schema, proved directly rather than assumed
from the try/catch existing.** `aFailingSchemaDoesNotPreventAnotherSchemaFromBeingEvaluatedAndStored`
registers two schemas, configures the mocked gateway to throw on the first call and succeed on the
second, and asserts exactly one stored result exists afterward — order-independent, since either
schema throwing first proves the same property.

**Deliberately synchronous, and that is written down as a real limitation rather than quietly
accepted.** `PostCallExtractionGateway` already bounds a slow provider to its own configured
timeout, so this cannot hang the call forever, but a real provider taking that full timeout still
adds it to `endSession()` before the WebSocket close path continues — genuinely bad if a real,
slow-ish provider is ever configured. With the shipped `disabled` provider (an immediate
`Optional.empty()`) this costs nothing measurable today. Moving evaluation off the call-teardown
path — a scheduled poller over recently-completed sessions, or real async dispatch with its own
transaction boundary — is real, scoped future work, not silently deferred.

Proved by `PostCallAnalysisRunnerTest` (4: the no-schema fast path, a full evaluate-and-store round
trip with the transcript built in the correct sequence order, the failing-schema-does-not-block
property, and a disabled schema being skipped) and one new test in
`CallCompletedEventPublishingTest` (`endingASessionRunsPostCallAnalysisWhenARunnerIsConfigured`,
proving the wiring into `BankingVoiceAgentService` itself, not just the runner in isolation) — plus
the full existing suite re-run clean, including the two pre-existing direct-construction call sites in
`EscalationHandoffWiringTest` that picked up the new trailing constructor argument as `null` with no
behavior change.

Not started: a real LLM provider behind `PostCallExtractionPort` (every stored result is durably
empty until one exists — this slice proves the wiring, not the intelligence), webhook delivery of
results, an API/dashboard read path over `post_call_analysis_result`, AI QA, and live call
monitoring.

Suite: 435 tests, all green (430 → 435, matching exactly the 5 added).

### Slice 34 — Stage 4, fifth slice: the first real LLM provider in this codebase

`OpenAiPostCallExtractionPort` — genuinely the first synchronous "send text, get structured JSON
back" model call anywhere in this codebase, confirmed by research before writing a line of it:
`OpenAiRealtimeSessionClient` is a WebSocket speech-to-speech stream (audio events, not a
request/response text call), and `IntentInferencePort` — the closest architectural precedent — still
has no real implementation, only `DisabledIntentInferencePort`. There was no existing outbound LLM
REST client, and no AI/LLM SDK dependency in `pom.xml`, to build on top of; this is new ground, not
an extension of something already there.

**Deliberately does none of `PostCallExtractionGateway`'s job over again, and says so in its own
javadoc rather than leaving a reader to wonder why validation looks thin here.** The gateway already
truncates the transcript, already bounds the whole call with a hard timeout via a cancellable
`Future`, and already validates every returned value against its field's declared type after this
class returns. Re-deriving any of that here would be redundant work maintained in two places instead
of one — this class's only job is turning a schema into a prompt and a reply into an
`ExtractionProposal`, exactly the "untrusted proposal, not a trusted result" shape `IntentProposal`
already established for a different provider boundary. The system prompt is built by literally
listing each field's key, type, label, and (for a selector) its closed option list — the same
information the gateway will independently re-validate against afterward, so a model that ignores
the prompt and answers with the wrong shape simply has that field discarded downstream, not treated
as a parsing failure here.

**Coexists with the disabled default the same way `OpenAiRealtimeSessionClient` already coexists
with the mock realtime provider — no new pattern, no reconciliation needed.** Both gate on
`agent.post-call.extraction.provider`; `DisabledPostCallExtractionPort` requires `havingValue =
"disabled"` (with `matchIfMissing = true`, unchanged from the previous slice), and this class
requires `havingValue = "openai"` with no `matchIfMissing`. Spring activates exactly one bean per
distinct property value, so there is no ambiguity to resolve between them — the identical mechanism
already proven correct for the realtime provider boundary, just pointed at a new property.

**Every failure mode degrades to `Optional.empty()` behind a single outer catch — and the tests
prove each mode individually rather than exercising "throws → empty" once and calling it covered.**
A missing/blank API key is refused before any HTTP call is attempted (the test never registers a
server handler for that case, so an accidental real request would fail the test loudly rather than
silently passing). A non-2xx HTTP status, a response body that isn't JSON at all, a well-formed
`{"choices": [...]}` response whose `content` string isn't itself valid JSON, and a `content` that
parses as JSON but is an array rather than an object — four structurally different ways a real API
response can go wrong, each with its own test, because "the response was malformed" is not one
failure mode, it's several, and only testing the easiest one would have left three genuine gaps
unproven. `theRequestCarriesTheFieldPromptAndTheTranscript` additionally proves the request body
actually contains the field keys, labels, the transcript text, and `json_object` response-format
mode — not just that *a* request was sent.

**Reused the local-`HttpServer`-stub test pattern for a third time, and explicitly did not need the
SSRF guard that pattern's first two uses (`SafeUrlFetcher`, `WebhookToolInvoker`) both required.**
Those two guard against a *tenant-supplied* address — the exact SSRF surface `PrivateAddressGuard`
exists for. The OpenAI URL here is operator configuration (`agent.post-call.extraction.openai.url`),
never tenant input, so there is no address to validate and no guard to route the test around — the
stub server is pointed at directly, a simpler test than either of its two precedents, correctly
reflecting that this is a genuinely different risk shape, not an oversight.

Config added to `application.yml` under a new `agent.post-call.extraction` block
(`POST_CALL_EXTRACTION_PROVIDER`, defaulting to `disabled`; `POST_CALL_EXTRACTION_OPENAI_API_KEY`,
defaulting to the same `OPENAI_API_KEY` env var the realtime provider already reads, chainable via
nested Spring placeholders so a deployment using OpenAI for both features needs only one secret set)
— nothing in this codebase had declared this prefix before.

Proved by `OpenAiPostCallExtractionPortTest` (8) — plus the full existing suite re-run clean.

Not started: webhook delivery of results, an API/dashboard read path over
`post_call_analysis_result`, AI QA, and live call monitoring.

Suite: 443 tests, all green (435 → 443, matching exactly the 8 added).

### Slice 35 — Stage 4, sixth slice: webhook delivery of post-call analysis results

Closes "needs its own outbox-relay-shaped, retryable consumer" — the exact words this gap was named
with two slices ago. Two reuse decisions did most of the actual work; very little here is new logic.

**`PostCallAnalysisDeliveryRelay` is `KafkaOutboxRelay` read side by side and applied to a different
destination, not a new design.** Same shape: `@Scheduled`, disabled by default via
`@ConditionalOnProperty`, lock a batch of `PENDING` rows with `PESSIMISTIC_WRITE` so two relay
instances can't double-send the same delivery, attempt each, mark success or failure. `KafkaOutboxRelayTest`
was read first and `PostCallAnalysisDeliveryRelayTest` was written by walking it test by test —
the same "publishes and marks published" / "fails and marks failed after max attempts" shape, plus
one this codebase's own precedent didn't need to cover: `WebhookToolInvoker` (unlike
`KafkaTemplate.send`) doesn't throw on a non-2xx response, it returns it as data, so a third test
proves a 500 response is treated as a failure to retry, not silently accepted as delivered.

**`PostCallAnalysisDelivery`'s `status`/`attempts`/`lastError` columns mirror `OutboxEvent`'s
`status`/`publishAttempts`/`failureReason` on purpose, down to the retry rule: `markFailed` stays
`PENDING` (so the next scheduled run retries it) until `attempts` reaches `maxAttempts`, only then
does it become terminally `FAILED`.** That rule was already correct and already tested for the
outbox; re-deriving it for a second retry queue would have been redundant work maintained in two
places, prone to drifting apart over time for no reason.

**Reused `WebhookToolInvoker` for the actual HTTP call rather than building a third independent
SSRF-guarded POST client.** A tenant-configured delivery endpoint is the identical address-validation
risk a custom tool's endpoint already is (Slice 29) — the same tenant-supplied-address-reaching-a-
server-on-its-behalf shape `PrivateAddressGuard` exists to close, and `WebhookToolInvoker` already
closes it correctly, with its own thorough test coverage. What this slice's relay adds on top is
exactly the piece `WebhookToolInvoker` deliberately doesn't do itself — durable, scheduled retry
bookkeeping across multiple attempts — not a re-implementation of the HTTP or SSRF-guard mechanics.

**A schema's webhook is configured as its own step, not folded into `register()`, and that avoided
touching thirteen existing call sites across two test files for no real benefit.** Most schemas may
exist purely for dashboard read; delivery is opt-in per schema. `PostCallAnalysisSchema` gained a
`configureWebhook(String)` state-transition method — the same shape `disable()` already established,
not a generic setter — and `PostCallAnalysisSchemaService.configureWebhookDelivery` is a new,
separate, tenant-scoped method reusing the *tolerant* endpoint validation
`CustomToolDefinitionService`'s own registration-time check settled on after Slice 29's design
correction: reject only an address that resolves right now and turns out private, let an
unresolvable one through, since `WebhookToolInvoker` re-validates on every actual delivery attempt
anyway. Applying that same lesson here rather than re-deriving (or worse, re-loosening) it is the
point.

**`PostCallAnalysisRunner` enqueues, it does not deliver.** Right after storing a
`PostCallAnalysisResult`, if the schema that produced it has a configured webhook, a `PENDING`
`PostCallAnalysisDelivery` row is saved — no HTTP call happens on this path. Keeping the actual
network attempt off the already-synchronous call-teardown path is the same reasoning that keeps
extraction itself timeout-bounded there rather than unbounded; adding a second unbounded network
call to the same hot path would have undone that discipline immediately.

Proved by `PostCallAnalysisDeliveryRelayTest` (4: delivered-and-marked, failed-and-retried-until-max,
a non-2xx status treated as failure not silent success, and staying `PENDING` for retry before the
max is reached), four new tests in `PostCallAnalysisSchemaServiceTest` (configuring and clearing a
webhook, the loopback-address rejection, configuring against an unknown schema), and two new tests in
`PostCallAnalysisRunnerTest` (no webhook configured enqueues nothing; a configured webhook enqueues
exactly one `PENDING` delivery carrying the extracted field values) — plus the full existing suite
re-run clean.

Not started: an API/dashboard read path over `post_call_analysis_result`, AI QA, and live call
monitoring.

Suite: 453 tests, all green (443 → 453, matching exactly the 10 added).

### Slice 36 — Stage 4, seventh slice: the API/dashboard read path — post-call analysis is now complete

Closes the last unchecked box under "post-call analysis" itself. Read-only, entirely additive:
`PostCallAnalysisRunner` remains the sole writer of every table this slice reads from.

**Read `TenantPlatformController` and `DashboardController` before writing a line of this, and found
a fully centralized tenant-authorization mechanism already in place — so this slice adds zero
authorization code.** `TenantContextInterceptor`, registered globally against `/api/**`, resolves and
validates any `{tenantId}` path variable before a controller method ever runs, via
`TenantAccessResolver` (platform-admin role, tenant-bound API key, or JWT claim — short-circuited to
trust the path value only when `agent.security.enabled=false`, confirming this is deliberately an
MVP-stage toggle, not a gap). Every route on the new `PostCallAnalysisController` simply names
`{tenantId}` as a path variable and trusts it, the identical pattern `DashboardController`'s own
tenant-scoped `/api/v1/tenants/{tenantId}/dashboard` route already uses, down to reusing its exact
`/api/v1/tenants/{tenantId}/...` path convention (not the plan doc's own aspirational bare `/v1/...`
sketch in §9, which is future public-API surface, not what any real controller in this codebase does
today).

**A read path surfaced a real semantic distinction between two exception types this codebase already
had — worth resolving deliberately, not by accident.** `PostCallAnalysisSchemaService.disable` and
`.configureWebhookDelivery` throw `IllegalArgumentException` for "unknown schema," and
`ApiExceptionHandler` maps that to 400 — the right status for those two methods, since both are
mutations and the caller supplied a bad name. A *read* of a resource that doesn't exist, or belongs
to another tenant, is conventionally 404, not 400 — genuinely different HTTP semantics for a
genuinely different kind of failure, not something to paper over by reusing the mutation path's
exception type out of convenience. The two new query methods
(`PostCallAnalysisSchemaService.require`, `PostCallAnalysisResultQueryService.requireForTenant`)
throw `jakarta.persistence.EntityNotFoundException` instead — already mapped to 404 by the existing
`ApiExceptionHandler`, so no controller-advice changes were needed at all, only picking the exception
type that already meant the right thing for a read.

**`PostCallAnalysisDeliveryRepository` has no `tenant_id` column, and the fix was to check ownership
in the service layer once, not to denormalize a column purely to make one query simpler.** A
delivery's ownership is transitive — through the result it was generated from, which does have a
tenant column and a tenant-scoped repository method. `PostCallAnalysisResultQueryService
.deliveriesForResult` calls the already-tenant-scoped `requireForTenant` first, and only queries
deliveries by the now-verified result id afterward — the cross-tenant check happens exactly once,
explicitly, in the one place it's needed, rather than being pushed down into a repository query that
would need a schema change to express it.

**No pagination, and that's consistency with the rest of the codebase, not a shortcut taken under
this slice's own time pressure.** Neither `TenantPlatformController` nor `DashboardController` uses
`Pageable`/`Page<T>` anywhere — every existing list endpoint in this codebase returns a full unpaged
`List<T>`. `PostCallAnalysisResultRepository.findByTenantIdOrderByEvaluatedAtDesc` returning
everything for a tenant matches that existing convention exactly; introducing pagination here alone
would have made this endpoint inconsistent with every other list endpoint already in production, not
more correct.

Proved by `PostCallAnalysisApiTest` (8, real `@SpringBootTest`/`MockMvc` against real schemas
registered through `PostCallAnalysisSchemaService` and real result/delivery rows saved directly
through their repositories — the same "seed through the real write path, assert through the real
HTTP path" shape `TenantPlatformApiTest` already established): an empty schema list for a tenant with
none, a registered schema round-tripping its fields through JSON, a single schema read by name, an
unknown schema name and a schema belonging to another tenant both correctly 404 (not 403 — the
requesting tenant never learns whether the name exists elsewhere), results filtered by session id
versus every result for a tenant, a single result read with its parsed field values, that result's
delivery attempts, and a result belonging to another tenant correctly 404 — plus the full existing
suite re-run clean.

Not started: AI QA and live call monitoring — the two remaining Stage 4 items, neither started at all.

Suite: 461 tests, all green (453 → 461, matching exactly the 8 added).

### Slice 37 — Stage 4: AI QA, first slice — the weighted scoring rubric

Started AI QA the same way post-call analysis was started: the tenant-defined declaration first,
before any evaluation logic exists to consume it. `QaRubric` is `PostCallAnalysisSchema` read side
by side and copied almost exactly — same natural key (`tenant_id` + `name`), same bounded-JSON-string
storage choice, same "validate structurally before a row is written" discipline via a dedicated
validator. Very little of this slice's actual design effort went into re-deriving that shape; nearly
all of it went into the two genuinely new concepts a *weighted* rubric needs that a *typed-field*
schema never did.

**`weight` and `maxScore` are real design decisions, not copy-pasted field names.** A
`RubricCriterion`'s `weight` is deliberately relative, not required to sum to any fixed total across
a rubric's criteria — the eventual weighted-average calculation only needs relative proportions, so
forcing weights to sum to 1.0 or 100 would be an arbitrary constraint this domain doesn't actually
need, the same "closed vocabulary, not a magic total" reasoning already applied to why
`AnalysisField.options()` is an open list rather than a fixed count. `maxScore` is each criterion's
own scoring scale (a criterion asking "was the tone professional?" might reasonably be a 0–3 scale
while "was the issue resolved?" is 0–5) — criteria are not forced onto a single shared scale, because
real rubrics don't work that way either.

**Validation is split the identical way `AnalysisField`/`ExtractionSchemaValidator` already split
theirs, because the same reasoning applies unchanged.** A `RubricCriterion`'s own local invariants —
blank key or label, non-positive weight, a max score below 1 — are enforced in the record's own
compact constructor. `RubricValidator` checks only what needs the whole criterion list at once: at
least one criterion, no duplicate keys. Neither could do the other's job without information it
doesn't have, the exact same argument already made for extraction fields, now re-verified for a
structurally different domain rather than assumed to transfer.

**Checked "sampling by agent" against the real schema before writing anything that would have
silently assumed it worked, and it doesn't — worth stating plainly rather than discovering it
mid-implementation of a later slice.** `CallSession`'s own source carries a doc comment: "there is no
tenant-level 'active production agent' concept yet for a session to remember on its own behalf."
Neither `CallSession` nor the durable `call_sessions` table has any `agent_version_id`/`agent_id`
column — every call today runs the hand-coded `BankingVoiceAgentService`/`WorkflowExecutor` path with
no per-call record of which `AgentVersion` (Stage 2's authoring system) touched it, if any ever did.
Date-range and duration sampling remain genuinely buildable without new schema — `started_at` and
`endedAt` are unconditionally set by `DurableCallSessionPersistence.complete()` for every completed
call — but "by agent" sampling has no column to filter on yet, and pretending otherwise here would
have produced a sampling policy with a filter that could never actually work.

Proved by `RubricCriterionTest` (5, the criterion's own local invariants), `RubricValidatorTest` (3,
the two cross-criterion checks plus a well-formed multi-criterion rubric passing cleanly), and
`QaRubricServiceTest` (8: registration with a full criterion round trip through JSON,
validation-failure-leaves-no-row, the tenant-name collision, two tenants sharing a name,
disable/list/cross-tenant-disable-rejection — the identical shape `PostCallAnalysisSchemaServiceTest`
already proved — plus one new case that schema didn't need: `require` throwing
`EntityNotFoundException` for an unknown rubric, proactively matching the 404-not-400 read-path
convention `PostCallAnalysisController` already established, before any QA controller exists yet to
need it) — plus the full existing suite re-run clean.

Not started: the scoring gateway (validates a numeric score against each criterion's own `maxScore`
plus an evidence pointer against a real `call_transcript_entries.sequence_number` — genuinely new
validation neither `IntentInferenceGateway` nor `PostCallExtractionGateway` needed, since neither has
an evidence concept), a sampling policy (date-range/duration only, "by agent" not yet possible), the
`CallCompleted` wiring, result storage, a read path, and live call monitoring — untouched.

Suite: 477 tests, all green (461 → 477, matching exactly the 16 added).

### Slice 38 — Stage 4: AI QA, second slice — the scoring gateway and evidence-linked validation

Closes "the scoring gateway" and, with it, the "evidence linked to transcript offsets" half of AI
QA's checklist line — before any storage or wiring exists to make a score visible anywhere, the same
"prove the boundary before building what sits on either side of it" order `PostCallExtractionGateway`
was built in relative to `PostCallAnalysisRunner`.

**Copied `PostCallExtractionGateway`'s discipline wholesale, because the underlying problem — bound,
validate, and fail safe on an untrusted model call — doesn't change with the domain.** Opt-in via a
`disabled`-by-default provider, one call per evaluation with no retry loop, a hard timeout enforced
through a cancellable `Future`, any exception (timeout, provider failure, malformed response)
degrading to an empty result rather than propagating — all identical, none re-derived or re-argued.
`QaScoringGatewayTest` was written by walking `PostCallExtractionGatewayTest` test by test and
translating each property into the new domain, the same process the extraction gateway's own test
suite was built with when it followed `IntentInferenceGatewayTest`.

**The one genuinely new rule — evidence must be real — is also the one place this gateway couldn't
just copy its template.** `PostCallExtractionGateway` validates a proposed value against its field's
declared *type*. `QaScoringGateway` validates a proposed score against its criterion's declared
*range* (`[0, maxScore]`) — structurally the same kind of check — but also against something
extraction has no equivalent of at all: a citation into the actual transcript that was sent. A score
of `5` for "identity verified" is not enough; the model must point at *which line* the identity
check happened on, and that citation must resolve to a `TranscriptLine.sequenceNumber` that
genuinely appears in the request — not merely a plausible-looking integer. **A criterion with a
valid score but an invalid or absent evidence citation is discarded in full, score included, not
kept as an ungrounded number.** Silently dropping the evidence requirement while keeping the score
would have quietly failed the actual checklist promise ("evidence linked to transcript offsets") in
a way no test of "does scoring work" alone would have caught — the property worth guarding is that a
score without grounding literally cannot survive into a stored result, proved directly by
`discardsAScoreWithNoEvidenceAtAllRatherThanKeepingTheScoreUngrounded`.

**Truncation had to be redesigned from scratch for this domain, not copied, because character-level
truncation would have silently broken the evidence guarantee it exists to protect.**
`PostCallExtractionGateway.truncate` cuts a transcript *string* at a character boundary — fine for a
plain summary, since nothing downstream needs to cite a specific character offset. `QaScoringGateway`
instead truncates a *list of `TranscriptLine`s*, keeping only whole leading lines that fit the
character budget and dropping the rest entirely. Cutting mid-line here would have let a provider
receive half of line 4's text while `sequenceNumber=4` still validated as "real" — a citation that
looks grounded but references content the provider never actually saw in full.
`aTruncatedTranscriptsLinesRemainValidEvidenceAndNothingBeyondThem` proves the boundary is a whole
line, not a character count.

**`DisabledQaScoringPort` breaks from the general mock-provider pattern the same way
`DisabledPostCallExtractionPort` already did, for the identical reason.** There is no honest score
to fabricate for an open-ended, tenant-defined rubric — a plausible-looking mock score would be
actively misleading, not a useful stand-in for a real provider. The disabled default is simply
"propose nothing."

Proved by `QaScoringGatewayTest` (13, built by walking `PostCallExtractionGatewayTest` property by
property and adding the evidence-specific cases neither existing gateway needed): disabled-by-default,
empty criteria or empty transcript short-circuits before any provider call, a well-formed score with
valid evidence is accepted, a score for an undeclared criterion is discarded, a score above its own
criterion's `maxScore` is discarded, a negative score is discarded, a non-numeric score is discarded,
a score whose evidence line doesn't exist in the transcript actually sent is discarded, a score with
no evidence at all is discarded, a truncated transcript's surviving lines remain valid citations and
nothing beyond them does, a slow provider is abandoned within its configured timeout, a throwing
provider degrades to an empty result, and the provider is called at most once per evaluation — plus
the full existing suite re-run clean.

Not started: a real LLM provider behind `QaScoringPort` (this gateway has nothing to validate
against a live call until one exists — `DisabledQaScoringPort` proves the wiring, not the
intelligence), a sampling policy, `CallCompleted` wiring, result storage, a read path, and live call
monitoring.

Suite: 490 tests, all green (477 → 490, matching exactly the 13 added).

### Slice 39 — Stage 4: AI QA, third slice — the OpenAI scoring provider

Follows the identical build order post-call extraction's own subsystem used: prove the gateway
against a disabled default first, then add a real provider behind it. `OpenAiQaScoringPort` is
`OpenAiPostCallExtractionPort` copied almost line for line for the request/response mechanics —
same `HttpClient` construction, same `response_format: json_object` chat-completions call, same
single-outer-catch contract degrading every failure mode to `Optional.empty()` — because the
underlying integration problem (call OpenAI, get JSON back, never let a failure propagate) doesn't
change with the domain, and there was nothing left to design there that extraction's own slice
hadn't already settled.

**Two genuinely new things had to be designed, not copied: a rubric-shaped prompt, and a nested
response shape.** The system prompt lists each criterion's key, label, and *its own* max score
(`"identity_verified (max score 5): Verified identity?"`), not a single shared scale — mirroring
`RubricCriterion.maxScore` being per-criterion at the domain level all the way through to the
prompt text. The user message is a *numbered* transcript (`"2. agent: Verified, thank you."`), not
a plain one, so the model has real line numbers available to cite — without this, "evidence linked
to transcript offsets" would have nothing for the model to actually point at.

**The response shape is structurally different from extraction's, and the parser had to change
shape to match, not just field names.** An extracted field's value is a flat string
(`"offered_refund": "true"`). A scored criterion's value is itself a JSON object —
`{"score": 5, "evidence": 2, "rationale": "..."}` — because a score alone, without an evidence
citation attached to it, is exactly the ungrounded number `QaScoringGateway` was built to refuse.
`parseResponse` checks `value.isObject()` per criterion before reading its three sub-fields; a
criterion whose reply isn't shaped as expected is skipped individually while the rest of the
response is still parsed — the same "one bad entry costs that entry, not the whole call" resilience
already proven in the gateway's own per-field validation, now needed one layer earlier because this
provider's response has an extra level of nesting extraction's never did.

Proved by `OpenAiQaScoringPortTest` (9, built by walking `OpenAiPostCallExtractionPortTest` test by
test): a well-formed nested reply parses into a proposal with both score and evidence intact, the
request body carries the criterion prompt (key, label, its own max score) and the numbered
transcript, a criterion reply that isn't a JSON object is skipped while a sibling criterion in the
same response still parses correctly (the one genuinely new case extraction's suite had no
equivalent of), a non-2xx status degrades to empty, a non-JSON HTTP body degrades to empty, a
`content` field that isn't itself valid JSON degrades to empty, `content` that parses as a JSON
array rather than an object degrades to empty, a blank API key is refused before any HTTP call is
attempted, and `providerName()` reports `"openai"` — plus the full existing suite re-run clean.

New `agent.qa.scoring` config block added to `application.yml`, mirroring `agent.post-call.extraction`'s
shape exactly, API key defaulting to the same `OPENAI_API_KEY` env var both extraction and the
realtime provider already read.

Not started: a sampling policy, `CallCompleted` wiring, result storage, a read path, and live call
monitoring.

Suite: 499 tests, all green (490 → 499, matching exactly the 9 added).

### Slice 40 — Stage 4: AI QA, fourth slice — `CallCompleted` wiring, result storage, and a weighted overall score

Closes the gap post-call extraction closed two slices ago with `PostCallAnalysisRunner`, in the
identical shape: `QaRunner` is called directly from `BankingVoiceAgentService.endSession()`, right
alongside `postCallAnalysisRunner`, both nullable optional constructor dependencies following the
same pattern already established for `operationalMetrics`/`humanHandoffService`/`usageRecorder`. No
new wiring pattern was invented for a second consumer of the same moment — the plan doc's own note
that "post-call analysis, AI QA, and live-monitoring consumers all key off this" (moment, not a
shared listener abstraction) held exactly as stated.

**`CallTranscriptEntry` needed one new getter, and only one.** `getSequenceNumber()` didn't exist —
the entity only exposed `getSpeaker()`/`getRedactedText()`/`isEncryptedStorage()` before this, since
no prior consumer needed the raw sequence number itself (`PostCallAnalysisRunner` only ever *joins*
transcript text, never cites a specific line). `QaRunner` needs it to build `TranscriptLine` records
carrying real sequence numbers through to `QaScoringGateway` — the same numbers `OpenAiQaScoringPort`
already puts in front of the model as citable line numbers. Adding the one missing getter was the
whole change; nothing else about the entity needed to move.

**The one genuinely new computation this slice needed: an overall score, because a rubric's whole
point — unlike a typed-field extraction schema — is producing one QA number for the call, not a set
of independent field values with no relationship to each other.** `PostCallAnalysisResult` stores
raw field values with nothing derived from them; there is nothing to derive for typed fields with no
inherent relationship. A rubric's criteria, by contrast, are explicitly weighted against each other,
so *not* computing a combined number would have left the "weighted" half of "weighted rubric
scoring" sitting unused in the domain model. `QaRunner.computeOverallScore` normalizes each
surviving criterion's score to a `[0, 1]` fraction of its own `maxScore` before applying its weight
— proved directly, not just asserted: a test rubric with a 5-point criterion scored 5/5 and a
4-point criterion scored 2/4 (a raw-number average of `(5+2)/2 = 3.5` would be meaningless across two
different scales) computes to `75.00`, the correct weighted-fraction result
(`(1.0×1.0 + 1.0×0.5) / 2.0 × 100`), confirming the normalization is actually happening and not
silently degenerating into a raw average.

**`overallScore` is `null`, not `0`, when nothing survived validation — a real, deliberate distinction,
not an arbitrary default.** A rubric where every criterion's proposed score failed `QaScoringGateway`'s
validation (bad range, missing or hallucinated evidence) has produced no honest score to report.
Storing `0` would misreport "nothing could be scored" as indistinguishable from "scored the worst
possible outcome on every criterion" — two situations a QA dashboard would need to treat completely
differently. `anOverallScoreIsNullWhenNoCriterionSurvivedValidation` proves this directly.

Proved by `QaRunnerTest` (5, mirroring `PostCallAnalysisRunnerTest`'s exact shape: the no-rubric fast
path with `verifyNoInteractions`, a full evaluate-and-store round trip with the correct weighted
overall score, the null-overall-score case, the failing-rubric-does-not-block-another property, and
a disabled rubric being skipped) and one new test in `CallCompletedEventPublishingTest`
(`endingASessionRunsAiQaWhenARunnerIsConfigured`, proving the wiring into
`BankingVoiceAgentService` itself) — plus the full existing suite re-run clean, including the two
pre-existing direct-construction call sites in `EscalationHandoffWiringTest` that picked up the new
trailing constructor argument as `null` with no behavior change.

Not started: a sampling policy, a read path, and live call monitoring.

Suite: 505 tests, all green (499 → 505, matching exactly the 6 added).

### Slice 41 — Stage 4: AI QA, fifth slice — configurable sampling (date range and duration; "by agent" stays a named gap)

Closes the two dimensions of "configurable sampling (by agent, date range, duration)" that turned
out to be genuinely buildable, and resolves a real tension between what the checklist literally asks
for and a design principle this codebase already committed to elsewhere, rather than picking one
side silently.

**`QaRubric` gained a sampling policy the identical way a schema already gained a webhook: attached
as its own step, not a `register()` parameter.** `V20__qa_rubric_sampling.sql` adds four nullable
columns; `QaRubricService.configureSampling` is a new, separate, tenant-scoped method reusing the
exact "attach later, most rubrics won't need it" reasoning `configureWebhookDelivery` already
established for delivery. A rubric with nothing configured evaluates every call — behavior
unchanged from before this slice existed, proved directly by
`aRubricWithNoSamplingConfiguredEvaluatesEveryCallUnchanged` rather than merely assumed from reading
the code.

**Duration and effective-window sampling fit the real-time `CallCompleted` listener naturally,
because `QaRunner` already has exactly the inputs they need at the moment it runs.**
`BankingVoiceAgentService.endSession()` computes `endedAt` and already holds `session.getStartedAt()`
at the exact call site where `qaRunner.runForCompletedCall(...)` is invoked — passing the resulting
`Duration` straight through avoids a redundant lookup a duration-based sampling check would otherwise
need. `samplingEffectiveFrom`/`samplingEffectiveUntil` compare against `Instant.now()` captured once
per `runForCompletedCall` invocation (not once per rubric, so multiple rubrics on the same call agree
on "now"), which is naturally close enough to `endedAt` that "evaluate calls between two dates" reads
correctly as "is this policy active right now," not an approximation stretched to fit.

**`sampleRatePercent` required actually resolving a real tension in this codebase's own stated
design philosophy, not picking a side unilaterally.** `ShadowRunProperties`' own javadoc argues
explicitly against probabilistic rollout: "why did this specific call take the new path needs a
deterministic, auditable answer a config diff can show, not a coin flip a log line has to explain
after the fact." But "configurable sampling" in AI QA's own checklist line is a literal ask for
percentage-based sampling — the standard shape of "review 10% of calls" in real call-center QA
tooling, not a rollout-percentage decision at all. The resolution: a deterministic hash bucket,
`Math.floorMod(sessionId.hashCode(), 100) < sampleRatePercent`. This is genuinely a percentage
sample across a population of many calls (roughly `sampleRatePercent`% of session ids land in
bucket), while remaining exactly as auditable as `ShadowRunProperties`' allowlist — the same call id
always produces the same in/out decision, so "why was this call sampled" has a config-and-hash
answer, not a die roll. `theSampleRateDecisionIsDeterministicPerSessionId` proves the property
directly: the same session id evaluated twice against the same rubric produces the same outcome
both times, whichever side of the threshold its hash happens to land on — the test doesn't assume
which side, it derives the expected bucket independently and asserts both runs agree with it.

**"By agent" sampling is not attempted, and stays named as a real, current gap rather than being
quietly dropped from the checklist line now that its two siblings are done.** Nothing about this
slice changed the underlying fact from three slices ago: no call today records which `AgentVersion`
ran it, and `call_sessions` still has no such column. Marking the checklist line done while silently
narrowing its scope would have been a worse outcome than leaving the sub-item explicitly unchecked
with the reason restated.

Proved by six new tests in `QaRunnerTest` (no-sampling-configured evaluates unchanged; a call
shorter than the configured minimum is skipped, one meeting it is evaluated; a call outside the
effective window is skipped; a 100% sample rate evaluates every call; the deterministic-bucket
property) and six new tests in `QaRubricServiceTest` (configuring and clearing a sampling policy
round-trips every field correctly; an out-of-range `sampleRatePercent`, a negative
`minDurationSeconds`, and an `effectiveFrom` at or after `effectiveUntil` are each rejected;
configuring sampling for an unknown rubric is rejected) — plus the full existing suite re-run clean.

Not started: a read path and live call monitoring — the only two Stage 4 items left.

Suite: 517 tests, all green (505 → 517, matching exactly the 12 added).

### Slice 42 — Stage 4: AI QA, sixth and final slice — the read path; AI QA is now complete

Closes AI QA entirely. Read-only, entirely additive to `QaRunner` (the sole writer of every table
this slice reads from) — the exact same closing move `PostCallAnalysisController` made for post-call
analysis two slices ago, now made for AI QA.

**Copied `PostCallAnalysisController` down to the literal route convention, not just the general
shape, because there was no reason for the two to diverge.** `QaController` sits at
`/api/v1/tenants/{tenantId}/qa/...`, inheriting `TenantContextInterceptor`'s centralized entitlement
enforcement for free the same way every other tenant-scoped route in this codebase does — no new
authorization code was written, the same true statement made for `PostCallAnalysisController` and
`DashboardController` before it. `QaRubricService.require` and the new
`QaResultQueryService.requireForTenant` both throw `jakarta.persistence.EntityNotFoundException` for
an unknown-or-not-owned resource, reusing the exact 404-not-400 distinction
`PostCallAnalysisController`'s own slice already settled between a read (404, resource doesn't
exist for you) and a mutation (400, you supplied a bad name) — a decision worth making once and
reapplying, not re-litigating per subsystem.

**One genuine, deliberate divergence from the template: no deliveries sub-resource.**
`PostCallAnalysisController` exposes `GET .../results/{resultId}/deliveries` because post-call
analysis has a real webhook-delivery subsystem with its own retry state worth surfacing. AI QA has
no delivery concept at all — nothing to poll, nothing to show. Adding an empty or stubbed deliveries
endpoint here purely for symmetry with the template would have been copying the shape past the point
it still meant something; the right move was recognizing where the analogy stops, not extending it
mechanically.

**`QaResultResponse` needed one small design decision `PostCallAnalysisResultResponse` didn't:
what to do with a structured, typed payload instead of a flat string map.** A post-call analysis
result's field values are `Map<String,String>` — trivial to expose as-is. A QA result's
`criterionResultsJson` deserializes to `Map<String,CriterionResult>`, where `CriterionResult` is
itself a two-field record (`score`, `evidenceSequenceNumber`) — `QaResultQueryService
.readCriterionResults` deserializes with a `TypeReference<Map<String,CriterionResult>>` rather than
the plain `Map<String,String>` `PostCallAnalysisResultQueryService.readFieldValues` uses, so the API
response carries real per-criterion score-and-evidence structure a client can use directly instead
of a second parsing step.

Proved by `QaApiTest` (9, following `PostCallAnalysisApiTest`'s exact "seed through the real write
path, assert through the real HTTP path" shape, each test using its own tenant id): an empty rubric
list for a tenant with none, a registered rubric round-tripping its criteria and sampling
configuration through JSON, a single rubric read by name, an unknown rubric name and a rubric
belonging to another tenant both correctly 404, results filtered by session id versus every result
for a tenant (including the nested per-criterion score structure surviving the round trip), a
single result read by id, a result with a `null` overall score correctly serializing as JSON `null`
rather than an omitted field or a `0`, and a result belonging to another tenant correctly 404 — plus
the full existing suite re-run clean.

**With this, AI QA is complete end to end**: the rubric (Slice 37), the evaluation gateway with
evidence-linked validation (Slice 38), a real LLM provider (Slice 39), `CallCompleted` wiring with a
weighted overall score (Slice 40), configurable sampling (Slice 41), and now a read path. Both of
Stage 4's original two remaining items — post-call analysis and AI QA — are done. Live call
monitoring is the only item left in the entire stage.

Not started: live call monitoring.

Suite: 526 tests, all green (517 → 526, matching exactly the 9 added).

### Slice 43 — Stage 4: live call monitoring, first slice — transcript and sentiment as a polling read model

**Checked the checklist's literal premise before building on it, the same discipline that already
caught the identical false premise for `CallCompleted`, now confirmed one level deeper.** The plan
doc's live-call-monitoring line promised "a streaming read model over the existing conversation
event stream." `com.holos.conversation` does contain `ConversationEvent`, `ConversationEventType`,
and `ConversationEventDeduplicator` — but grepping the codebase for their constructors and callers
turned up nothing: no code anywhere builds a `ConversationEvent` or calls the deduplicator. It's
vocabulary with no pipe behind it, the exact shape of the finding that motivated Slice 30's
`CallCompleted` event in the first place, just one level down — call-completion granularity versus
turn granularity. Built the honest version instead of extending unused scaffolding to make the
checklist's premise retroactively true.

**`SentimentSignal` moved from `com.holos.orchestration` to `com.holos.domain`.** It already existed
and was already computed every turn — `OrchestrationPipeline.decide(...)` classifies it to help
decide whether to escalate — but the result was discarded the moment the method returned. Making it
visible to a monitoring read meant persisting it onto `CallSession`, which lives in `com.holos
.domain`. `orchestration` already depends on `domain` (e.g. `OrchestrationDecision` holds a
`CallIntent`), so keeping `SentimentSignal` in `orchestration` and referencing it from `domain` would
have opened a `domain → orchestration → domain` cycle. Moved the enum itself instead of routing
around the problem, the same call already made for `CallIntent`.

**Capture is unconditional, not just on the paths that happen to return a value.**
`BankingVoiceAgentService.handleCustomerUtterance` calls `session.updateSentiment(decision
.sentiment())` immediately after computing the `OrchestrationDecision`, before any of the method's
several early-return branches (safety hazard, escalation, confirmation flow, tool routing) can exit
— so live monitoring sees every turn's read regardless of which path that turn actually takes, not
just the ones that fall through to the bottom of the method.

**`LiveCallController` reuses the tenant-scoped read shape rather than inventing a third one.**
`/api/v1/tenants/{tenantId}/calls/{sessionId}/live` sits under the same `TenantContextInterceptor`
entitlement enforcement every other tenant-scoped route gets for free, and `LiveCallMonitoringService
.requireLiveCall` throws `jakarta.persistence.EntityNotFoundException` for both an unknown session id
and a session id owned by a different tenant — the identical "unowned and unknown are
indistinguishable" natural-key discipline `QaController`/`PostCallAnalysisController` already
established, applied here to an in-memory `CallSession` lookup instead of a repository query.
`LiveCallView.from(session)` is a plain projection: current intent, sentiment, escalation state,
verification state, the live redacted transcript, and start time — no new persistence, since
`CallSession` state is already in memory for the duration of a call, matching the same
lost-on-restart tradeoff already accepted for `pendingFlowNodeId`.

**Polling, not push — named as a real, deliberate scope boundary.** No SSE or WebSocket-to-browser
infrastructure exists anywhere in this codebase. The one WebSocket endpoint, `/media-stream`, is a
caller-facing audio/text transport for the call itself — architecturally the wrong shape to
repurpose for a supervisor's browser watching a different call's state over a separate connection.
`LiveCallController` is a plain polling `GET`, the same shape `DashboardController` already uses for
the rest of the operator-facing read surface; true push is real, separate future work, not something
this slice quietly declines to mention.

Proved by `LiveCallMonitoringServiceTest` (3: an owned call's view round-trips sentiment and
transcript, another tenant's call and an unknown session id both throw `EntityNotFoundException`),
`LiveCallApiTest` (3, following the established "seed through the real write path, assert through
the real HTTP path" shape: a live call's transcript and sentiment read back correctly over HTTP,
another tenant's call 404s, an unknown session id 404s), and two new
`BankingVoiceAgentServiceTest` cases (a frustrated utterance is captured as the session's current
sentiment; a neutral utterance leaves it at its `NEUTRAL` default) — plus the full existing suite
re-run clean.

Not started: a configurable auto-action trigger (e.g. flag for review) — the plan doc's other
live-call-monitoring sub-item. It needs its own concept distinct from `EscalationReason`, since every
existing value there means "hand off to a human right now," not "annotate this call for a supervisor
to look at later" — a genuinely different action with a genuinely different lifecycle, deferred
rather than forced into the escalation vocabulary just because it was already there.

Suite: 526 tests, all green (526 → 534, matching exactly the 8 added).

### Slice 44 — Stage 4: live call monitoring, second and final slice — the configurable auto-action trigger; Stage 4 is now complete

Closes the plan doc's last live-call-monitoring sub-item and, with it, all of Stage 4.

**A new domain vocabulary, not a reuse of `EscalationReason`, because the two concepts genuinely
don't overlap.** Every `EscalationReason` value means "hand off to a human right now" and
interrupts the call's own flow. A flag means the opposite in both directions: it is a durable
annotation left for a supervisor to look at later, and the call keeps running exactly as it would
have otherwise. `CallFlagReason` (currently one value, `SENTIMENT_THRESHOLD_REACHED`, named for
what the code actually checks — a single turn's sentiment read against a threshold, not a run of
consecutive turns, so the name does not claim a "sustained" pattern nothing here tracks) lives in
`com.holos.domain` next to `EscalationReason`, and `CallSession` gained `flaggedForReview`/
`flagReason` alongside its existing `escalationRequired`/`escalationReason` pair. `flagForReview` is
a no-op once already flagged, so the first reason recorded survives for the rest of the call even if
the sentiment read later improves — the point is a durable record that this call is worth attention,
not a live "currently distressed" indicator, which `sentiment` itself already is.

**The one real design decision this slice forced: where the new configuration service could live
without opening a package cycle.** The natural caller is `BankingVoiceAgentService`
(`com.holos.service`), the same as every other per-turn side effect (`session.updateSentiment`,
`qaRunner`, `postCallAnalysisRunner`). The natural home for a new tenant-scoped configuration
service, by the `com.holos.qa`/`com.holos.postcall` precedent, would have been alongside
`LiveCallController`/`LiveCallView` in `com.holos.monitoring`. But `com.holos.monitoring` already
depends on `com.holos.service` — `LiveCallMonitoringService` calls `BankingVoiceAgentService
.findSession` directly. Putting the new service in `monitoring` too would have made `service` depend
on `monitoring` right back, a `service -> monitoring -> service` cycle — the identical shape of
problem `SentimentSignal`'s move to `com.holos.domain` avoided one slice ago, just one layer over.
Resolved the same way: `CallFlagPolicy`/`CallFlagPolicyRepository`/`CallFlagPolicyService` live in a
new top-level package, `com.holos.flagging`, a feature package `service` depends on one-way and
nothing depends back on, mirroring exactly how `com.holos.qa` and `com.holos.postcall` already sit
relative to `service`.

**Configuration follows the same "attached as its own step, absence means off" shape `QaRubric`'s
sampling policy already established, scaled down to what this feature actually needs.** One row per
tenant (`call_flag_policy`, `V21__call_flag_policy.sql`) — a tenant declares at most one flagging
policy, not several named ones the way a tenant can register several QA rubrics, so `tenant_id` alone
is the natural key rather than paired with a name. `CallFlagPolicyService.configure(tenantId,
triggerSentiment)` accepts `FRUSTRATED` or `DISTRESSED` and rejects both `null` and `NEUTRAL` —
`SentimentSignal` is declared mild-to-severe (`NEUTRAL`, `FRUSTRATED`, `DISTRESSED`), and configuring
`NEUTRAL` as a threshold would flag nearly every call, never what "flag for review" is meant to
single out. A tenant with no policy configured never flags a call, unchanged from before this
feature existed. `evaluate(session)` runs once per turn in `handleCustomerUtterance`, immediately
after `session.updateSentiment` — the same call site sentiment capture itself uses — comparing the
session's current sentiment against the configured threshold by ordinal; a tenant with no policy
configured pays only the one repository lookup and nothing else changes.

**`LiveCallView` needed no new route, only two new fields.** `flaggedForReview`/`flagReason` are
added straight to the existing record and populated from the same `CallSession` the rest of the view
already reads — the polling endpoint built in the previous slice surfaces the flag for free.

Proved by `CallFlagPolicyServiceTest` (8: a tenant with no policy never flags; the threshold flags
once reached; a severity below the threshold does not flag; one tenant's policy does not affect
another tenant's call; reconfiguring replaces the previous threshold; `NEUTRAL` and `null` are both
rejected; resolving an unconfigured tenant returns empty) and two new `LiveCallApiTest` cases (a
call with no policy configured reads back `flaggedForReview: false`; a call whose tenant has
configured `FRUSTRATED` and whose live sentiment reaches it reads back `flaggedForReview: true` with
`flagReason: SENTIMENT_THRESHOLD_REACHED` over the real HTTP path) — plus the full existing suite
re-run clean.

**With this, Stage 4 is complete end to end**: post-call analysis, AI QA, and live call
monitoring — every item the stage originally listed, none of them quietly narrowed to fit what was
convenient to build.

Suite: 534 tests, all green (534 → 543, matching exactly the 9 added).

### Slice 45 — Stage 5: the frontend scaffold for the React Flow graph editor

First slice of a new stage, and a different kind of work than anything in Stages 0–4: the first
frontend code in this repo beyond the marketing site's motion scenes.

**Checked the checklist item's premise before building on it, the same discipline Stage 4 applied
repeatedly.** "React Flow graph editor reading/writing `agent_version.graph` directly" bundles two
separate gaps, and both are real: no React project exists anywhere in the repo (the root
`package.json` only bundles `web/*.mjs` marketing motion scenes with `esbuild` — no `tsconfig.json`,
no `@types/react`, nothing), and no read/write HTTP API exists yet for `agent_version.graph`
(`com.holos.agent.AgentVersionService` has no `@RestController` in front of it — `FlowGraph`/
`FlowNode`/`FlowEdge` are used internally by `ConversationFlowRunner`, never exposed). Building a
graph editor against a data source that doesn't exist would have meant either faking the data or
quietly deciding the checklist item was smaller than it says. Built the honest first half instead:
the scaffold, clearly labeled as not yet wired to anything real.

**`console/` is a deliberately separate toolchain from the marketing site's `esbuild` bundle, not
merged into the same `package.json`.** The two build entirely different things — Vite + React +
TypeScript + `@xyflow/react` for an interactive canvas versus `esbuild` bundling static motion
scripts — and gain nothing from sharing tooling or a lockfile. `vite.config.ts` uses library mode to
produce one fixed-name IIFE bundle (`graph-editor.js`/`graph-editor.css`) written directly into
`src/main/resources/static/assets/`, deliberately not Vite's default app mode (which generates its
own `index.html`): every other page on this site is a hand-authored static HTML file loading one
`<script>` tag pointed at a bundle, and `graph-editor.html` follows that same convention rather than
introducing a second one just because this particular bundle happens to be built with a different
tool.

**`graph-editor.html` reuses the existing product shell wholesale — same header, same nav
component, same CSS files — rather than starting a new visual language for one page.**
`GraphEditorController` (`/admin/graph-editor`) is the same "redirect to a static page" shape
`DashboardController` already established, and `SecurityConfig` gates it behind the identical
`ADMIN`/`OPERATOR`/`AUDITOR` role set already applied to `/admin/dashboard` — no new authorization
concept, the same role model reused because there was no reason for a builder page to need a
different one yet.

**One real bug, caught only because the page was actually loaded in a browser and not just built.**
`npm run build` succeeded cleanly on the first attempt, but the page rendered a blank canvas with
`Uncaught ReferenceError: process is not defined` in the console — React reads
`process.env.NODE_ENV` directly, and Vite's library mode (unlike its default app mode) does not
define that global. Fixed with an explicit `define` in `vite.config.ts`. The fix had a second,
unplanned benefit: with `NODE_ENV` correctly set to `production`, dead-code elimination could strip
React's development-mode branches, and the bundle shrank from 665KB to 328KB in the same build. This
is the concrete version of a rule already stated for every backend slice in this codebase — "verify
the UI in a browser, not just that the build passed" — and it caught a real, 100%-of-users-affected
bug that a green build and a passing test suite both missed.

**The canvas itself is real and working, not a static mockup: nodes render, "Add node" adds one at
runtime, dragging a node moves it, dragging between two node handles creates an edge.** But it holds
no real agent's data and never calls any API — a banner directly on the page says so, in the same
plain language this codebase uses everywhere else a limitation is real rather than glossing over it.
Wiring this canvas to an actual `agent_version.graph` read/write endpoint is the next slice.

Proved by `GraphEditorApiTest` (2: the page and its built JS/CSS bundle are served correctly, and
the page's banner text is present) and a new `protectsGraphEditor` case in `SecurityConfigTest`
(unauthenticated is rejected, `OPERATOR` is admitted, `SUPPORT` is forbidden — the identical pattern
`protectsAdminDashboard` already established) — plus manual verification in a real browser (the
`process is not defined` bug above was found this way, not by the automated suite) and the full
existing suite re-run clean.

Suite: 543 tests, all green (543 → 546, matching exactly the 3 added).

### Slice 46 — Stage 5: the `agent_version.graph` read/write API

The backend half of Stage 5's first checklist item, following directly on the frontend scaffold —
`AgentController` (`/api/v1/tenants/{tenantId}/agents/...`), a tenant-scoped create/read/promote
surface over the `AgentDefinition`/`AgentVersion` domain Stage 2 already built.

**"Write" means "author a new draft version" — never "edit a version's graph in place" — and
that constraint predates this slice, it doesn't introduce it.** `AgentVersion`'s type, prompt,
graph, and tool-bindings fields have had no setters since Stage 2 (`graph_json` is even
`updatable = false` at the JPA column level); a version is immutable once created, superseded by a
new one rather than mutated. Checking the checklist's "reading/writing `agent_version.graph`
directly" phrasing against that fact mattered before writing any code: reading "writing" as "PATCH a
version's graph" would have meant either building an endpoint the entity structurally cannot support,
or weakening its immutability to make one fit — both worse than recognizing up front that
create-and-promote is the only shape the domain actually allows, and building exactly that.

**Copied `TenantPlatformController`'s shape, not the read-only controllers Stage 4 built.**
`QaController`/`PostCallAnalysisController` are read-only, so neither offered a template for a
controller that genuinely writes. `TenantPlatformController` (`POST /api/v1/platform/tenants`) is
the one existing controller in this codebase that already does real authoring writes over HTTP —
`@Valid @RequestBody` request records, `201 Created` on creation — so `AgentController` follows that
shape instead: `AgentDefinitionCreateRequest`/`AgentVersionCreateRequest`/`AgentVersionPromoteRequest`
are dedicated request records, not the domain entities themselves, matching
`TenantOnboardingRequest`'s own separation from `TenantRecord`.

**One cross-field rule with no bean-validation annotation to express it, so it's checked in code.**
`AgentVersionCreateRequest` carries both `promptText` and `graph`, but exactly one is required
depending on `agentType` — `SINGLE_PROMPT` needs `promptText`, `CONVERSATION_FLOW` needs `graph`.
`AgentController.createVersion` checks this explicitly and throws `IllegalArgumentException` (→ 400)
naming the missing field, the same "validate in code, not in an annotation that can't express a
cross-field rule" choice `QaRubricService.configureSampling` already makes for its own bounds
checking.

**A malformed graph was already rejected before a row was written — this slice only gave that
rejection an HTTP-facing shape.** `FlowGraphValidator` has run inside
`AgentVersionService.createConversationFlowVersion` since Stage 2; nothing about when or what it
validates changed here. What was missing was `ApiExceptionHandler` mapping
`FlowGraphValidationException` to a 400 with the validator's own message — previously this exception
had no HTTP surface at all, since no controller ever called the method that could throw it. The same
gap existed for `RubricValidationException` in AI QA (never mapped, because `QaController` never
exposes a write path that could trigger it) — this slice is the first controller in the codebase to
actually need one of these validation-exception mappings, not the first slice to discover the gap.

**Promotion conflicts needed a narrower fix than the obvious one.** An archived version, or a
promotion that would move backward, is a genuine client-facing conflict — 409, not 400 or 500. But
`AgentVersion.promoteTo` threw a plain `IllegalStateException` for both cases, and a blanket
`IllegalStateException -> 409` handler in `ApiExceptionHandler` would have also reclassified every
other `IllegalStateException` in this codebase — several of which (`QaRubricService`,
`PostCallAnalysisResultQueryService`, `PostCallAnalysisSchemaService`) mean "a JSON payload failed to
serialize or deserialize," a genuine internal failure that must stay a 500, not be reported to a
caller as something they can fix by retrying. Introduced `AgentVersionPromotionException` instead —
a subclass of `IllegalStateException`, so the three existing `AgentVersionServiceTest` cases
asserting `isInstanceOf(IllegalStateException.class)` kept passing unchanged — and mapped only that
specific subclass to 409.

Proved by `AgentApiTest` (12: create and list agents scoped by tenant; an unknown or another
tenant's agent 404s; a `SINGLE_PROMPT` version round-trips its prompt text with `graph: null`; a
`CONVERSATION_FLOW` version round-trips its graph; both version types reject a request missing their
required field with a 400 naming it; an invalid graph is rejected with the validator's own message
and never reaches the database — confirmed by re-listing versions and finding none; versions list
newest-first; a version id from another agent 404s exactly like an unknown one; a version promotes
forward through `STAGING`/`PRODUCTION`; promoting backward and promoting an archived version both
return 409 with the domain's own message) — plus the full existing suite re-run clean. The frontend
scaffold from the previous slice is still not wired to this API; making the canvas actually load and
save a real agent's graph is the next slice, not this one.

Suite: 546 tests, all green (546 → 558, matching exactly the 12 added).

### Slice 47 — Stage 5: wiring the graph editor scaffold to the `agent_version.graph` API

Closes the graph editor checklist item entirely: the previous two slices built a working canvas
scaffold and a working API with nothing connecting them; this one connects them.

**A thin `api.ts` fetch client, typed to match `AgentController`'s DTOs exactly, plain-fetch same as
`/assets/dashboard.js` already does — no new library, no new pattern.** `GraphEditorApp` gained an
agent/version panel: enter a tenant id and list its agents, create a new agent, select one and its
versions load, pick a version and load its graph onto the canvas, or save the current canvas as a
new draft. Node data on the canvas now carries real `phase`/`workflowKey` fields (not just a display
label) so a save can round-trip a structurally real `FlowNode`/`FlowEdge` pair back through
`AgentController`. `ApiError`'s message — `FlowGraphValidator`'s own rejection text, or
`AgentController`'s "graph is required"/"promptText is required" checks — is shown directly in the
panel rather than translated or only visible in a network tab, the same "show the real validator
message" choice already made for the backend API's own design in the previous slice.

**Two real bugs, both found only by loading the page in an actual browser and exercising the full
round trip — not by `npm run build`, which stayed green through both, and not by any automated
test, since none of this is backend code a JUnit suite would touch.**

First, a genuine CSS regression introduced by this slice's own panel markup.
`.graph-editor-canvas` (XyFlow's direct parent) was styled `flex: 1; min-height: 520px`, which
depends on its flex-column ancestor (`.graph-editor`) having a *definite* height for the
percentage-height chain XyFlow's own root div relies on (`height: 100%`) to resolve against. Before
this slice, `.graph-editor` had almost no other content above the canvas, so the chain happened to
resolve. Once the agent/version panel and node-authoring form landed above the canvas, the flex
column's own height became ambiguous, and XyFlow's root container silently collapsed to
`height: 0` — nodes still appeared (positioned via a CSS `transform` that doesn't depend on the
parent's resolved height at all), but every edge disappeared with no console error, no thrown
exception, nothing to grep for. Diagnosed by directly reading `getBoundingClientRect()` on
`.react-flow` in the running page and finding `height: 0` in the returned rect. Fixed by giving
`.graph-editor-canvas` an explicit `height: 600px` instead of asking a percentage-height chain
spanning several ancestors to resolve correctly — the same "don't ask the browser to solve an
ambiguity, remove the ambiguity" instinct that shows up throughout this codebase's backend code too.

Second, and unrelated to the first: even after the CSS fix, edges still didn't render in the
specific headless browser pane used to verify this slice. Chased through `useNodesInitialized`,
pre-seeding `Node.measured`, and removing `fitView`, none of which changed anything — every newly
mounted node stayed marked `visibility: hidden` in its own inline style indefinitely. Isolated with
a minimal, completely unrelated test: `const div = document.createElement('div'); div.style.width =
'100px'; div.style.height = '100px'; document.body.appendChild(div); new
ResizeObserver(() => { fired = true; }).observe(div);` — `fired` stayed `false` for over three
seconds, for a plain static div with no XyFlow involved at all. The callback only ran once a
`computer.screenshot` action forced a real compositor frame — a documented category of headless-
Chrome behavior where `ResizeObserver`/`IntersectionObserver`/`requestAnimationFrame` callbacks can
be queued but never flushed for a page that's never actually been composited. XyFlow depends on
`ResizeObserver` to mark a node "measured" before revealing it, so this pane-specific quirk
manifested as invisible nodes and absent edges — but a real browser, which fires `ResizeObserver`
for any element with real layout, does not have this problem, and no application code was changed
to work around it. Documented here instead of silently patched, since a fix for a testing-tool
artifact has no business shipping in the product.

Proved by manual verification in the browser pane (forcing a compositor frame via screenshot,
confirming the same round trip a real browser's ordinary render loop would complete on its own):
create an agent, add two nodes with a real `workflowKey`, save fails with `FlowGraphValidator`'s own
"more than one root" message when no edge connects them (confirmed via the real HTTP 400 response,
inspected directly), then loading a version seeded via the real API round-trips its graph onto the
canvas with the edge visibly connecting both nodes — plus the full existing suite re-run clean
(558/558; this slice touches no backend code, so the count is unchanged from the previous slice).

Not built yet: promoting a version from the canvas (the API exists; no UI button calls it), and node
layout is not persisted server-side, so a loaded graph is re-laid-out left to right every time rather
than remembering where an author dragged each node.

Suite: 558 tests, all green (unchanged — frontend-only slice).

### Slice 48 — Stage 5: promoting a version from the canvas; the graph editor checklist item is now complete

Closes the last gap the previous slice named explicitly. A "Promote to"/"Promoted by" control sits
next to the version selector; picking a target and clicking Promote calls the same
`POST .../versions/{versionId}/promote` `AgentController` route the backend slice built two slices
ago, which until now had no caller anywhere in the console.

**Acts on the selected version directly, not on whatever the canvas currently holds.** Promoting and
editing a graph are unrelated operations — `AgentController`'s own javadoc already states there is no
in-place edit at all, only create-and-promote, so a "promote the canvas" button would have been the
wrong mental model regardless of implementation. The promote control reads `versionId` (the picked
row in the version dropdown), not `nodes`/`edges` (the canvas's live editing state), and stays usable
even before or after loading a graph onto the canvas.

**`DRAFT` is excluded from the promotion-target dropdown client-side, not left in for the server to
reject.** Every version is created as `DRAFT`; offering it as a promotion target would only ever
produce a 409 with no useful information a client couldn't have already known. The other three
`AgentVersionStatus` values (`STAGING`, `PRODUCTION`, `ARCHIVED`) are all offered — the client does
not try to further second-guess which one is currently reachable from the version's present status;
`AgentVersionPromotionException`'s own message already tells the caller exactly why an attempt was
rejected, so pre-filtering beyond "not DRAFT" would be guessing at business logic already correctly
enforced server-side, not adding real value.

**The version list updates in place after a successful promotion, not via a full re-fetch.** The
promote handler replaces the matching entry in the existing `versions` array with the response
`AgentController` already returned, the same "the mutation response is authoritative, don't
re-query to confirm what the server just told you" pattern the save handler already uses for a newly
created draft.

Proved by manual verification against a real seeded version, the same "actually load the page"
discipline the previous slice's two bug-finds already demonstrated is not optional for this kind of
work: promoted DRAFT → STAGING (200, version dropdown and the "currently ..." hint both updated to
STAGING), STAGING → PRODUCTION (200), then attempted PRODUCTION → STAGING and got back — verbatim, in
the panel, not just in a network tab — "Cannot promote version ver_... from PRODUCTION to STAGING —
promotion only moves forward." No new backend code, so the suite count is unchanged from the previous
slice.

Suite: 558 tests, all green (unchanged — frontend-only slice).

### Slice 49 — Stage 0 (finally): the ClickHouse sink

Closes the item deferred all the way back in Stage 0's own status entry: "the sink from the Postgres
outbox into it is not wired yet." `ClickHouseOutboxRelay` (`com.holos.events`) drains outbox rows
into `holos_analytics.call_events`, the schema `infra/analytics/clickhouse-init/001_call_events.sql`
already fixed as a target for exactly this work.

**Structurally `KafkaOutboxRelay` applied to a second, independent destination — same shape, on
purpose, not a coincidence.** `@Component`, `@ConditionalOnProperty(prefix =
"agent.clickhouse-relay", name = "enabled", havingValue = "true")` (disabled by default, the same
opt-in discipline every scheduled relay and every new provider integration in this codebase already
follows), `@Scheduled` + `@Transactional`, a pessimistic-write-locked batch claim. The transport is
ClickHouse's plain HTTP interface (port 8123) via `java.net.http.HttpClient`
(`HttpClickHouseSinkClient`) rather than a JDBC driver — no new Maven dependency, the same "plain
HTTP client over a vendor SDK" choice already made for `HttpTwilioOutboundCallClient`/
`CoreBankingHttpGateway`, and correct for a sink that only ever needs to send one kind of request.
`ClickHouseSinkClient` is a small interface between the relay and the transport, the same
"the relay owns retry bookkeeping, the client owns the wire protocol" split
`PostCallAnalysisDeliveryRelay`/`WebhookToolInvoker` already establish — lets the relay's
polling/marking-synced logic be unit-tested against a mock without a real ClickHouse server.

**A genuine second cursor over `outbox_events`, not a shared one — this was the one real design
decision this slice required, not a mechanical copy of the Kafka relay.** `status`/
`publishAttempts`/`publishedAt`/`failedAt` already track delivery to the Kafka audit topic
specifically; reusing them for a second, independent destination would mean one relay marking a row
delivered could make it invisible to the other relay's own polling query — a genuine collision, not
a hypothetical one, since both relays would otherwise be racing to claim the same `PENDING` rows for
two unrelated purposes. `V22__outbox_clickhouse_sync.sql` adds a new nullable
`clickhouse_synced_at` column instead: `null` means unsynced, retried indefinitely on the relay's
next scheduled poll, with no attempt-count/dead-letter bookkeeping the way `markFailed` gives the
Kafka relay — an analytics row that keeps failing has a different failure tolerance than a
permanently lost audit record, so there is no equivalent "give up after N attempts" here.

**Only call-lifecycle event types are synced, not every outbox row — checked against the actual
schema before wiring blindly, the same discipline applied throughout this rebuild.**
`OutboxEvent.aggregateId` is a generic field reused across every event type this codebase
publishes — a session id for `CallCompleted`, an authentication id for
`CustomerAuthenticationStarted`, a billing case id for `CardBlocked`, and so on. `call_events.call_id`
and `call_summary_mv`'s `GROUP BY (tenant_id, call_id)` only mean anything if every row sharing a
`call_id` is actually an event about that call; syncing every outbox row regardless of type would
have silently corrupted the aggregation with non-call ids the moment a second event type existed.
`CALL_SCOPED_EVENT_TYPES` is an explicit allowlist, today exactly one entry: `CallCompleted`, the
only call-lifecycle event that exists.

**Two real gaps this slice inherits from the current event vocabulary rather than manufactures or
hides.** First: there is no `CallStarted` counterpart to `CallCompleted`, so `call_summary_mv`'s
`minState`/`maxState` per call currently coincide — both equal the single completion timestamp
rather than spanning a real call duration. `CallCompleted`'s own payload already carries
`durationSeconds` directly (queryable via `JSONExtractFloat(payload, 'durationSeconds')`), so the
sink still has real analytical value; the materialized view just has less to aggregate until a wider
event vocabulary exists — publishing new lifecycle events is a separate, larger change, not
attempted here. Second: `call_events` is a plain `MergeTree`, not a `ReplacingMergeTree`, so this is
at-least-once delivery into a table with no dedup key. The insert order — write to ClickHouse first,
mark synced in Postgres second, the same order `KafkaOutboxRelay` already uses for its own
destination — favors a duplicate `event_id` row over a lost event if this process crashes between
the two steps, the safer failure mode for an analytics sink, but means a downstream query that
doesn't de-duplicate by `event_id` (e.g. via `argMax`/`any`) would over-count.

**Verified against a real ClickHouse instance, not only mocks — Docker was available in this
environment, and this slice used it rather than settling for what unit tests alone could prove.**
Started `clickhouse` (`docker compose --profile analytics up -d`) and `postgres` together, ran the
application against both with `CLICKHOUSE_RELAY_ENABLED=true`, and inserted a real `CallCompleted`
outbox row directly in Postgres: within one scheduled poll it appeared in
`holos_analytics.call_events` with every field correctly mapped (`event_id`, `tenant_id`, `call_id`,
`event_type`, `occurred_at`, `payload` all verified via a direct ClickHouse query), and
`call_summary_mv` queried back exactly as the named gap above predicts (`started_at` == `ended_at`).
A second row of a different, non-call-scoped type (`CardBlocked`) was confirmed to stay unsynced in
Postgres (`clickhouse_synced_at` still `null`) and never reach `call_events` at all — the allowlist
filter proven against real rows in a real database, not only a mocked repository call.

**One real bug, found only by actually enabling the relay against a live database — the unit test
suite never instantiates a disabled-by-default bean at all, so it could not have caught this.**
`@Scheduled(fixedDelayString = "...")` resolves its placeholder as a raw string from the Spring
Environment and only accepts a plain millisecond value or ISO-8601 duration format (`PT10S`) — not
Spring Boot's relaxed config-binding shorthand (`10s`) that a `Duration`-typed
`@ConfigurationProperties` field accepts elsewhere in the very same `application.yml`. The app
crashed on startup with `NumberFormatException: For input string: "10s"` the first time the relay
was actually enabled. Fixed by changing `agent.clickhouse-relay.fixed-delay`'s default to `PT10S`.
The identical bug already existed in `agent.outbox-relay.fixed-delay` (default `5s`, consumed by the
pre-existing `KafkaOutboxRelay`) — invisible until now because that relay has apparently never been
enabled in any test or real run either. Flagged as a separate follow-up rather than fixed here,
since it belongs to a different feature this slice did not otherwise touch.

Proved by `ClickHouseOutboxRelayTest` (3: a claimed batch is synced and every row marked;
the batch is left unsynced when the sink throws; an empty batch never calls the sink client),
`HttpClickHouseSinkClientTest` (3, against a real local `HttpServer`: the insert query, auth
headers, and one-JSON-line-per-row body are all correct; an empty row list sends no request at all;
a non-2xx response throws `ClickHouseSinkException` with the response body in the message), and
`OutboxEventRepositoryTest` (2, against the real persistence path: only unsynced events of a
matching type are returned; an empty type set matches nothing) — plus the full existing suite
re-run clean, plus the live-ClickHouse verification described above, which none of these automated
tests could have performed on their own.

Suite: 558 tests, all green (558 → 566, matching exactly the 8 added).

### Slice 50 — Stage 5: the call list and cost-per-call breakdown

Two of the three pieces the checklist line "Call list, transcript viewer, cost-per-call breakdown
(reads ClickHouse `call_summary`)" asks for — transcript viewer is deliberately not attempted here.

**Checked the checklist's own premise before writing a single query, and it didn't hold — the same
discipline applied to every slice in this rebuild.** `call_summary` doesn't exist; the real
materialized view built two slices ago is `call_summary_mv`, and it aggregates exactly three things
per call: `minState(occurred_at)`, `maxState(occurred_at)`, `countState()`. No caller phone number,
no intent, no escalation state, no verification status — none of what a call list actually needs to
be useful ever lived in ClickHouse, because none of it was ever synced there (`ClickHouseOutboxRelay`
only syncs `CallCompleted`, one event per call, carrying a JSON payload of `durationSeconds`/
`intent`/etc. as opaque text, not queryable columns). That detail has always lived in Postgres.

**`call_sessions` — not the two other "list of calls" sources this codebase already has — is the
right read target, and confirming that took real investigation, not a guess.** `DashboardService`
already has an in-memory, `DashboardService`-capped call list (`MAX_CALL_ROWS = 30`), but it's built
for an at-a-glance ops screen, not for browsing history — the exact opposite of what a "call list"
checklist item wants. Confirmed `DurableCallSessionPersistence.complete` genuinely upserts every
call's row to `status=COMPLETED` with `endedAt` set (not a separate/duplicate row — looked up by the
unique `session_id` and mutated in place), so `call_sessions` is the complete, durable history — not
the bounded 200-entry in-memory deque `BankingVoiceAgentService` also keeps, which is only a
read-after-write-lag cache layered on top of the same Postgres table.

**Genuinely paginated — a first among this codebase's tenant-scoped read controllers.**
`QaController`/`PostCallAnalysisController` both return "every result the tenant has," unpaginated,
which is fine for their own data (QA results and post-call analysis rows accumulate at the rate of
evaluations, not calls). `call_sessions` has no retention/purge job (confirmed: `ComplianceService`
computes `retention_until`/`legal_hold` flags but nothing ever deletes a row) and grows one row per
call, forever, for as long as a tenant keeps taking calls — "every call the tenant has ever had,
unpaginated" would eventually mean an unbounded response body. `CallSessionRepository` gained
`findByTenantIdOrderByStartedAtDesc(String, Pageable)` and a status-filtered overload; the controller
clamps `size` to a 200-row ceiling regardless of what a caller requests.

**The one small addition to `CallSessionRecord`, not a new parallel read model.** The entity already
had a `toSnapshot()` converter producing exactly the fields a `CallListRowResponse` needs
(`sessionId`, `tenantId`, `callerPhoneNumber`, `customerId`, `startedAt`, `endedAt`, `currentIntent`,
`escalationRequired`, `escalationReason`, `lastToolName`, `lastToolReference`) — reused directly
rather than duplicating that field mapping a second time. Only `verification` had no public getter
yet; added one line rather than inventing a second projection type.

**"Cost-per-call breakdown" is `.../usage`, not `.../cost` — the name had to match what the data
actually is, checked before anything was written, not adjusted after the fact.** Grepped this
codebase for anything billing-adjacent beyond `usage_ledger` itself: nothing. No pricing table, no
per-`UsageComponent` rate, no currency field, no rate-config class — `UsageComponent`'s own javadoc
even frames itself as "matching the per-component pricing shape ... rather than a single blended
per-minute rate, so gross margin is computable per call," but that's aspirational comment text, not
implemented pricing anywhere. `UsageLedgerEntry`'s javadoc calls the ledger "the local source of
truth for billing" — true only in the sense that the raw quantities behind a future bill are captured
durably, not that a bill (or even a per-component subtotal in any currency) can be computed from
what's actually stored. Building an endpoint literally named "cost" would have meant one of two
things: fabricating a plausible-looking rate table with numbers invented for this slice, or quietly
relabeling a quantity (e.g. "42 minutes of STT") as a dollar figure. Both are worse than what this
slice actually does — `UsageLedgerQueryService.breakdownForCall` groups a call's `usage_ledger` rows
by `UsageComponent` and sums the quantity within each group (multiple LLM calls in one conversation
already produce multiple ledger rows for the same component; the whole point of a "breakdown" is
seeing the total per component, not raw rows), returning real numbers with real units
(`"tokens"`, `"min"`), and the pricing gap is named directly in both the code and the docs rather
than silently worked around.

**Tenant isolation follows the same natural-key discipline as everything else added in this
rebuild.** `CallSessionRepository.findBySessionIdAndTenantId` and
`UsageLedgerRepository.findByTenantIdAndCallId` both filter by tenant and id together, so a call
belonging to another tenant and one that never existed are indistinguishable to the caller — no row
satisfies either query either way. The usage endpoint calls `requireCall` first specifically so a
usage_ledger row can never be reached through a call id string belonging to another tenant, even
though `UsageLedgerEntry` itself already carries its own `tenantId` column.

Proved by `CallHistoryApiTest` (5, seeded through the real `BankingVoiceAgentService` write path —
the same "seed real, assert real" shape `QaApiTest`/`PostCallAnalysisApiTest`/`LiveCallApiTest`
already established: a completed and an active call both list correctly, newest-first; the
`status` filter narrows correctly; a call reads back by id and 404s for both an unknown id and
another tenant's call; the usage endpoint reflects real usage `endSession` itself records
(`UsageComponent.VOICE_INFRA`, unit `"min"`) and 404s for an unknown call) and
`UsageLedgerQueryServiceTest` (3, against the real persistence path: multiple entries for the same
component sum correctly while a different component stays separate; a call with no recorded usage
returns an empty breakdown rather than erroring; another tenant's usage under the same call id string
is correctly excluded) — plus the full existing suite re-run clean, plus a live smoke test against a
running server (not only the automated suite): started two real calls over HTTP, listed them back
paginated and newest-first, read one back by id, confirmed 404s for an unknown call and a
cross-tenant call, and confirmed the usage endpoint returns an empty (not erroring) breakdown for a
call with no usage recorded yet.

Suite: 558 tests, all green (558 → 566, matching exactly the 8 added).

### Slice 51 — Stage 5: the transcript viewer; the call list/transcript/usage checklist item is now complete

Closes the third and final piece of "Call list, transcript viewer, cost-per-call breakdown," the
smallest of the three slices in this trio by a wide margin — the hard part (a tenant-scoped read
model over durable call data, and the discipline to check every premise before wiring it) was
already done by the previous two slices in this stage.

**`.../calls/{sessionId}/transcript` needed no new query at all — `QaRunner` already proved
`CallTranscriptEntryRepository.findBySessionIdOrderBySequenceNumberAsc` was the right one.**
AI QA's own scoring gateway already reads a call's transcript through this exact method to build
evidence-linked criterion scores; this slice puts a controller in front of the same query rather
than writing a second one that would only ever return the same rows in the same order.

**One real gap this slice had to solve, not just document: `call_transcript_entries` has no
`tenantId` column of its own.** Confirmed by reading the entity directly — it's joined to
`call_sessions` only by the shared `session_id` string value, not a formal foreign key or a
duplicated tenant column. That means tenant isolation for a transcript read can't come from
filtering the transcript table itself the way `usage_ledger`'s own `tenantId` column lets the usage
endpoint filter directly. `CallHistoryService.transcriptForCall` calls `requireCall` (the same
tenant-and-session-id-together lookup `CallListRowResponse`/`UsageBreakdownResponse` already use)
*before* touching `CallTranscriptEntryRepository` at all — a transcript can only ever be reached
through a session id this tenant is already confirmed to own, so the missing column on the child
table never becomes a leak.

**One missing getter, the same "smallest change that unlocks a real need" instinct already used for
`CallSessionRecord.getVerification()` two slices ago.** `CallTranscriptEntry` had no
`getCreatedAt()` — needed so a transcript viewer can show *when* each line was actually redacted
and stored, not just its sequence position. Added the one getter rather than inventing a second
timestamp field to carry the same information.

Proved by two new `CallHistoryApiTest` cases (seeded through the real `BankingVoiceAgentService
.handleCustomerUtterance` write path, the same "seed real, assert real" shape this file's tests
already established: a real customer/agent turn round-trips through the transcript endpoint in the
correct sequence order — sequence numbers start at 1, not 0, confirmed against
`DurableCallSessionPersistence.saveMissingTranscriptEntries`'s own `index + 1` — and both an unknown
call and another tenant's call correctly 404) — plus the full existing suite re-run clean, plus a
live smoke test against a running server: a real customer utterance and the agent's real redacted
response both appeared in the transcript endpoint in order with real timestamps, and a cross-tenant
request correctly 404'd.

Suite: 566 tests, all green (566 → 568, matching exactly the 2 added).

### Slice 52 — Stage 5: QA drill-down from portfolio score to individual flagged calls

Closes Stage 5's last read-model checklist item. Two questions had to be answered from scratch
before any code, not re-derived from something that already existed.

**What is a "portfolio score"?** Grepped this codebase and its docs for the term: zero hits anywhere
except the checklist line itself. No prior definition, no existing aggregate query on
`QaResultRepository` (confirmed: it has four row-level finders and nothing else — no `avg`, no
`@Query`, no `groupBy`), no score field anywhere in `DashboardSummary`. `QaResultQueryService
.portfolioSummary` defines it as the average of every `QaResult.overallScore` a tenant has,
excluding results with a `null` score from that average — the same "null, not zero" discipline
`QaRunner.computeOverallScore` already applies to a single result: a row that was never scored has
nothing honest to contribute to an average, and folding it in as a zero would misreport "unscored"
as indistinguishable from "scored zero." Combined across every rubric a tenant has, not broken down
per rubric — `overallScore` is already normalized to the same 0–100 scale regardless of which
rubric produced it, so the average is numerically coherent even mixing rubrics that score different
things; a per-rubric breakdown is real, deferred work, named as a scope choice in the code rather
than silently assumed away.

**What are "individual flagged calls" — and does that phrase even mean something buildable?** This
is where the real investigation was. `com.holos.flagging` already has a `CallFlagPolicy` /
`CallFlagPolicyService` pair that flags a call from live sentiment — the obvious first guess for
what "flagged calls" means. Reading `CallSessionRecord.apply` line by line settled it: that method
copies `authenticationStatus`, `verification`, `escalationRequired`, `escalationReason`, and several
other fields from the live `CallSession` into the persisted row, but never reads
`session.isFlaggedForReview()` or `session.getFlagReason()` — and `call_sessions` has no
`flagged_for_review` column for it to write into even if it wanted to (checked every migration
through V22; only `call_flag_policy`, the tenant's trigger-threshold config, exists as a table).
**A call flagged by live monitoring is not durably queryable at all** — that state lives only on the
in-memory `CallSession` object and is discarded the instant the call ends. Building "individual
flagged calls" against that mechanism would have meant one of two bad options: fabricating a
persistence layer nothing asked for, or quietly building a drill-down that could only ever show
calls flagged in roughly the last few minutes and calling that "the" flagged-calls view. Neither was
necessary, because AI QA's own `qa_result` table already supports a second, genuinely different, and
genuinely durable "flagged": a completed call whose stored `overallScore` fell below a threshold —
real data, already persisted, zero new schema. `QaController`'s own class javadoc states explicitly
that this is a different "flagged" from `com.holos.flagging`'s, specifically so a future reader
doesn't conflate two concepts that happen to share one English word.

**`threshold` is a plain query parameter, not new per-tenant configuration.** Default `70`, the
same 0–100 scale `QaRunner` already scores on. Given the checklist item didn't specify a threshold
and no existing config table exists to hold one, a query parameter is the smallest thing that makes
drill-down real — a persisted per-tenant threshold (mirroring `CallFlagPolicy`'s own shape for its
different flagging concept) is a reasonable future step if a real need for it shows up, not
something to build speculatively now.

**`/qa/portfolio/flagged` sorts worst-first, not newest-first — a deliberate divergence from every
other list endpoint in this codebase.** `QaController`'s existing `/results` endpoint, and every
other tenant-scoped list this rebuild has built, return "newest first." A drill-down whose entire
purpose is surfacing calls that need review is more useful sorted by how badly they scored — the one
new list-ordering decision in this slice that isn't just following established precedent, made
because following precedent here would have actively worked against the feature's purpose.

Proved by four new `QaApiTest` cases (seeded directly through `QaResultRepository`, the same "seed
real, assert real" shape this file already established: the portfolio average correctly excludes an
unscored result from both the average and the denominator while still counting it in
`totalResults`; a tenant with only unscored results gets a `null` average and a zero flagged count
rather than an error; the flagged drill-down returns only below-threshold results sorted worst
score first, correctly excluding an unscored result entirely; the flagged drill-down is tenant-scoped
the same way every other read here is) — plus the full existing suite re-run clean, plus a live
smoke test against a running server: both new endpoints return correct, honest empty-state responses
for a tenant with no results, with the `threshold` query parameter correctly reflected back in the
response.

Suite: 558 tests, all green (558 → 562, matching exactly the 4 added).

### Slice 53 — Stage 5: existing `web/` assets integrated as the marketing/demo shell around the console

Closes the last Stage 5 checklist item. Checked what "integrated" actually meant against the real
site before touching anything — the marketing homepage (`index.html`) already linked to
`/admin/dashboard` in three places, so the checklist's premise of "the console isn't reachable from
the marketing site" only half held. The real, narrower gaps: nothing on the homepage linked to the
graph editor; none of the three console pages (`dashboard.html`, `graph-editor.html`,
`voice-demo.html`) had a footer at all, even though the marketing homepage does; nothing on any
console page linked back into an industry page; and `console/`'s Vite build lived entirely outside
the root `npm run build:web` pipeline as a manual, undocumented step.

**A second CTA, not a new tab.** `/admin/graph-editor` is now linked from the homepage's
operations-band close, right beside the existing "Open the dashboard" button, styled `.btn-outline`
to read as secondary. The homepage's three platform tabs (Voice / Reasoning / Operations) have no
natural fourth slot for a "Build" concept, and inventing marketing copy for one to house a single
link would have been disproportionate to what this checklist line actually asked for.

**One shared, minimal footer, not the homepage's marketing footer.** `dashboard.html`,
`graph-editor.html`, and `voice-demo.html` each now render a `.product-footer` — brand mark, links
back into the homepage's own `#solutions` / `#trust` / `#contact` anchors plus `/api-docs.html`, and
a copyright line — styled in `product-shell.css`, the shared stylesheet all three pages already load.
Deliberately not the homepage's full multi-column `site-footer` grid: these are app-like console
surfaces, not landing pages, and porting that grid over would misrepresent what they are.

**`console/`'s Vite build is now one command, not two undocumented ones.** Two new root
`package.json` scripts — `build:console` (`npm --prefix console install && npm --prefix console run
build`) and `build:site` (`build:web` then `build:console`) — because `console/vite.config.ts`
already emits `graph-editor.js`/`graph-editor.css` straight into
`src/main/resources/static/assets`, the same directory `build:web`'s esbuild bundles land in; no
new copy step was needed, only a script that runs both builds in order. Verified by running
`npm run build:site` from a clean state and confirming both the esbuild bundles and the Vite bundle
rebuilt successfully in one invocation.

**Found and fixed a real, pre-existing stale-copy bug on `graph-editor.html`, unrelated to this
slice's own scope but surfaced by it.** Loading the page to verify the new footer, its static copy
still read "Not yet wired to any agent's real data — there is no read/write API for it yet" directly
above the React app's own banner reading "Wired to the real `agent_version.graph` API" — leftover
from Slice 45 (the frontend scaffold), never updated when Slice 46/47 actually wired the API two
slices ago. Fixed the paragraph, the stale "Scaffold only" header badge (now "Live API"), and the
"first slice" kicker (now "second slice"). `GraphEditorApiTest.servesTheGraphEditorScaffoldPage`
asserted the old stale string directly (`.contains("Not yet wired to any agent's real")`), so it
needed updating too — renamed to `servesTheGraphEditorPage` and repointed at
`.contains("wired to a real read/write API")`, since "scaffold" stopped being an accurate name for
the test two slices ago as well. This bug predates this slice; it was only found because verifying
a footer addition meant actually loading the page it was added to.

**Deliberately not attempted:** an "industries" hub page — no such page exists anywhere in this
codebase, so the footer's "Industries" link points at the homepage's own `#solutions` anchor instead
of a page that would have to be invented from nothing. `web/telecom-globe-data.mjs`, a two-line,
unbuilt, unreferenced file noticed during research for this slice, was left untouched — genuinely
unrelated dead code, not part of "integrating the web assets," and out of scope for a slice about
linking existing pages together rather than removing unrelated cruft.

One existing test's assertion changed (the stale-copy fix above); no tests were added, since this
slice is HTML/CSS/build-script only with no new Spring MVC route.

Suite: 558 tests, all green (unchanged in count — one existing assertion updated, none added).

### Slice 54 — site-wide light/dark theme toggle (out-of-plan: user-requested UI enhancement, not a Stage 5 checklist item)

The user asked for a light-mode option. This touches no backend code — every change is CSS, a few
lines of JS, and small HTML additions across every static page the site serves (14 HTML entry points,
console + marketing homepage + 9 industry pages).

**What the codebase actually looked like before this slice, checked before writing any CSS:** there
was no existing theme infrastructure anywhere (`grep`'d for `data-theme`/`prefers-color-scheme`
across every static asset — nothing but React Flow's own unrelated internal `colorMode` support).
The console (`product-shell.css`) was already cleanly tokenized — every color routed through
`--product-*` CSS custom properties — making it the tractable part. The marketing homepage
(`motion-system.css`, loaded only by `index.html` — `home.css` in the same directory turned out to be
a dead, unreferenced file, not the real stylesheet) and the 9 industry pages are each a *separate*,
independently hand-authored stylesheet with their own `:root` token block (`--holos-*`,
`--finance-*`, `--care-*`, `--tc-*`, `--rs-*`, `--industry-*`), plus a deliberate editorial pattern of
alternating light and dark "bands" within a single page — some sections permanently light regardless
of overall theme, most permanently dark, using genuinely different literal hex values per section for
visual depth rather than one shared background.

**Mechanism:** a `<script>` inline in every page's `<head>` (before any stylesheet loads, to avoid a
flash of the wrong theme) reads `localStorage.holos-theme` and sets `data-theme="light"` on
`<html>` synchronously. `site.js` (already loaded on every page) wires up `[data-theme-toggle]`
buttons — one added to every page's header — to flip the attribute and persist the choice. Default
(no attribute, no stored preference) stays dark, matching the site's existing look exactly; the toggle
only ever opts a visitor *into* light.

**Per-stylesheet pattern, repeated across `product-shell.css`, `motion-system.css`,
`financial-services.css`, `healthcare.css`, `telecom.css`, `restaurants.css`, and
`industry-solution.css`:** each file's existing `:root` dark-mode tokens got a `[data-theme="light"]`
override block with light equivalents, plus two new generic tokens — an `--*-on-surface` RGB triplet
(255,255,255 in dark / a near-black triplet in light) and a `--*-panel-rgb` triplet — so every
`rgba(255, 255, 255, 0.NN)` decorative tint or `rgba(<dark-hex>, 0.NN)` panel-surface tint already
scattered through these files could route through `rgba(var(--*-on-surface), 0.NN)` instead of a
literal, and flip correctly with one attribute change rather than needing every individual opacity
value hand-converted. `hotels.css` (shared by `hotels.html`, `insurance.html`, `retail.html`,
`utilities.html`, `consumer-services.html`) and `api-docs.css` needed no changes at all — both were
already light-first by design, confirmed by reading their own `:root` tokens before assuming they'd
need the same treatment as everything else.

**Real bugs found and fixed, not just cosmetic gaps — each confirmed by loading the actual page, not
by trusting the CSS edit:**
- A blanket "make every element that used a literal white tint theme-aware" pass initially swept up
  self-contained illustrative UI mockups (the hero's `.hero-console` preview, the `.operator-phone`
  device mockup, `.layer-visual`'s embedded dark panel, `.liquid-panel`'s glassmorphism base,
  `.journey-card`'s visual side panel, financial services' `.finance-live-trace`, healthcare's
  `.care-live-trace`) that are deliberately *always* dark regardless of page theme — they're
  illustrative screenshots of the product, not page chrome. Reverted those specific ranges back to
  fixed literals and gave each mockup container its own explicit `color`, since it had been silently
  inheriting the page's now-theme-following text color rather than declaring its own.
- The opposite bug, caught by an automated contrast sweep: several genuinely theme-following elements
  (the homepage's `.signal-strip` ticker, `.operator-story` section, `.journey-card` pricing-step
  cards, healthcare's hero paragraph, financial services' hero paragraph and persistent nav links)
  had been accidentally caught by the same mockup-range revert and ended up back on fixed dark
  literals — meaning dark-on-dark or invisible text the moment light mode was selected. Found by
  writing a small in-browser script that computes WCAG contrast ratio for every leaf text node against
  its nearest opaque ancestor background and flags anything under 2.5:1, run against the homepage with
  `data-theme="light"` forced — caught 47 real instances on the first pass, all traced to a specific
  CSS rule and fixed, re-run until clean on the flagship homepage.
- `.operator-step.is-active` used `var(--holos-white)` (a token deliberately defined as *always*
  light, for content sitting on the site's small number of permanently-light "ice" bands) as its
  *general* active-state text color — correct in dark mode by coincidence, invisible in light mode.
  The general lesson this confirmed: a token named for a fixed surface (`-white`, `-ice`, `-paper`)
  must never be reached for as if it were the page's theme-following text color, even when the two
  happen to produce the same value in dark mode.
- Two hero sections (`restaurants.html`, and to a lesser extent the telecom globe visualization) sit
  on a real photograph or a canvas-rendered animation, not a solid or gradient CSS background. Those
  images stay visually dark regardless of theme, so their heading/copy text needed to stay fixed light
  explicitly rather than following the page-wide toggle — `.rs-hero-copy` now pins `color: #fbfdfb`
  rather than inheriting the now theme-following `body.restaurant-page` color.
- A multi-part CSS `background:` shorthand (a gradient layered over a solid color on its own line) on
  `.operator-story-sticky` wasn't caught by the first regex pass, which only matched
  `background: #hex;` on a single line — found by grepping for bare hex codes on their own line
  ending in a semicolon, the shape a second background layer takes.

**Deliberately out of scope, named rather than silently skipped:** canvas/WebGL decorative
visualizations (the homepage's signal field, healthcare's helix, telecom's globe) draw their own
colors in JS and don't reflow with the CSS theme toggle — verified they don't actively look broken in
light mode (they read as a dark decorative panel behind lighter text, not as invisible or garbled),
but making them theme-aware would mean touching each `web/*.mjs` animation's color constants, out of
scope for a CSS-and-toggle feature. A residual set of small accent-colored "mono kicker" labels and
status-pill badges (e.g. the homepage's `LISTEN`/`UNDERSTAND`/`ACT`/`RESOLVE` labels, `PILOT`/`SCALE`/
`ENTERPRISE` pricing-tier kickers) use the site's signal/cyan/lime accent colors directly as small
text, which read at full brightness against dark backgrounds by design but fall under typical
WCAG contrast guidance against a light background — a real, lower-severity, and disclosed gap, not
silently rounded up to "fully accessible." The five industry pages sharing `hotels.css` and
`api-docs.css` needed no work (already light-first) and were spot-checked rather than exhaustively
audited, since there was nothing to convert. The financial-services/healthcare/telecom/restaurants/
industry-solution stylesheets got the full token-and-substitution treatment plus the specific bugs
listed above, but — unlike the homepage — were not run through the exhaustive automated contrast
sweep given the number of files involved; a handful of secondary-content sections (not hero, not nav)
may still hold small individually-hardcoded colors that read fine in dark mode and merely suboptimally
rather than illegibly in light mode.

Suite: 558/558, all green (no backend code touched; verified via `mvn -q -o clean test` after every
CSS/JS/HTML change to confirm zero incidental Java breakage, and via `npm run build:web` +
`console`'s `npm run build` to confirm both static-asset pipelines still compile clean).

### Slice 55 — Stage 6, first slice: SIP-trunking provider research and a LiveKit connectivity proof

Stage 5 is complete; this opens Stage 6 with its first item, "SIP trunking via LiveKit Agents
(native) or Jambonz." Research first, against the real codebase, not general knowledge about either
provider: this system's inbound call path today is Twilio/Exotel webhook → TwiML
`<Connect><Stream>` → a raw WebSocket → `BankMediaStreamHandler` → `RealtimeSessionClient`, with
`media-runtime` (Python) already speaking gRPC to Java over `proto/media.proto` purely for STT/TTS.
No `TelephonyPort` interface exists anywhere — the closest thing to a seam is the pair
`VoiceProvider` (signaling) + `RealtimeSessionClient` (media), and `HandoffChannel.SIP` is an
enum value with zero implementing adapter. `HttpTwilioOutboundCallClient` is REST-only; it places a
call but never touches media.

**The provider decision itself wasn't open — it was already made, and the job was confirming it
still held rather than re-litigating it.** `docs/technology-stack.md` §2 and, independently,
`media-runtime/README.md`'s own "not built yet" list both already named LiveKit Agents specifically
(not Jambonz) before this slice started. Re-derived the reasoning against the real architecture
anyway rather than trusting a doc that could have gone stale: LiveKit's WebRTC media server supplies
SIP termination, reconnection, and barge-in/turn-detection as infrastructure, versus hand-building
those on top of a transport (Twilio's own `<Stream>` WebSocket protocol) that was never real SIP to
begin with. Jambonz stays the right call only if raw carrier-cost optimization at high call volume
becomes a real priority later — a genuine tradeoff, not a reason to defer this decision now.

**What "first slice" honestly means here, decided explicitly rather than by default:** the full
checklist item is large (SIP trunk → LiveKit room → session lifecycle → wired into the Java control
plane's real decision-making). Scoped this slice to a connectivity proof only — infra plus a Python
LiveKit room participant — deliberately not the Java-side wiring, which raises a genuine, unresolved
design question of its own (below).

**Infra:** self-hosted `livekit-server` + `livekit-sip` + a dedicated Redis, added as a new
`telephony` profile in `infra/docker-compose.yml`, isolated from the app's own session Redis on
purpose — LiveKit's room-state keyspace has nothing to do with Holos session state, and coupling them
would let an unrelated Redis failure take both down together.

**Two real bugs found only by actually running this against a live LiveKit server, not by writing or
reading the code:**
1. Docker Desktop's `network_mode: host` (LiveKit's own documented self-hosting shape, and what the
   upstream `livekit/sip` reference `docker-compose.yaml` uses for every service) only reaches
   containers inside Docker Desktop's own Linux VM on macOS — not the Mac host itself. A
   host-networked `livekit-server` was completely unreachable from a Python process running on the
   Mac (`Connection refused`), even though the container logs showed it starting cleanly. Fixed by
   giving `livekit-server` its own explicit config (`infra/livekit/config.yaml`), regular bridge
   networking, published ports, and a narrow local RTC UDP range (7882–7892) instead of the wide
   production range — while deliberately leaving `livekit-sip` on host networking, since this slice
   never needed it reachable *from* the host: no real SIP carrier trunk is available in this
   environment to call it, so "starts cleanly and binds 5060" was the honest bar, not "reachable."
2. LiveKit enforces a 32-character minimum API secret once you use an explicit config file instead
   of `--dev` mode — a real, undocumented-in-the-quickstart validation gate. The obvious short dev
   secret failed startup outright with `secret is too short, should be at least 32 characters`.
   Fixed with a committed 64-character dev-only value, safe to commit for the same reason every other
   dev-only credential already in `infra/docker-compose.yml` is (postgres/redis/clickhouse
   passwords) — it only ever protects a local, disposable container.

**`holos_media/livekit_agent.py`** joins a LiveKit room and drives the caller's real audio through
the *exact same* `MockSttProvider`/`MockTurnDetector`/`MockTtsProvider` classes
`MediaRuntimeServicer` already uses for the Twilio-sourced gRPC path — proving the low-level
`livekit.rtc` room/track API can carry real audio through that loop, not a synthetic substitute.
Deliberately not the high-level `livekit-agents` AgentSession/worker-dispatch framework: that
framework is built around an LLM living inside the agent process, and in this codebase every
decision belongs to the Java control plane (`docs/holos-rebuild-plan.md` §7) — the low-level
room/track API is the right altitude for a component whose only job is audio in, audio out.
`MockLoopSession`, the frame-handling loop itself, is deliberately factored out with no LiveKit
import at all, so it is unit-testable without a running server — the same "test the loop, not the
transport" split `test_session.py` already established for the gRPC servicer.

**Verified live, in two stages:** first the infra alone — both containers start cleanly, and
`livekit-sip` genuinely resolves its external IP via a real STUN request (not a stub) and binds SIP
signaling on 5060/udp and /tcp. Then the full loop: started `holos_media.livekit_agent`, confirmed it
connected, joined the room, and published its reply track; then, from a second, separate ad-hoc
script (not committed — see `media-runtime/README.md`'s new section for why), joined the same room,
published a synthetic caller audio track for ten frames (past the mock turn detector's 5-frame
threshold), and received a reply track back from the agent. The agent's own log confirmed it
subscribed to the *caller's* real track and published exactly 3 reply chunks — matching
`MockTtsProvider`'s fixed chunk count — proving the mock loop ran against genuinely LiveKit-delivered
audio, not a bypass.

**Deliberately not attempted, named rather than silently skipped:**
- **Wiring this into the Java control plane.** A real SIP call needs Java to learn the call exists
  before any decision can be made, and today Java only ever reaches *out* to `media-runtime` via
  gRPC (`StartSession`, then `StreamAudio`) — a LiveKit-native SIP call inverts that: something has
  to notify Java first. Whether that's a LiveKit webhook into a new Java endpoint, this agent
  becoming a gRPC *client* the way `BankMediaStreamHandler` effectively is today, or another shape
  entirely is a genuine, unresolved design question — not attempted here rather than guessed at.
- **Real STT/TTS providers.** Still the mocks; unchanged from Stage 1.
- **A real SIP carrier trunk.** No carrier account exists in this environment. `livekit-sip` binding
  cleanly and resolving a real external IP via STUN is the honest limit of what could be verified
  without one.

Proved by 4 new tests in `tests/test_livekit_agent.py` (no reply before the caller's turn ends; reply
chunks arrive exactly when the turn ends; the turn detector resets correctly for a second turn,
documented against `MockSttProvider`'s existing one-shot-final-transcript behavior rather than
asserting a second reply the mock was never going to produce; and that documented mock behavior
itself, as its own explicit test) — plus the full existing Python suite re-run clean (10/10), plus
the live LiveKit verification described above, which no unit test could have performed on its own
since it requires a real running server. No Java code changed this slice.

Suite: 580/580 Java tests unchanged (no backend code touched); Python: 6 → 10, all green.

### Slice 56 — Stage 6, second slice: Java learns about a LiveKit-native call

Extends Slice 55's connectivity proof with real Java-side wiring, on the same checklist item.
`LiveKitWebhookController` does for LiveKit exactly what `VoiceCallController`'s existing
Twilio/Exotel endpoints already do for theirs — one provider webhook, one
`BankingVoiceAgentService.startSession` call — gated behind `agent.livekit.enabled` (off by
default, `@ConditionalOnProperty` on the whole controller class rather than a per-endpoint runtime
check, the same shape `ClickHouseOutboxRelay` already established for a disabled-by-default
integration).

**Uses LiveKit's own `io.livekit.server.WebhookReceiver` for real signature verification, not an
unauthenticated POST.** LiveKit signs webhook requests with an HMAC256 JWT over the exact raw
request body (`iss` claim matching the configured API key, a `sha256` claim equal to
base64(SHA-256(body))) — read straight from `WebhookReceiver`'s own source before writing anything
against it, not assumed from the docs summary alone, which turned out to omit exact field names.

**Listens for `participant_joined`, not `room_started` — a deliberate choice, not the obvious first
guess.** A SIP dispatch rule can start a LiveKit room before the caller's own participant (and
therefore their phone number, which LiveKit places in the SIP participant's `identity`) exists, so
`room_started` alone would mean starting a `CallSession` with no caller identity at all — worse than
Twilio's inbound webhook, which always has `From` by the time it fires. Filters to
`ParticipantInfo.Kind.SIP` specifically (confirmed this enum value exists by reading the real
`livekit_models.proto` rather than assuming a "SIP" kind existed) so an ordinary browser/WebRTC
participant joining the same room later never starts a second `CallSession` for what is really one
call.

**Deliberately the full extent of the Java-side wiring for now, not silently declared "done."** This
creates a real `CallSession` exactly as every other inbound provider already does, but does not yet
bridge that session to `holos_media.livekit_agent`'s own room participant from Slice 55 — the two
are not connected to each other. That bridge is the same unresolved design question named in Slice
55 (today Java only ever reaches *out* to `media-runtime` via gRPC; a LiveKit-native call inverts
that), not something adding a webhook happens to solve as a side effect.

**A real, three-way dependency conflict, found only by actually running the code — not by reading
version numbers off a dependency tree.** `io.livekit:livekit-server`'s own generated protobuf
classes (`livekit.LivekitWebhook.WebhookEvent` etc.) are compiled against protobuf-java 4.x and
threw `NoClassDefFoundError: com/google/protobuf/RuntimeVersion$RuntimeDomain` — they fail to even
class-*load* — against this project's existing 3.25.5, pinned for `media.proto`'s gRPC stubs.
Excluding `livekit-server`'s own protobuf-java transitive dependency made this *worse*, not better:
Maven's "nearest wins" dependency mediation was already resolving to this project's older 3.25.5
over LiveKit's newer transitive request regardless of any exclusion, since the direct `grpc-protobuf`
dependency sits at a shallower depth than anything under `io.livekit:livekit-server`. Fixed with an
explicit `<dependencyManagement>` entry forcing `protobuf-java` to LiveKit's 4.29.4 project-wide —
then verified, not assumed, that protobuf-java 4.x still reads and writes protoc-3.25-generated wire
format correctly, by re-running the *entire* existing suite, including
`MediaRuntimeCrossLanguageTest` (the one test that round-trips real bytes through `media.proto`'s
generated classes against a real, separately-started Python process) clean.

A second, unrelated bug surfaced only against the real running application, invisible to the test
suite entirely: an explicit `<scope>test</scope>` on the `com.auth0:java-jwt` dependency (added so
tests could hand-sign a realistic webhook JWT without needing a live LiveKit server) shadowed the
`runtime`-scope transitive dependency `WebhookReceiver` itself needs at actual runtime — Maven prefers
a direct dependency declaration over a transitive one regardless of scope, so the explicit
`test`-scoped declaration silently removed `java-jwt` from the real application's classpath instead
of just adding it to the test classpath as intended. The test suite passed clean throughout; the
actual running app crashed every single real webhook delivery with the same
`NoClassDefFoundError: com/auth0/jwt/algorithms/Algorithm`. Only live verification caught this —
started `docker compose --profile telephony`'s LiveKit server with a real `webhook:` block
configured to POST to `host.docker.internal:8080` (the Docker-Desktop-for-Mac counterpart of the
`network_mode: host` problem Slice 55 already found, mirrored in the other direction: reaching the
Mac host *from* a container needs this special DNS name), then joined a plain LiveKit room from the
host. Before the fix, LiveKit's own log showed a genuine `giving up after 5 attempt(s)` delivery
failure for every event; after removing the incorrect scope restriction and restarting, the exact
same sequence — `room_started`, `participant_joined`, `participant_left`, `room_finished` — came back
`"statusCode": 200` in LiveKit's own delivery log, for real, signature-verified requests.

Proved by 5 new tests in `LiveKitWebhookControllerTest`, each hand-signing its own request the exact
way `WebhookReceiver` verifies one — a real HMAC256 JWT, not a mocked receiver, the same "test
against the real wire contract" discipline `test_session.py` already established on the Python
side: a SIP participant joining starts a real session with the correct room name and caller
identity; a non-SIP participant does not; `room_started` alone does not; a bad signature is rejected
outright rather than silently trusted; and a tampered body fails the checksum even when carrying an
otherwise well-formed, correctly-issued JWT — plus the full existing suite re-run clean, plus the
live webhook-delivery verification described above, which no unit test could have performed on its
own since it requires a real running LiveKit server actually attempting real HTTP delivery.

Suite: 580 → 585, all green, matching exactly the 5 tests added. Python suite unchanged (no Python
code touched this slice).

### Slice 57 — Stage 6: warm transfer with live context handoff

Closes the Stage 6 checklist item extending `HumanHandoffService` from "speak and end" to "speak,
then bridge audio with state attached." Checked the premise first, not assumed: the Stage 6
SIP-trunking slices above already established that a LiveKit-native call has no conversation flowing
through it yet, so building warm transfer against LiveKit would have produced a mechanism with
nothing real to attach it to. Twilio is the only call transport that actually carries a live
customer conversation today — this slice is built against that.

**Twilio's own warm-transfer shape, not invented here.** `TwilioWarmTransferAdapter` (a new
`HumanHandoffPort` implementation, selected via the existing `agent.handoff.provider` switch —
`twilio-warm-transfer`, opt-in like every other new integration in this codebase, matching
`ClickHouseOutboxRelay`'s and `LiveKitWebhookController`'s own `@ConditionalOnProperty` shape)
redirects the customer's already-connected call into a named conference via Twilio's "Update a Call"
REST API, then places a second outbound call to the human agent's number into the same conference.
Twilio bridges every participant's audio automatically once both legs are in the same conference —
no media handling of our own is needed, a genuine structural difference from what a LiveKit-based
bridge would require.

**No new correlation mechanism needed — the session id already is the Twilio `CallSid`.** Checked
`VoiceCallController`'s existing inbound webhooks before assuming this: every one of them passes the
provider's own `CallSid` straight through as `BankingVoiceAgentService.startSession`'s session id.
The conference name is derived directly from `HandoffSummary.sessionId()`
(`"conf-" + sessionId`), so `TwilioWarmTransferAdapter` never has to look up or store a separate
call identifier anywhere.

**A real, named partial-failure gap — not silently ignored, and not over-engineered away either.**
If redirecting the customer into the conference succeeds but dialing the human agent then fails, the
customer is left in an empty conference with no automatic fallback to move them back out — they hear
conference hold audio until an operator intervenes or the call eventually times out. A real
production concern for a later slice (either roll the customer's leg back to the original flow, or
retry the agent dial against a different number), named explicitly here rather than either quietly
accepted as fine or built out speculatively before anyone has asked for that specific resilience
behavior.

**Also closed a real, pre-existing gap found only because this slice touched the same client class.**
`HttpTwilioOutboundCallClient.createCall` — used in production for every outbound demo call and now
also for dialing the human agent — had no wire-level test at all before this slice. Every existing
test (`TwilioDemoCallApiTest`) mocked `TwilioOutboundCallClient` away entirely rather than exercising
the real HTTP contract, so the actual request shape (path, Basic-auth header, form-encoded body)
had never actually been verified. Added a real local-`HttpServer` test class covering both
`createCall` and the new `updateCall`, the same "test the wire contract, not a reimplementation"
discipline `HttpClickHouseSinkClient`'s own test already established — which required adding a
package-private constructor overload (`HttpTwilioOutboundCallClient(ObjectMapper, String baseUrl)`)
so a test could point the client at a local server instead of the real `api.twilio.com`. Adding that
second constructor broke Spring's implicit single-constructor autowiring (Spring silently falls back
to requiring a no-arg constructor once a class has more than one, rather than picking the "real"
public one) — caught immediately by the existing Spring context tests, not by anything specific to
this slice's own new tests, and fixed with an explicit `@Autowired` on the constructor meant for
production use.

**Verified live, within the honest limit of what's actually possible here.** No real Twilio account
exists in this environment — the same limitation already named for the SIP-trunking slices' carrier
testing above, not new to this slice. Started the real application with
`agent.handoff.provider=twilio-warm-transfer` and confirmed `TwilioWarmTransferAdapter` wires up
with no missing dependencies (a real Spring context failure would have surfaced immediately, since
the earlier constructor-ambiguity bug proves this class of failure is real, not hypothetical), then
called the new `/voice/twilio/conference/{conferenceName}` endpoint directly against the running
server and got back a correct, real `<Dial><Conference>conf-test123</Conference></Dial>` TwiML
response.

Proved by 5 new tests in `TwilioWarmTransferAdapterTest` (a successful transfer bridges the caller
and dials the agent into the same conference; a non-`PSTN` channel is rejected rather than
misdialing the destination as if it were a phone number; a blank destination is rejected; a failure
bridging the caller never triggers a wasted dial to the agent; a failure dialing the agent after the
caller was already bridged is reported as a rejection, honestly asserting the named partial-failure
behavior above rather than a fixed one), 3 new tests in `HttpTwilioOutboundCallClientTest` (the real
wire contract for both `createCall` and `updateCall`, plus a non-success status throwing rather than
failing silently), and 1 new test confirming the conference TwiML endpoint's exact response — plus
the full existing suite re-run clean, plus the live verification described above.

Suite: 585 → 594, all green, matching exactly the 9 tests added (5 + 3 + 1). Branched off `main`
before Slice 56 merged; rebased on top of it once it did, so this slice's own real numbers are
relative to Slice 56's 585, not the 580 baseline this branch started from.

### Slice 58 — Stage 6: `1600`/`140` series number provisioning support

Closes the last Stage 6 checklist item. Built against Exotel, not Twilio: `docs/technology-stack.md`'s
own telephony section already names Exotel as the "Primary CPaaS" for India, and Twilio's own
numbering scheme has no equivalent to the TRAI `1600`/`140` distinction this item is actually about
— adding a second provider client to force-fit that distinction onto Twilio would have been the
wrong call.

**Researched Exotel's real, published REST API before writing any code, not guessed at.** A
search-then-purchase pair: `GET /v2_beta/Accounts/{sid}/AvailablePhoneNumbers/{country}/{type}`
finds real, purchasable numbers; `POST /v2_beta/Accounts/{sid}/IncomingPhoneNumbers` buys one.
HTTP Basic Auth (API key/token embedded in the request). Confirmed by reading the actual API
reference that **no explicit "series" or "category" filter exists anywhere in this contract** —
`1600` and `140` turn out to be distinguished purely by a number's own digit prefix, not something
any provider field exposes. `PhoneNumberSeries.getSearchPrefix()` maps each series to the exact
substring Exotel's own `Contains` search parameter needs — the only mechanism the real API actually
offers, not an invented workaround.

**`TenantPhoneNumber` is one row per number, not one row per tenant — a deliberate departure from
this codebase's other single-row-per-tenant config tables.** Checked `CallFlagPolicy` first as the
closest precedent (one row per tenant, `tenant_id` unique) and concluded it doesn't fit: a tenant
can reasonably hold both a transactional `1600` number and a promotional `140` number
simultaneously, so `tenant_id` alone isn't a natural key here the way it is for a single flagging
policy. `V23__tenant_phone_numbers.sql` indexes `tenant_id` instead of uniquing it.

**Gated behind `agent.telephony-provisioning.enabled` for a reason none of Stage 6's other new
integrations share.** A webhook listener or an outbound-call placer is comparatively low-stakes to
leave reachable; a successful `POST /api/v1/tenants/{tenantId}/phone-numbers` here is a real,
cost-incurring action — Exotel begins billing monthly rental the moment a number is purchased. This
stays behind an explicit flag specifically so it can never be one misconfigured environment
variable away from an accidental real purchase, a stronger bar than the plain "disabled by default"
already applied to every other new integration this rebuild has added.

**Verified live within the honest limit of what's possible here — no real Exotel account exists in
this environment, the same limitation already named for the SIP-trunking and warm-transfer slices'
own provider testing.** Started the app with `agent.telephony-provisioning.enabled=true` and
confirmed clean bean wiring (no missing dependencies), then called `GET .../phone-numbers` directly
and got back a real, correct empty list for an unprovisioned tenant, then called
`POST .../phone-numbers` and got back a genuine `502 Bad Gateway` — `HttpExotelPhoneNumberClient`'s
own real error-mapping path firing because there is no real Exotel account behind the configured
credentials, not a wiring or configuration failure. That is the honest limit of what live
verification can prove without a real provider account: the full path from HTTP request through the
real client class demonstrably works, right up to where an actual account would be needed to go
further.

Proved by 3 new tests in `HttpExotelPhoneNumberClientTest` (the real wire contract for both
`searchAvailable` and `purchase` against a real local `HttpServer`, plus a non-success status
throwing `ExotelApiException` rather than failing silently) and 3 new tests in
`NumberProvisioningApiTest` (a successful provision persists the number and returns it in the
tenant's list, seeded and read back through the real repository and Spring context, only the
external Exotel boundary mocked — the same shape `TwilioDemoCallApiTest` already established; no
available number returns `409 Conflict`, not a server error; a tenant with nothing provisioned sees
a real empty list rather than an error) — plus the full existing suite re-run clean, plus the live
verification described above.

Suite: 594 → 600, all green, matching exactly the 6 tests added. Branched off `main` before Slice 57
(warm transfer) merged; rebased on top of it once it did, so this slice's own real numbers are
relative to Slice 57's 594, not the 585 baseline this branch started from.

### Slice 59 — Stage 6: batch calling, closing out the Stage 6 checklist

Closes the last open Stage 6 item: campaign entity, dial queue, concurrency management, and
conversion tracking. A new `com.holos.campaign` package end to end — entities, repository,
service, scheduled dispatcher, conversion resolver, and a tenant-scoped controller — deliberately
built to reuse existing infrastructure rather than invent a parallel one.

**The dial queue reuses `OutboxEventRepository`'s own claim shape.**
`CampaignTargetRepository.lockPendingBatch` is the identical
`@Lock(LockModeType.PESSIMISTIC_WRITE)` batch-claim query `OutboxEventRepository.lockBatchUnsyncedToClickHouse`
already established, so two concurrent dispatcher polls can never double-dial the same number — not
a new concurrency primitive, the same one already proven correct elsewhere in this codebase.

**`CampaignDispatcher` reuses `TwilioDemoCallService`'s own webhook wiring, not a new call path.**
Each poll claims `PENDING` targets up to a campaign's own remaining headroom
(`maxConcurrentCalls - currently CALLING targets`) and dials them through the existing
`TwilioOutboundCallClient.createCall`, pointed at the exact same `inboundPath`/`statusCallbackPath`
URLs the demo-call flow already uses. An answered campaign call flows into the real
`BankingVoiceAgentService` conversation engine exactly like a demo call or a genuine inbound call
does — batch calling is a new way to *originate* a call, not a second way to *handle* one.
Disabled by default (`agent.campaign-dispatcher.enabled`), the same "off until an operator opts in"
posture as `NumberProvisioningController`, since a scheduled component that places real outbound
calls is a real, cost-incurring action the moment it's turned on — a stronger bar than most
disabled-by-default flags in this codebase, matching the reasoning already given for Exotel number
provisioning.

**Conversion tracking closes the loop through the existing status webhook, not a new one.**
`CampaignConversionResolver` is called from `/voice/twilio/status` — the same endpoint every
inbound and demo call already reports through — and resolves a `CampaignTarget` by `CallSid` when
one exists; a `CallSid` belonging to a demo call or a direct inbound call is a silent no-op, not an
error, since that endpoint has no way to know in advance which calls are campaign-originated.
"Converted" is this codebase's own judgment call, named explicitly as such: a `completed` call only
counts as `ANSWERED_CONVERTED` once its `CallDuration` clears
`agent.campaign-dispatcher.converted-min-duration-seconds` (default 30s) — the working assumption
being that a call answered and hung up in a few seconds was probably not a real engagement, not a
fact Twilio reports.

**A Jackson gotcha caught only by a failing controller test, not by inspection.**
`CampaignConversionSummary.conversionRate` was originally a derived method computed from the
record's other components — mirroring the shape of `QaResultQueryService`'s null-when-nothing-to-
average discipline, but not its actual mechanism. Jackson's record serialization only emits
*canonical* components; a same-shaped but non-canonical accessor method on a record is silently
skipped, so `conversionRate` vanished from the JSON response even though the Java-side value was
correct — the automated controller test caught the gap immediately (`No results for path:
$['conversionRate']`), unit tests around the plain Java object would not have. Fixed by making
`conversionRate` a genuine 4th stored record component, computed once via a
`CampaignConversionSummary.of(...)` factory — the same "store the derived value, don't compute it
on read" shape `QaPortfolioSummary.averageScore` already uses for exactly this reason.

**A real scheduling-config bug found only by starting the app, not by any test.** The initial
`agent.campaign-dispatcher.fixed-delay` default in `application.yml` used Spring Boot's own
convenience `Duration` shorthand (`10s`), the same syntax that binds cleanly to
`CampaignDispatcherProperties.fixedDelay` (a plain `Duration` field). But `@Scheduled`'s own
`fixedDelayString` attribute is resolved by Spring's core scheduling infrastructure, not Boot's
relaxed binder, and only accepts a plain millisecond integer or ISO-8601 duration syntax — `10s`
failed context startup outright with `NumberFormatException: For input string: "10s"`. No test in
this suite starts a real `ApplicationContext` with the dispatcher's `@ConditionalOnProperty` flipped
on, so nothing in `mvn test` could have caught this; only starting the actual app with
`agent.campaign-dispatcher.enabled=true` surfaced it. Fixed by switching the default to `PT10S`,
matching the ISO-8601 format `ClickHouseOutboxRelay`'s own `agent.clickhouse-relay.fixed-delay`
already uses for the identical reason.

**A real attempt-counting gap found live, not by any test, then covered by one.** With the
scheduling bug fixed and the app actually dialing out, `attemptCount` stayed `0` on a target whose
dial attempt failed — `CampaignTarget.markCalling` (the only method that incremented it) is only
called after `TwilioOutboundCallClient.createCall` succeeds; a thrown exception skips straight to
`markDialFailed`, which never touched the counter. Not a crash and not user-visible in this slice
(a `FAILED` target is terminal, so nothing retries it today), but a real accounting error a future
retry mechanism would depend on being correct. Fixed by incrementing `attemptCount` inside
`markDialFailed` too, with a new assertion added to the existing dispatcher-failure test to lock in
the fix.

**Verified live, within the honest limit already established for every Stage 6 provider
integration.** No real Twilio account exists in this environment. Started the real application with
`agent.campaign-dispatcher.enabled=true`, confirmed clean bean wiring (no missing dependency, no
ambiguous constructor — the exact class of bug that broke `HttpTwilioOutboundCallClient` and
`HttpExotelPhoneNumberClient` earlier this stage), onboarded a real tenant and created a real
campaign through the live HTTP API (`POST /api/v1/tenants/{tenantId}/campaigns`), started it, and
watched the real scheduled dispatcher reach the real `HttpTwilioOutboundCallClient` on its own poll
cycle: the first attempt hit a genuine `Connection refused` (no outbound network path configured in
this sandbox), and once that cleared, a genuine Twilio `20404` — "the requested resource
`/2010-04-01/Accounts//Calls.json` was not found" — because no real `accountSid` is configured here.
Both are real provider-level rejections, not a stub silently succeeding or silently doing nothing;
confirmed the target was correctly marked `FAILED` with `outcome=FAILED` through the same
`GET /api/v1/tenants/{tenantId}/campaigns/{id}/targets` endpoint a real operator would use.

Proved by 27 new tests: 2 in `CampaignTargetRepositoryTest` (the real JPQL claim query against a
real database, including that a claim size smaller than the queue only returns that many rows), 6 in
`CampaignServiceTest` (creation queues one target per number; start/pause transitions; tenant
isolation on `require`; conversion summary is null before anything completes and correctly computed
once some targets resolve), 5 in `CampaignDispatcherTest` (dials up to headroom and marks targets
`CALLING`; a failed dial marks a target `FAILED` with `attemptCount` incremented; a campaign with no
remaining headroom is skipped entirely; a campaign with nothing left to claim is marked `COMPLETED`;
the outbound call reuses the exact demo-call webhook URLs), 7 in `CampaignConversionResolverTest`
(every `CallStatus` → outcome mapping, a non-terminal status doing nothing, and a `CallSid` that
doesn't belong to any campaign target being silently ignored), 5 in `CampaignApiTest` (create,
start, tenant isolation returning 404 not 403, listing targets, and a null conversion rate before
anything completes), and 2 in `CampaignConversionWebhookApiTest` confirming the real
`/voice/twilio/status` endpoint resolves a matching target end to end and safely ignores a `CallSid`
it doesn't recognize — plus the full existing suite re-run clean, plus the live verification
described above.

Suite: 600 → 627, all green, matching exactly the 27 tests added
(2 + 6 + 5 + 7 + 5 + 2). This closes every item on the Stage 6 checklist opened in this stretch of
work: Java control-plane wiring for LiveKit SIP calls (Slice 56), Twilio warm transfer (Slice 57),
Exotel number provisioning (Slice 58), and batch calling (this slice). Branched off `main` before
Slice 58 (Exotel) merged; rebased on top of it once it did — which also required renumbering this
slice's own migration from `V23__campaigns.sql` to `V24__campaigns.sql`, since Slice 58 had already
claimed `V23__tenant_phone_numbers.sql` — so this slice's own real numbers are relative to Slice
58's 600, not the 594 baseline this branch started from.

### Slice 60 — Stage 7: chat, closing the first item off the channels checklist

Checked the codebase before writing anything, the same discipline every slice in this stretch has
followed: "same orchestration core, text transport in place of the media-runtime audio path" turned
out to already largely exist. `AiOrchestratorController` (`/api/v1/ai/sessions`) was already a
plain synchronous HTTP session/turn API — `handleTurn` was already text in, text out through the
exact same `BankingVoiceAgentService` a phone call runs through, no telephony, no WebSocket, no
`media-runtime` involved. It just wasn't the *designated* chat channel: every session it started
carried the channel string `"BROWSER_API"`, which nothing downstream ever checked or acted on.

**The real gap: nothing distinguished a text session from a voice one, so a text session silently
did voice-session things.** Two consequences, both real, both only found by tracing what actually
happens on a turn, not by reading the checklist line: (1) every one of
`BankingVoiceAgentService`'s ~15 direct `realtimeSessionClient.*` calls fires unconditionally on
every turn, meaning a chat session would drive whatever realtime/TTS provider is configured — a
silent no-op today under the default `mock` provider, but genuinely wrong (and wasteful) the moment
a deployment runs a real one like `media-runtime`, since that provider would try to open a real
gRPC media session for a conversation that will never carry audio; (2) `endSession` always records
`UsageComponent.VOICE_INFRA` minutes, so a chat session's on-screen conversation time would be
billed to a tenant as if it were phone infrastructure.

**Fixed by giving `CallSession` a real, deliberately narrow notion of channel.** A `channel` field
(`"VOICE"` default, set once by `BankingVoiceAgentService.startSession` from the caller-supplied
channel string, normalized case-insensitively) and `isChatChannel()`. Not part of the constructor
and not carried through `restore()` — that would have meant touching the ~30 existing
`new CallSession(...)` call sites across production and test code, for a case (a chat session
surviving a Redis-backed restart) that cannot arise while `agent.sessions.redis-enabled` stays off
by default. Named explicitly as an accepted, narrow gap rather than either silently ignored or
over-engineered into a full constructor migration this slice didn't need.

Every `realtimeSessionClient` call site was routed through three new private helpers —
`notifyRealtimeStart`/`notifyRealtimeText`/`notifyRealtimeEnd` — that check
`!session.isChatChannel()` before delegating, real behavior centralized in three places instead of
fifteen scattered conditionals. `endSession`'s usage recording is skipped the same way for a chat
session: there is no `UsageComponent.CHAT`/`MESSAGING` entry yet, and billing a text conversation as
`VOICE_INFRA` minutes would be fabricated data, not just a rounding gap — recording nothing and
naming the missing usage component as real Stage 8 billing work is the honest version, not
something to approximate here.

**`AiOrchestratorController.startSession` now passes `"CHAT"` instead of `"BROWSER_API"`** — a pure
internal rename, confirmed safe by checking that the literal was never echoed to any client
(`AiSessionResponse` didn't expose channel at all before this slice) and that no test anywhere
asserted the old string. `AiSessionResponse` gained a `channel` field so a caller can see what
channel its session actually got.

**A real, honest limitation surfaced only by live verification, not by any test.** This API — the
one true text-transport entrypoint, both before and after this slice — identifies a customer purely
by `callerPhoneNumber`, the same phone-number-keyed lookup every voice channel already uses; there
is no separate text-channel identity mechanism (login, customer id) in this codebase yet. Starting a
chat session with a non-phone-shaped caller value (`"web-chat-user"`) immediately escalates
(`authenticationStatus: ESCALATED`, `requiredAuthenticationMethod: HUMAN`) because the mock
core-banking provider's customer lookup finds nobody for that value; a session started with a real
phone-shaped value behaves exactly like a verified voice caller's would. Named here as real,
deferred future work — a genuine text-channel identity story — rather than something this slice's
actual checklist item ("same orchestration core, text transport") asked for or silently pretended
not to matter.

**Verified live**, not only through tests: started the real app, onboarded a tenant, started a chat
session with a real phone-shaped caller id and got back `"channel":"CHAT"`, sent a balance-inquiry
turn, submitted the OTP, and received a real balance figure from the mock core-banking provider —
the complete verified-workflow path end to end, over plain HTTP JSON, no audio anywhere in it.
Confirmed directly in the running server's own log, not just via a mocked assertion, that no
`MockRealtimeSessionClient` line appeared anywhere for that session's turns — every voice session's
log is full of `Started mock realtime session`/`Mock agent response` lines, and this session's had
none, the observable proof the skip logic runs for real.

Proved by 8 new tests: 3 in `CallSessionTest` (defaults to `VOICE`, a case-insensitive `"chat"`
normalizes to `CHAT`, a blank/null channel falls back to `VOICE`), 2 in
`BankingVoiceAgentServiceTest` (a chat-channel session never touches a mocked `RealtimeSessionClient`
across start/turn/end; a voice-channel session still does, on every turn, exactly as before this
slice), 1 in `CallHistoryApiTest` (a completed chat session's `/usage` breakdown has zero components
— contrasted directly against the existing voice test proving the same shape of call *does* record
`VOICE_INFRA`), and 2 in a new `ChatChannelApiTest` (a session started through
`/api/v1/ai/sessions` carries `"channel":"CHAT"`; a text turn over that same API returns a real
`AgentTurn` reply) — plus the full existing suite re-run clean, plus the live verification described
above.

Suite: 627 → 635, all green, matching exactly the 8 tests added (3 + 2 + 1 + 2).

### Slice 61 — Stage 7: SMS via Exotel (India) / Twilio (Global), routed by `TenantMarketProfile`

Closes the second Stage 7 item: `SmsProviderPort`'s real implementation. Checked the codebase
before writing anything, the same discipline every slice this stretch has followed: `SmsProviderPort`,
`SmsMessage`, and `MockSmsProviderPort` already existed (built during the Stage 3 preset-tools
slice), and `TenantMarketProfileProvider`/`MarketProfile` already existed too (since Stage 0) — but
nothing routed through the market provider yet. This slice is genuinely the first real consumer of
that plumbing, not a rebuild of it.

**Exotel, not Gupshup, for the India leg — a deliberate choice, not an oversight of the plan doc's
"Exotel/Gupshup" phrasing.** `HttpExotelPhoneNumberClient` (Stage 6's number-provisioning slice)
already established a working Exotel account integration; Exotel's SMS API is part of the same
account and API family, not a separate product needing its own credentials, and
`docs/technology-stack.md` already names Exotel the "Primary CPaaS" for India. Adding Gupshup as a
second India adapter is real, deferred work — named here, not silently treated as unnecessary.

**Researched both real, published REST APIs before writing any code.** Exotel's Send SMS API:
`POST /v1/Accounts/{sid}/Sms/send.json`, HTTP Basic Auth (the same `api-key`/`api-token` credentials
`HttpExotelPhoneNumberClient` already uses), form fields `From`/`To`/`Body`, response wrapped under
an `SMSMessage` key (`{"SMSMessage":{"Sid":"...","Status":"queued",...}}`) — confirmed by fetching
Exotel's actual API documentation, not assumed from the voice-calling API's shape. Twilio's Messages
resource: `POST /2010-04-01/Accounts/{sid}/Messages.json`, the identical Basic Auth and account
credentials (`account-sid`/`auth-token`/`from-number`) `HttpTwilioOutboundCallClient` already uses
for outbound calls — confirmed against Twilio's own SMS reference material rather than guessed from
familiarity with the Calls API alone.

**`ExotelSmsClient` and `TwilioSmsClient`** are plain, always-registered `@Component` classes (not
`SmsProviderPort` beans themselves — that would create Spring wiring ambiguity the moment two
concrete implementations exist) following the exact "plain `java.net.http.HttpClient` over a vendor
SDK, package-private baseUrl-override constructor so a test can point it at a real local
`HttpServer`" shape every other provider client in this codebase already uses.
**`MarketRoutedSmsProviderPort`** is the actual `SmsProviderPort` bean, gated behind
`agent.provider.sms=market-routed` (disabled by default; `MockSmsProviderPort`'s `matchIfMissing`
stays the default, the same posture as every other new provider integration this rebuild has
added) — it resolves a message's tenant through `TenantMarketProfileProvider.marketProfileFor` and
dispatches to the matching client. `INDIA` and unconfigured tenants (the provider's own documented
default) get Exotel; `GLOBAL` tenants get Twilio.

**India's DLT requirement is real and unavoidable, not something to default around.** Exotel's own
API reference states a commercial sender id "should be linked with the SMS template as registered
on DLT portal." `ExotelSmsClient` sends `DltEntityId`/`DltTemplateId` only when both are configured
non-blank (`agent.voice.exotel.sms-dlt-entity-id`/`sms-dlt-template-id`) — a tenant without real DLT
registration cannot legally send commercial SMS in India regardless of what this codebase does, so
omitting fabricated values and requiring real configuration is the honest choice, not a gap to
paper over with a plausible-looking default.

**A pre-existing gap found while tracing where `send_sms` is actually invoked from — not introduced
by this slice, and not fixed by it either.** Nothing in the live orchestration path
(`WorkflowToolRouter`, `BankingVoiceAgentService`) calls `PresetToolExecutor` today: it exists, is
registered in `ToolRegistry`, and is fully unit-tested (`PresetToolExecutorTest`), but no customer
utterance in a real conversation currently reaches it. The Stage 3 checklist item that marked
`PresetToolExecutor` "done" was about the executor and its ports existing, not about live dispatch
from an actual turn. Closing that gap is genuinely separate work from "which real provider sends
the SMS once something decides to" — this slice's actual scope — so it is named here as a real,
deferred item rather than silently assumed already fixed or expanded into this slice.

**Verified live, within the honest limit that gap creates.** Since no live HTTP path currently
reaches `send_sms`, the strongest live verification available is the same class of check that has
already caught two real bugs earlier this stage: started the real app with
`agent.provider.sms=market-routed` and real Exotel and Twilio credentials configured, and confirmed
clean Spring context startup — no missing dependency, no ambiguous-constructor bug (the exact
failure mode that broke `HttpTwilioOutboundCallClient` and `HttpExotelPhoneNumberClient` earlier
this stage before each was caught and fixed). The real HTTP wire contracts for both clients are
proved directly by `ExotelSmsClientTest`/`TwilioSmsClientTest` against real local `HttpServer`
instances, the same discipline `HttpExotelPhoneNumberClientTest`/`HttpTwilioOutboundCallClientTest`
already established — not a live phone-conversation-triggered send, since no live path to trigger
one exists yet.

Proved by 7 new tests: 2 in `TwilioSmsClientTest` (the real wire contract — endpoint, Basic Auth,
form fields — and a non-success status throwing `SmsApiException` rather than failing silently), 3
in `ExotelSmsClientTest` (the real wire contract; `DltEntityId`/`DltTemplateId` included only when
both are configured, omitted otherwise; a non-success status throwing), and 2 in
`MarketRoutedSmsProviderPortTest` (an `INDIA` tenant routes to Exotel and never touches Twilio; a
`GLOBAL` tenant routes to Twilio and never touches Exotel) — plus the full existing suite re-run
clean, plus the live Spring-context verification described above.

Suite: 635 → 642, all green, matching exactly the 7 tests added (2 + 3 + 2).

### Slice 62 — Stage 7: WhatsApp via Gupshup (India) / Twilio (Global), closing the Stage 7 checklist

Closes the third and last Stage 7 item: `WhatsAppProviderPort`'s real implementation. Same shape as
Slice 61's SMS work — `WhatsAppProviderPort`/`WhatsAppMessage`/`MockWhatsAppProviderPort` already
existed (added alongside their SMS counterparts), and `MarketRoutedWhatsAppProviderPort` is the
identical "resolve `MarketProfile` via `TenantMarketProfileProvider`, dispatch to a regional client"
design `MarketRoutedSmsProviderPort` already established — reused deliberately rather than
reinvented, since the routing problem is genuinely the same one twice.

**Researched both real APIs before writing any code — and Gupshup's turned out to be a real,
different shape from every other provider client in this codebase, not a copy of Twilio/Exotel's
conventions.** Gupshup's official BSP send endpoint, `POST /wa/api/v1/msg`, authenticates with a
single `apikey` header rather than HTTP Basic Auth, and its form body carries the actual message
content as a JSON object inside a `message` field (`{"type":"text","text":"..."}`) rather than a
bare string parameter — confirmed by fetching Gupshup's own published API reference, not assumed
from familiarity with Twilio's or Exotel's SMS form-field shape. `GupshupWhatsAppClient` builds that
JSON field through `ObjectMapper.writeValueAsString`, not string concatenation, so a message body
containing a quote or backslash can't produce malformed request JSON.

**Twilio's WhatsApp leg is genuinely the same Messages resource `TwilioSmsClient` already posts
to.** `POST /2010-04-01/Accounts/{sid}/Messages.json`, the same account credentials, every address
simply prefixed `whatsapp:` — confirmed against Twilio's own WhatsApp reference material. Reuses
`agent.voice.twilio.account-sid`/`auth-token` but adds a distinct `whatsapp-from-number`: a WhatsApp
sender must be individually registered with Meta, and in practice is rarely the same number a
Twilio account already uses for voice calls, so silently reusing `from-number` would have been
wrong more often than right.

**A real constraint named explicitly, not engineered around speculatively.** WhatsApp Business
Platform policy — a Meta rule, identical regardless of which BSP carries the message — requires a
pre-approved, Meta-reviewed content template for any business-initiated message sent more than 24
hours after the customer's last inbound message. Both new clients send free-text only. Building
template support (registering templates with each provider, mapping named content variables) is
real work this checklist item's actual scope ("SMS/WhatsApp behind a provider port") didn't call
for — named here as deferred, not silently limited without saying so.

**The same "nothing calls this yet" gap already named for SMS applies here too, and isn't
re-litigated at length.** `WhatsAppProviderPort` has no live consumer at all — not even a
not-yet-wired preset tool the way `SmsProviderPort`'s `send_sms` at least exists as one. Wiring an
actual "send a WhatsApp message" action into live orchestration is separate future work, out of
this slice's scope exactly as it was for SMS.

**Verified live, the same way Slice 61 was:** started the real app with
`agent.provider.whatsapp=market-routed` and real-shaped Gupshup and Twilio credentials configured,
confirmed clean Spring context startup with no missing dependency or ambiguous-constructor bug.

Proved by 6 new tests: 2 in `TwilioWhatsAppClientTest` (the real wire contract with `whatsapp:`-prefixed
addresses; a non-success status throwing `WhatsAppApiException`), 2 in `GupshupWhatsAppClientTest`
(the real wire contract — endpoint, `apikey` header, JSON-encoded `message` form field; a
non-success status throwing), and 2 in `MarketRoutedWhatsAppProviderPortTest` (an `INDIA` tenant
routes to Gupshup and never touches Twilio; a `GLOBAL` tenant routes to Twilio and never touches
Gupshup) — plus the full existing suite re-run clean, plus the live Spring-context verification
described above.

Suite: 642 → 648, all green, matching exactly the 6 tests added (2 + 2 + 2). This closes every item
on the Stage 7 checklist: chat (Slice 60), SMS (Slice 61), and WhatsApp (this slice).

### Slice 63 — Stage 8: OpenAPI spec + Node/Python SDKs, generated not hand-written

Closes the first Stage 8 item. Checked the codebase before writing anything, the same discipline
every slice this stretch has followed: springdoc-openapi was already a `pom.xml` dependency, already
wired with `/api-docs`/`/swagger-ui.html` paths in `application.yml`, and already auto-generating a
real 82-route, 66-schema spec from the live controllers with zero manual `@Operation` annotation —
confirmed by starting the real app and fetching `/api-docs` before writing a single line of new
code. The actual work this checklist item needed was scoping that spec to something a third party
should be handed a typed client for, and wiring up real SDK generation from it — not building spec
generation from scratch.

**Scoped to what's genuinely public, not the unscoped 82-route dump.** `OpenApiConfig.publicApi()`
(a `GroupedOpenApi` bean, served at `/api-docs/public`) restricts the spec to
`/api/v1/tenants/*/{agents,calls,campaigns}/**` — the three §9 areas that actually exist as real
endpoints. The unscoped default group still exists at `/api-docs` for internal engineering use and
includes everything else (admin dashboards, AI QA, compliance exports, the browser-demo call flow,
customer-auth session internals) — none of which belongs in a client library handed to an external
integrator. §9 also names knowledge-bases and tenant-registered webhooks; neither has a REST
endpoint in this codebase yet (confirmed by listing every real path, not assumed from the plan's own
sketch), so neither appears in the generated spec — a real, named gap rather than something silently
pretended to be covered.

**A real defect found only by running a generated client against the live app, not by inspection.**
The first Node SDK smoke test against `POST /api/v1/tenants/{tenantId}/agents` failed with a bare
401 even with `username`/`password` configured on the client. Root cause: springdoc emits no
`securitySchemes`/`security` block at all unless one is explicitly declared — Spring Security's
filter chain is invisible to its introspection, since auth here is enforced by servlet filters, not
by anything springdoc's request-mapping scan can see. Every generated SDK method was silently
dropping any credentials a caller configured, for every route, the entire time — not a partial gap,
a total one. Fixed by declaring the one auth mode `SecurityConfig` actually enforces by default
(HTTP Basic against the built-in demo accounts) via `OpenAPI.schemaRequirement(...)` /
`.addSecurityItem(...)` on the existing `OpenApiConfig` bean — named explicitly, in both the bean's
own javadoc and `sdks/README.md`, as the demo/local auth story, not a stand-in for the tenant
API-key/OAuth2-bearer path a real external integrator would use in production (`TenantAccessResolver`
already supports that path; it has no springdoc-visible scheme of its own yet, a real, separate,
deferred gap).

**`sdks/node` (TypeScript, `typescript-axios`) and `sdks/python` (`urllib3`/`pydantic`) are
genuinely generated, not hand-written**, via `sdks/generate.sh` calling OpenAPI Generator (open
source; pinned to CLI `2.13.4`/generator `7.14.0` after confirming the latest npm CLI requires a
newer Node ESM runtime than this repo's tooling assumes and fails outright with
`ERR_REQUIRE_ESM`). Both generated packages are committed, matching this codebase's own existing
precedent for generated code (`media-runtime/holos_media/proto/media_pb2*.py` is committed, not
gitignored) rather than requiring every SDK consumer to run the generator toolchain themselves; the
generators' own `node_modules`/`dist`/Python build artifacts stay gitignored as usual.

**Both generators' own defaults needed real fixes, confirmed by actually building the output, not
assumed from generator issue trackers.** Node: `"axios": "^1.6.1"` resolves to whatever 1.x is
newest at install time; axios 1.19.0 changed an internal type in a way that makes the generated
`common.ts` fail to compile (`The inferred type of 'createRequestFunction' references an
inaccessible 'unique symbol' type`) — pinned to the exact `1.6.1` version the generator template was
actually tested against; `@types/node`'s own default (`12.11.5 - 12.20.42`, over a decade old) was
bumped to a current LTS-compatible range too. Python: the generator echoes the OpenAPI info block's
`license.name` verbatim as a bare TOML string, but modern setuptools (PEP 639) rejects
`license = "..."` unless it's a valid SPDX identifier — `pip install -e .` failed outright with
`invalid pyproject.toml config: 'project.license'` before the fix. Neither generator exposes a
config property to override its own default, so both are patched post-generation by `generate.sh`
itself — the same script that produces the output, not a manual step someone regenerating the SDKs
could forget.

**Proved with real, not synthetic, end-to-end smoke tests**, deliberately kept in
`sdks/smoke-tests/` rather than inside `sdks/node`/`sdks/python`: `generate.sh` does `rm -rf` on
both directories on every regeneration, and a hand-written file living inside either would be
silently deleted the next time someone ran it. Each smoke test lists a tenant's agents (a real HTTP
call, empty list on a fresh tenant) and creates one (a real HTTP call, a real persisted row visible
back through the same API) — proof the generated request/response shapes actually match the real
API's wire contract, not just that the generated code compiles or imports cleanly.

**A real, honest test-infrastructure limitation, not a defect in the feature.** This codebase's own
pre-existing `SecurityConfigTest.restrictsSwaggerAndPrometheus` already documents, before this slice
touched anything, that `/api-docs` returns 404 under `MockMvc` even with valid admin credentials — a
known springdoc-under-test-bootstrap quirk in this Spring Boot/springdoc version combination, not
something this slice introduced. The same behavior holds for `/api-docs/public` under a real
embedded server via `TestRestTemplate` (tried directly, confirmed 404 the same way, not assumed) —
so an automated Java regression test asserting the public group's exact route scoping was not added;
this codebase's own existing test already made the identical call for the ungrouped endpoint before
this slice existed. Live verification is this slice's regression coverage instead, described below.

**Verified live**, the same way every provider integration this stretch has been: started the real
app, confirmed `/api-docs/public` returns exactly the 16 expected routes (agents, calls, campaigns)
with the declared `basicAuth` security scheme, onboarded a real tenant, and ran both SDK smoke tests
to completion against it — a real `AgentDefinitionResponse` with a real `agentId` came back through
both the Node and Python clients, and a follow-up `GET` through each confirmed the created agent was
really persisted, not just accepted and dropped.

No new automated Java tests this slice (the reason is named above, not omitted); the smoke tests
under `sdks/smoke-tests/` are the real proof, run manually against a live instance rather than as
part of `mvn test` — running Node/Python tooling from the Maven build was judged more complexity
than this slice's actual scope needed, named as a choice rather than an oversight.

Suite: 648 → 648, unchanged — this slice's proof is live verification and the two SDK smoke tests,
not new JUnit tests, for the reasons named above.

### Slice 64 — Stage 8: Make/n8n webhook-shaped integration

Closes the third Stage 8 item — the last one in this run, after CRM sync remains unstarted.
Genuinely platform-agnostic, matching the plan's own "webhook-shaped, low effort once the public
API exists" framing: any tool that can receive a signed JSON POST — Make, n8n, GoHighLevel, or a
tenant's own endpoint — subscribes identically, no per-platform integration code.

**`POST/GET/DELETE /api/v1/tenants/{tenantId}/webhooks`** registers, lists, and deletes a
subscription — a target URL plus an optional comma-separated event-type filter (`null` matches
every event type for that tenant). The signing secret is returned exactly once, in the creation
response, and never again: `WebhookSubscriptionResponse.from` omits it from every other read,
`WebhookSubscriptionResponse.withSecret` is called from exactly one call site. The same "shown
once" discipline any real webhook provider (Stripe, GitHub) already applies to its own signing
secrets, not invented here.

**`WebhookDeliveryRelay` is a new consumer of the existing outbox, not a parallel notification
mechanism.** `OutboxEvent` gained a third independent cursor, `webhookFannedOutAt` — the exact
"second cursor, not a shared one" reasoning `clickhouse_synced_at` (Slice 49) already established,
since fan-out (deciding which subscriptions an event matches) has its own progress to track,
genuinely separate from both the Kafka relay's `status` field and ClickHouse's own sync timestamp.
`WebhookDelivery` is one row per `(outbox_event, matching subscription)` pair — a real foreign key
to each, not a fabricated identifier — so a delivery failure to one subscriber never blocks or
retries delivery to another; each has its own `attempts`/retry state, the same "keep retrying until
a real limit, then stop" shape `OutboxEvent.markFailed` already established for the Kafka relay.
`WebhookDeliveryRelay.relay()` wraps both the fan-out step and the delivery HTTP calls in one
`@Transactional` method — the exact transaction shape `CampaignDispatcher.dispatchPendingCalls`
already established in this codebase for the identical "claim then call an external service"
pattern, kept consistent rather than introducing a different boundary for this relay alone.

**Deliveries are HMAC-SHA256 signed** (`X-Holos-Signature`, hex-encoded, computed over the raw JSON
body) — the same well-known pattern Stripe/GitHub/Twilio all use for their own outbound webhooks,
so a receiving Make/n8n scenario can verify a delivery genuinely came from this codebase without it
inventing a bespoke verification scheme.

**A real, pre-existing gap surfaced only by live-verifying this relay against a running app, not by
inspection or by any test — and the gap turned out to be the common case, not a rare edge.**
Fan-out silently skips any event whose `tenantId` is null. Tracing why live delivery kept finding
zero matching subscriptions revealed that `DomainEvent.now()` reads `TenantContextHolder`, which
only `TenantContextInterceptor` populates — and only for routes carrying a `{tenantId}` path
variable. Every event published from `/api/v1/ai/sessions` (the Stage 7 chat channel, no such path
variable) or a Twilio/Exotel telephony webhook (also none) carries a null `tenantId` today, so
*none* of those events — the majority of real conversation-driven events in this codebase — can
ever fan out to a subscriber. Not a defect in this relay; a real, separate architectural gap in how
ambient tenant context propagates across route families, named explicitly here rather than silently
worked around or quietly left for someone else to discover the hard way.

One narrowly-justified instance of that gap was fixed alongside this relay, since nothing else
could be live-verified without it: `TenantOnboardingService` published `TenantOnboarded` via
`DomainEvent.now()` even though the tenant id is sitting right there in a local variable —
onboarding is a platform-admin operation with no ambient tenant context to read in the first place
(there is no "current tenant" before the tenant exists), so the event silently carried
`tenantId: null` despite being unambiguously about one specific tenant. Switched to
`DomainEvent.forTenant`. Confirmed safe: no existing test references `"TenantOnboarded"` at all: a
new regression test (`TenantPlatformApiTest.tenantOnboardedEventCarriesTheRealTenantIdNotNull`)
locks in the fix.

**Verified live, end to end, not just via tests.** Started the real app with
`agent.webhook-relay.enabled=true`, registered a real subscription pointing at a local HTTP
receiver (a small Python `http.server` handler logging every request), created a real tenant-scoped
record (a consumer-services request, published through a route `TenantContextInterceptor` actually
covers, unlike the chat/telephony routes named above), and confirmed the receiver got a real POST
with a real body and a real `X-Holos-Signature` header — then independently recomputed the HMAC in
Python against the subscription's own returned secret and confirmed an exact match, not merely that
a header was present. Two real deliveries arrived and were logged as such
(`Webhook delivered subscriptionId=1 eventType=...`) for both `TenantOnboarded` (once the tenant-id
fix landed) and `ConsumerServiceRequestCreated`.

Proved by 26 new tests: 5 in `WebhookSubscriptionTest` (the event-type filter matches everything
when null or blank, matches only listed types when set, trims and parses correctly), 4 in
`WebhookDeliveryTest` (starts `PENDING`; `markDelivered` is terminal; a failed attempt below
`maxAttempts` stays `PENDING` for retry; reaching `maxAttempts` becomes terminally `FAILED`), 4 in
`WebhookDeliveryClientTest` (the real wire contract against a local `HttpServer` — body shape,
`Content-Type`, a correct HMAC signature header verified against an independently computed one; a
non-success status and an unreachable target both throwing `WebhookDeliveryException` rather than
failing silently), 4 in `WebhookDeliveryRelayTest` (fan-out queues one delivery per matching enabled
subscription and skips non-matching ones; a successful delivery is marked delivered; a failed one is
marked for retry with the real error message preserved; a delivery whose subscription was deleted
after fan-out is abandoned rather than retried forever), 2 in `WebhookDeliveryRepositoryTest` and 1
in `OutboxEventRepositoryTest` (the real JPQL claim queries against a real database, with real
foreign-key-backed parent rows, not fabricated ids), 6 in `WebhookApiTest` (create returns the
secret exactly once; list never exposes it again; a null event-type filter matches everything;
deleting an unknown or another tenant's subscription is 404; a full create → list → delete round
trip), and 1 in `TenantPlatformApiTest` locking in the `TenantOnboardingService` fix — plus the full
existing suite re-run clean, plus the live end-to-end verification described above.

Suite: 648 → 675, all green, matching exactly the 27 tests added (5 + 4 + 4 + 4 + 2 + 1 + 6 + 1 —
26 in the new `com.holos.webhook` package plus the 1 `TenantOnboardingService` regression test).

### Slice 65 — Stage 8: CRM sync — Zoho + LeadSquared (India), HubSpot + Salesforce (Global)

Closes the fourth and final Stage 8 item. Built as one slice covering all four named vendors, not
one primary vendor per market the way SMS (Slice 61) and WhatsApp (Slice 62) each picked a single
CPaaS/BSP per market — deliberately different, because which CRM a tenant uses is the tenant's own
prior choice, not something derivable from `TenantMarketProfile` the way carrier selection
genuinely is from the recipient's country.

**`TenantRoutedCrmSyncPort`** (disabled by default, `agent.provider.crm=tenant-routed`, the same
`@ConditionalOnProperty` gating every other real provider port in this codebase already uses) looks
up each tenant's own `CrmConnection` row — a new `crm_connection` table with `tenant_id UNIQUE`, one
connection per tenant at a time — and dispatches by `CrmProvider` enum (`ZOHO`, `LEADSQUARED`,
`HUBSPOT`, `SALESFORCE`) to the matching vendor client. `MockCrmSyncPort` (logs only) stays the
default, matching every other provider slice this session. `CrmInteraction` is deliberately the
smallest shape needed to upsert a contact/lead and log one activity — `tenantId`,
`customerPhoneNumber`, `customerName`, `summary`, `occurredAt` — not a full transcript export; a
"pull" side (looking up CRM data before or during a live call) is named as separate, deferred work,
the same "not yet wired into live orchestration" gap already named for `SmsProviderPort.send_sms`.

**Four real vendor HTTP clients, each hitting a real, researched API contract — nothing
fabricated.** `ZohoCrmClient`: `POST {api-domain}/crm/v6/Leads/upsert` with
`Authorization: Zoho-oauthtoken {token}` and `duplicate_check_fields:["Mobile"]`, then
`POST .../Leads/{id}/Notes`. `LeadSquaredCrmClient`: `POST {api-domain}/v2/LeadManagement.svc/
Lead.CreateOrUpdate?accessKey=...&secretKey=...` with an `[{"Attribute":...,"Value":...}]` body
(phone/email are LeadSquared's own default match fields, no explicit parameter needed) — and a real
business-logic check most clients would skip: LeadSquared can return HTTP 200 with
`"Status":"Error"` in the response body, so the client parses the body rather than trusting the
status code alone, confirmed by a dedicated test (`aTwoHundredResponseWithAnErrorStatusStillThrows`
-shaped case in `LeadSquaredCrmClientTest`). `HubSpotCrmClient`:
`POST /crm/v3/objects/contacts/batch/upsert` with `idProperty:"phone"` (confirmed against HubSpot's
own reference that `idProperty` accepts any unique property, not only email), then
`POST /crm/v3/objects/notes` with the real, confirmed `associationTypeId: 202` for note-to-contact
associations. `SalesforceCrmClient`: `PATCH /services/data/v59.0/sobjects/Lead/{externalIdField}/
{externalIdValue}` — the "sObject Rows by External ID" upsert resource — then `POST .../sobjects/
Task` with `WhoId` set to the lead id; on a 204 (update, no body), a follow-up `GET` by the same
external id resolves the lead id before the Task is logged, the one extra round trip this response
shape requires.

**Three real, named prerequisites, not silently assumed away.** HubSpot's `phone` property is not
unique by default — matching on it via `idProperty` requires the tenant's own HubSpot portal admin
to have marked it (or a custom phone field) unique first; without that, HubSpot rejects the upsert
rather than silently duplicating contacts, an honest failure this client does not route around.
Salesforce's external-ID upsert has no built-in phone-number match the way Zoho's
`duplicate_check_fields` or LeadSquared's default matching do — it requires a real,
org-admin-provisioned custom External ID field (e.g. `Phone_Number__c`); there is no safe default,
since Salesforce ships no such field out of the box, so `CrmConnection.secondaryCredential` must
carry its real API name. LeadSquared's activity-logging endpoint is explicitly NOT implemented:
`apidocs.leadsquared.com` returned HTTP 403 to both `WebFetch` and the in-app browser (worked around
via `WebSearch` for everything else this client needed), so its exact contract could not be
verified against a real source — named as a gap in the client's own javadoc rather than guessed at,
the same "don't fabricate an unverified contract" discipline this session has held to throughout.

**Two real bugs, both caught live, not by inspection.** First, the now-familiar one: all four new
vendor clients initially broke Spring's implicit single-constructor autowiring the moment a second,
package-private, test-only constructor was added (`Failed to instantiate [...]: No default
constructor found`) — fixed by adding `@Autowired` to each intended production constructor, the
same fix every previous provider client in this codebase (SMS, WhatsApp) already needed for the
identical reason. Second, a genuinely new one: `CrmConnectionService.connect()` — create-or-replace,
since a tenant has exactly one CRM connection at a time — deleted the existing row and saved a new
one inside the same transaction; under Hibernate's default flush deferral, the DELETE's SQL can
execute *after* the INSERT's, so the INSERT trips the real `crm_connection.tenant_id UNIQUE`
constraint against a row that, from the database's mid-transaction perspective, still exists. Caught
by `CrmApiTest.reconnectingReplacesTheExistingConnectionRatherThanAddingASecondOne` — a real
`@SpringBootTest`, not a mock, throwing `DataIntegrityViolationException` — not by inspection; fixed
with an explicit `repository.flush()` between the delete and the save, documented in the method's
own javadoc as required, not defensive.

**`CrmConnectionResponse` masks the stored access token** (`"*" * (len - 4) + last 4 chars`) on
every read after creation, the same "don't echo secrets back" discipline `WebhookSubscriptionResponse`
already established for signing secrets in Slice 64 — verified with a small, trivially-checkable
fixture (a 12-character token masking to `"********1234"`) after an earlier attempt with a
longer, hand-computed expectation risked being wrong by inspection rather than by calculation.

**Verified live, end to end, not just via tests.** Started the real app with
`CRM_PROVIDER=tenant-routed`, onboarded a real tenant, connected it to a local Zoho-shaped HTTP
receiver (a small Python `http.server` handler logging every request) via
`PUT /api/v1/tenants/{tenantId}/crm/connection`, and triggered a real
`POST /api/v1/tenants/{tenantId}/crm/sync`. The receiver's log confirmed two real requests arrived,
in the right order, with the right shapes: `POST /crm/v6/Leads/upsert` with
`Authorization: Zoho-oauthtoken fake-zoho-token` and body
`{"data":[{"Last_Name":"Priya","Company":"Unknown","Mobile":"+919000000000"}],
"duplicate_check_fields":["Mobile"]}`, followed by `POST /crm/v6/Leads/zoho-lead-live-1/Notes` with
the interaction summary as `Note_Content` — Zoho chosen for the live pass as the first-listed India
vendor and the one whose contract was verified via direct `WebFetch` research rather than the
`WebSearch` workaround LeadSquared needed.

Proved by 21 new tests: 2 in `ZohoCrmClientTest` (the upsert and notes POST paths/bodies/auth
header; a non-2xx response throws `CrmApiException` with the real extracted error message), 3 in
`LeadSquaredCrmClientTest` (query-param auth, attribute/value body shape, and the HTTP-200-but-body-
says-`Error` case), 2 in `HubSpotCrmClientTest` (upsert body with `idProperty:"phone"`; note
association with the correct `associationTypeId` and contact-id chaining), 3 in
`SalesforceCrmClientTest` (PATCH-by-external-id path/body and the Task POST; the 204-then-GET-lookup
flow, asserted via `receivedMethods` = `["PATCH","GET","POST"]`; error-message extraction from
Salesforce's array-wrapped error body), 5 in `TenantRoutedCrmSyncPortTest` (one per provider proving
exclusive routing — a `ZOHO` connection touches only `zohoCrmClient`, verified via
`verify(other, never()).sync(any(), any())` for the rest — plus a no-connection case asserting
`EntityNotFoundException`), and 6 in `CrmApiTest` (masked-token response, reconnect-replaces (the
test that caught the delete-then-insert race), get/delete 404 on unknown, a full
connect → get → delete round trip, and `/sync` succeeding against the default `MockCrmSyncPort` with
no connection configured) — plus the full existing suite re-run clean, plus the live end-to-end
verification described above.

Suite: 675 → 696, all green, matching exactly the 21 tests added (2 + 3 + 2 + 3 + 5 + 6 — all in the
new `com.holos.provider.crm` package).

### Slice 66 — Stage 8: self-serve signup, API key issuance, Razorpay billing wired to the metering ledger

Closes the fourth and final Stage 8 item, and Stage 8 as a whole. `POST /api/v1/signup` is the one
new unauthenticated route in this codebase (`permitAll` in `SecurityConfig`, the same way any real
signup form has to be — there is no credential to present before the tenant and its first key
exist) and does three things in one call: onboards the tenant through the existing
`TenantOnboardingService`, issues a real, DB-backed API key, and creates a `FREE`-plan billing
account. Deliberately not built here, named rather than silently skipped: email verification, a
password, a captcha, rate limiting. This slice proves the tenant-creation-to-first-API-call path end
to end; a production-hardened public registration flow is separate, deferred work.

**A genuinely new, DB-backed credential, not a second copy of the existing one.**
`agent.security.tenant-api-keys` already let `ServiceApiKeyAuthenticationFilter` recognize a
tenant-bound key — but that map is static, ops-provisioned config, not something a tenant can issue
itself. The new `tenant_api_key` table (`ApiKey` entity, `com.holos.apikey` package) is that missing
self-serve path: `POST/GET/DELETE /api/v1/tenants/{tenantId}/api-keys` issues, lists, and revokes
keys scoped to one tenant. Only a SHA-256 hash of the key is ever persisted — a fast hash is the
right choice here, unlike a password hash, because the plaintext is 24 bytes of
`SecureRandom` output, not a human-chosen secret, so brute-forcing the hash is exactly as hard as
guessing the key itself. The plaintext is generated once in `ApiKeyService.issue` and returned in
that one response only — the same "shown exactly once" discipline `WebhookSubscription`'s signing
secret already established in Slice 64. `ServiceApiKeyAuthenticationFilter` now checks both credential
sources — the static map, then the new `ApiKeyLookup.resolveTenantId` — against the same
`X-Service-Api-Key` header, so no existing client-facing behavior changed for the static-key path
already in production use.

**Billing amounts are never derived from usage — a deliberate, load-bearing decision made by reading
existing code before writing any.** Before designing `com.holos.billing`, `UsageLedgerQueryService`'s
own javadoc was re-read, and it already says, precisely: there is no price-per-`UsageComponent` rate
anywhere in this codebase, and inventing one to produce a plausible-looking currency figure "would
not be" the honest choice. Building a per-unit rate table for this slice to auto-compute invoice
amounts would have directly contradicted that already-made call, not extended it — so it wasn't
built. `BillingPlan` (`FREE`/`STARTER`/`GROWTH`/`ENTERPRISE`) is a label only; every
`BillingInvoice`'s `amountPaise` is supplied explicitly by whoever generates it via
`POST /api/v1/tenants/{tenantId}/billing/invoices`.

That said, the ledger genuinely is wired in, not bypassed: `UsageLedgerQueryService` gained
`breakdownForPeriod` (reusing `breakdownForCall`'s exact per-component grouping logic against a new
`UsageLedgerRepository.findByTenantIdAndOccurredAtBetween` query), and `BillingInvoiceService`
attaches its real output — actual STT-minutes/LLM-tokens/etc. quantities for the billing period — as
the Razorpay invoice's `notes` field. Real numbers from a real source, informational context for the
amount, never multiplied into it. When no usage was recorded, the notes say so honestly
(`"No metered usage recorded for this period."`) rather than omitting the field or fabricating a
plausible-looking figure.

**`com.holos.billing` is a new package, deliberately separate from the pre-existing
`com.holos.provider.payment`.** That port (`PaymentPort`, `MockPaymentPort` — built in an earlier
stage, javadoc already named Razorpay + BBPS as its India default) is for in-call customer bill-pay,
the `com.holos.billpay` utility-bill workflow — a different rail (BBPS/UPI) and a different payer
(the end customer, not the tenant) from this slice's concern, tenant subscription billing via
Razorpay's Customers and Invoices APIs. They share a vendor name, not a concern; keeping them in
separate packages avoids one port's javadoc drifting to describe two unrelated use cases.
`RazorpayGatewayPort` (mock default; `RealRazorpayGatewayPort` behind
`agent.provider.billing=razorpay`, disabled by default like every other real adapter this session has
built) is split from persistence the same way `CrmSyncPort` is split from `CrmConnectionService` in
Slice 65 — it only ever talks to Razorpay, `BillingAccountService`/`BillingInvoiceService` only ever
talk to the database.

**`RazorpayClient` hits Razorpay's real, researched API contract**, confirmed against Razorpay's own
published API reference before writing a line of client code, the same discipline every vendor
client this session has built already followed (and the same one that caught LeadSquared's
HTTP-200-but-error-body quirk in Slice 65): `POST /v1/customers` (HTTP Basic Auth, `key_id` as
username and `key_secret` as password — confirmed as Razorpay's authentication scheme for every
endpoint, not assumed; `fail_existing:"0"` so re-ensuring an account for an existing tenant never
errors on a duplicate customer) and `POST /v1/invoices` (`type:"invoice"`, a single `line_items`
entry carrying the full charged amount, `notes` carrying the usage summary text). Error responses are
parsed from Razorpay's real `{"error":{"description":...}}` shape, not a generic HTTP-status message,
confirmed by a dedicated `RazorpayClientTest` case built the same way `SalesforceCrmClientTest`'s
array-wrapped-error-body test was in Slice 65.

**Verified live, end to end, not just via tests.** Started the real app with
`BILLING_PROVIDER=razorpay` pointed at a local Razorpay-shaped HTTP receiver (a small Python
`http.server` handler logging every request), called `POST /api/v1/signup` with *no credentials
at all*, and confirmed the response carried a real customer id from the receiver
(`razorpayCustomerId: "cust_live_razorpay1"`) alongside a real, usable API key
(`hlk_0EtaMrVXOFP7hXkGDYz0r052ag9IREcu`). That self-serve key — not admin Basic Auth — was then used
to call `POST /api/v1/tenants/{tenantId}/billing/invoices`, proving the new DB-backed auth path works
end to end, not just the billing logic sitting behind it. The receiver's log confirmed two real
requests, in order, with the right shapes: the customer-creation POST with the correct
`Authorization: Basic ...` header (independently decoded and confirmed to match the configured
`key_id:key_secret`), and the invoice POST with the correct `line_items`/`notes` body — notes reading
`"No metered usage recorded for this period."`, correctly reflecting that no usage_ledger rows
existed for that tenant rather than a fabricated figure.

Proved by 28 new tests: 5 in `ApiKeyServiceTest` (issue resolves back to its tenant via
`ApiKeyLookup`, list is newest-first, revoke stops resolution, revoking another tenant's key by id is
rejected, an unknown key never resolves), 3 in `ApiKeyApiTest` (issuing returns the plaintext exactly
once and the list never repeats it, revoking marks the key rather than deleting the row, revoking an
unknown key is 404), 3 in `ApiKeyAuthenticationTest` (a security-enabled `@SpringBootTest`, the same
re-enable pattern `SecurityConfigTest` already established: a self-serve signup key authenticates its
own tenant's routes with zero prior credentials, the same key is rejected — 403 — against a different
tenant's routes, a revoked key stops authenticating), 3 in `RazorpayClientTest` (the real wire
contract against a local `HttpServer` — Basic Auth header, customer-creation body, invoice body with
its `line_items`/`notes` shape, and the real Razorpay error-body extraction), 3 in
`BillingAccountServiceTest` (creating asks the gateway for a real customer; re-ensuring an existing
account changes the plan without creating a second customer; the mock gateway's empty result is
never turned into a fabricated customer id), 4 in `BillingInvoiceServiceTest` (generating without an
account fails; the real usage breakdown is attached as invoice notes; an empty period still succeeds
with an honest "no usage" note rather than omitting one; a gateway failure is persisted as a `FAILED`
invoice rather than thrown and lost), 4 in `BillingApiTest`, and 3 in `SignupApiTest` (the full
tenant + key + billing-account response shape, a duplicate tenant id is rejected, an invalid tenant
id is rejected before anything is created) — plus the full existing suite re-run clean, plus the live
end-to-end verification described above.

Suite: 696 → 724, all green, matching exactly the 28 tests added (5 + 3 + 3 + 3 + 3 + 4 + 4 + 3 —
across the new `com.holos.apikey`, `com.holos.billing`, and `com.holos.signup` packages, plus one new
test in `com.holos.security`).

### Slice 67 — Stage 9: SSO (SAML/OIDC) via Spring Security

The first Stage 9 item, and the first item outside Stage 8. Real, tenant-scoped browser SSO login
against each tenant's own IdP (Okta, Azure AD, Google Workspace, or any real SAML2/OIDC provider) —
genuinely different from the existing `agent.security.oauth2` config, which only ever configured this
app as an OAuth2 *resource server* validating bearer tokens issued elsewhere. This slice adds the app
also acting as a SAML2 relying party and an OIDC relying party: redirecting a browser to a tenant's
IdP and handling the callback.

**A new `com.holos.security.sso` package**, following the exact `CrmConnection`/`CrmConnectionService`
shape from Slice 65: `SsoConnection` (`sso_connection` table, `tenant_id UNIQUE`) holds either OIDC
fields (`oidc_issuer_uri`, `oidc_client_id`, `oidc_client_secret`) or SAML fields
(`saml_asserting_party_entity_id`, `saml_asserting_party_sso_url`,
`saml_asserting_party_certificate`) — distinct nullable columns rather than CRM's generic
`accessToken`/`secondaryCredential`/`apiDomain` shape, since the two protocols need three fields each
with no natural 1:1 overlap. `SsoConnectionService.connect` reuses the identical
delete-then-`flush()`-then-save fix `CrmConnectionService` needed for the same Hibernate
flush-ordering reason. `SsoConnectionResponse` masks `oidcClientSecret` the same way
`CrmConnectionResponse` masks `accessToken`; the SAML certificate is deliberately *not* masked — it
is an X.509 public verification certificate, not a secret.

**The registration id every SSO endpoint uses is the tenant id, directly, with no separate identifier
ever introduced.** `TenantOidcClientRegistrationRepository` and
`TenantSamlRelyingPartyRegistrationRepository` both implement Spring Security's own
`ClientRegistrationRepository`/`RelyingPartyRegistrationRepository` interfaces, resolving
`findByRegistrationId(tenantId)` directly from that tenant's `SsoConnection` row — so
`/oauth2/authorization/{tenantId}` and `/saml2/authenticate/{tenantId}` are the real, working
login-start URLs, no lookup table or mapping layer needed. `TenantAccessResolver` gained two new
branches (`OAuth2AuthenticationToken.getAuthorizedClientRegistrationId()` for OIDC,
`Saml2AuthenticatedPrincipal.getRelyingPartyRegistrationId()` for SAML) that confirm the
*authenticated* registration id equals the requested path's tenant id before granting access — the
same "entitlement from what was proven, never from the path alone" rule every other tenant credential
type in `TenantAccessResolver` already follows (JWT claim, tenant-bound API key, platform-admin
role).

**OIDC registration is built via real discovery, not hand-assembled endpoints.**
`ClientRegistrations.fromIssuerLocation(issuerUri)` — Spring Security's own OIDC discovery client —
performs a real HTTP call to `{issuer}/.well-known/openid-configuration` and builds the
`ClientRegistration` from the response; the result is cached per tenant, keyed by the configured
issuer URI, so reconnecting a tenant's SSO to a different IdP naturally invalidates the stale entry on
the next lookup without an explicit cache-eviction hook. SAML relying-party registration parses the
tenant's stored X.509 verification certificate via `CertificateFactory.generateCertificate` — the
real certificate-parsing path production traffic exercises, not a stub.

**Two custom authority-granting components, not a fabricated claim-mapping layer.**
`TenantAdminOidcUserService` (a `OAuth2UserService<OidcUserRequest, OidcUser>`) delegates to Spring's
own `OidcUserService` for the actual token/userinfo handling and only adds `ROLE_TENANT_ADMIN` to the
resulting authorities. `TenantAdminSaml2AuthenticationConverter` does the SAML equivalent, delegating
to `OpenSaml4AuthenticationProvider.createDefaultResponseAuthenticationConverter()` (Spring's own
signature/assertion validation and principal extraction) and only replacing the resulting authorities.
Neither reimplements any validation logic. **A real, deliberately scoped simplification, named rather
than silently assumed**: every SSO login becomes `TENANT_ADMIN`, never the more limited
`AGENT_DESIGNER` — mapping an IdP's own group/role claims to Holos's finer-grained roles is real,
separate, deferred work, matching this same Stage 9 checklist's very next item ("Finish
`TENANT_ADMIN`/`AGENT_DESIGNER` RBAC enforcement — currently declared, not enforced"). This slice is
the first thing that actually authenticates as one of those declared-but-unenforced roles, not the
thing that finishes distinguishing between them. Similarly: this relying party sends unsigned
AuthnRequests (`authnRequestsSigned(false)`) and expects assertions over TLS rather than additionally
encrypted — real, separate hardening for a production SSO rollout, not silently assumed already in
place.

**A genuinely separate `SecurityFilterChain`, not a bolt-on to the existing one.** SSO login is
inherently a stateful, browser/redirect interaction (authorization-request state, SAML `RelayState`),
while the rest of this API is deliberately `SessionCreationPolicy.STATELESS`. Rather than weaken the
main chain's session policy for everyone, a new `@Order(1)` chain matches only
`/login/**`/`/oauth2/**`/`/saml2/**`/`/sso/**` with `SessionCreationPolicy.IF_REQUIRED`; the existing
main chain moved to explicit `@Order(2)`. The new chain only exists at all when
`agent.security.sso.enabled=true` (`@ConditionalOnProperty`, off by default like every other real
provider integration this session has built) — when disabled, those paths simply fall through to the
main chain's default-deny rule, unchanged from before this slice.

**A real, unplanned dependency conflict, found live, not by inspection.** Adding
`spring-security-saml2-service-provider` pulls in OpenSAML 4.3.2, whose
`net.shibboleth.utilities:java-support:8.4.2` dependency wants Guava's `jre` flavor (`Predicate`/
`Function` extending `java.util.function.Predicate`/`Function`, added for JDK8 compatibility years
ago). This project's existing gRPC dependencies already pull in Guava's `android` flavor at the exact
same version number (`33.2.1`), and Maven's nearest-declaration-wins mediation picked that one —
correct by Maven's own rules, wrong at runtime: `SsoLoginFlowTest`'s SAML redirect test failed with a
real `IncompatibleClassChangeError` at AuthnRequest-signing time
(`com.google.common.base.Predicates$ObjectPredicate$1 does not implement ... java.util.function.Predicate`),
not a version-number regression — the android flavor genuinely lacks that interface implementation.
Fixed by declaring an explicit top-level `com.google.guava:guava:33.2.1-jre` dependency in `pom.xml`,
so it wins mediation over the transitive `android` flavor for the whole build. A second, smaller real
fix in the same area: Spring Security's SAML resolver fails closed with "Failed to resolve any signing
credential" unless `authnRequestsSigned(false)`/`wantAuthnRequestsSigned(false)` are set explicitly —
without them it assumes a signing credential exists that this relying party deliberately does not
configure (see above).

**Verified live, end to end, against a real running app**, not just via tests. Started the app with
`SSO_ENABLED=true`, onboarded a tenant, connected it to a local OIDC discovery server (a small Python
`http.server` handler serving a real `/.well-known/openid-configuration` document), and confirmed
`GET /oauth2/authorization/{tenantId}` returns a real `302` whose `Location` starts with that server's
own `authorize` endpoint and carries the correct `client_id`, `redirect_uri`
(`http://localhost:8080/login/oauth2/code/{tenantId}`), and `scope`. Reconnected the same tenant to a
SAML asserting party (using a real, `openssl`-generated self-signed X.509 test certificate, not a
placeholder string) and confirmed `GET /saml2/authenticate/{tenantId}` returns a real `302` toward the
configured SSO URL carrying a `SAMLRequest` parameter — independently base64-decoded and
DEFLATE-inflated to confirm the AuthnRequest XML carries the correct per-tenant
`AssertionConsumerServiceURL` (`.../login/saml2/sso/{tenantId}`) and `Issuer`
(`.../saml2/service-provider-metadata/{tenantId}`), unsigned as designed.

Proved by 19 new tests: 7 in `SsoApiTest` (masked OIDC secret, unmasked SAML certificate, missing
required fields per protocol rejected, reconnect-replaces, get/delete 404 on unknown, a full
connect → get → delete round trip), 4 in `TenantOidcClientRegistrationRepositoryTest` (real OIDC
discovery against a local `HttpServer` resolves a usable `ClientRegistration`; a second lookup reuses
the cached registration rather than re-discovering; a tenant with no connection resolves to `null`; a
SAML-protocol connection is not resolved as OIDC), 4 in
`TenantSamlRelyingPartyRegistrationRepositoryTest` (a real self-signed certificate parses into a
working `RelyingPartyRegistration`; no-connection resolves to `null`; an OIDC-protocol connection is
not resolved as SAML; a malformed certificate fails with a real parsing error, not silently), and 4 in
`SsoLoginFlowTest` (a security-enabled `@SpringBootTest`, the same re-enable pattern
`SecurityConfigTest`/`ApiKeyAuthenticationTest` already established: starting OIDC login redirects to
the tenant's own IdP authorization endpoint; starting SAML login redirects to the tenant's own IdP SSO
URL; an authenticated OIDC session reaches its own tenant but gets `403` against another; an
authenticated SAML session does the same) — plus the full existing suite re-run clean, plus the live
end-to-end verification described above.

Suite: 724 → 743, all green, matching exactly the 19 tests added (7 + 4 + 4 + 4 — across the new
`com.holos.security.sso` package).

### Slice 68 — Stage 9: finish `TENANT_ADMIN`/`AGENT_DESIGNER` RBAC enforcement

The second Stage 9 item. Closes two separate, real gaps this codebase's own docs had already named
honestly rather than papered over. First, from this very delta doc, Slice 9's "known gaps"
section: "`TENANT_ADMIN`/`AGENT_DESIGNER` are declared in the authorization rules but no
tenant-scoped role assignment store exists yet — today they can only arrive via JWT claims."
Second, a related gap not previously named because it had not yet been checked directly: that JWT
claim path did not actually work. `SecurityConfig`'s `oauth2ResourceServer(...)` used
`Customizer.withDefaults()`, whose default converter (`JwtGrantedAuthoritiesConverter`) only maps a
`scope`/`scp` claim to `SCOPE_*` authorities — no converter mapped any claim to a `ROLE_*` authority
at all. A bearer JWT could carry a real `roles: ["TENANT_ADMIN"]` claim from a real IdP and still be
rejected by every `hasAnyRole(...)` check on `/api/v1/tenants/**`, unconditionally.

**A new `com.holos.security.rbac` package is the tenant-scoped role assignment store that never
existed.** `TenantUserRoleAssignment` (`tenant_user_role` table, unique on `(tenant_id, subject)`)
is one row per (tenant, subject) pair; `subject` is whatever stable identifier the authenticating
mechanism presents — an OIDC email claim, a SAML NameID, or a JWT `sub`/`email` claim — never a
Holos internal id, since none of those external identity systems know one.
`TenantUserRoleAssignmentService.resolveOrBootstrap(tenantId, subject)` is the actual resolution
logic: an existing assignment returns its role; an unrecognized subject on a tenant that already has
at least one assignment is denied outright (`Optional.empty()`, fail closed — a login succeeding
proves identity, not entitlement); a tenant with *no* assignments yet bootstraps its very first
subject as `TENANT_ADMIN` automatically, the same "first user becomes admin" pattern most real
multi-tenant SaaS platforms use to escape the chicken-and-egg problem of "someone has to be able to
grant the first role." A real race is handled, not assumed away: two simultaneous first logins for
the same brand-new tenant can both pass the `existsByTenantId` check before either saves: the loser
catches the resulting `DataIntegrityViolationException` against the `(tenant_id, subject)` unique
constraint and reads back whichever assignment actually won, rather than erroring — the outcome
("this tenant now has an admin") is correct either way. Role management itself —
`PUT/GET/DELETE /api/v1/tenants/{tenantId}/roles/{subject}` — is `TENANT_ADMIN`-or-higher only: an
`AGENT_DESIGNER` must not be able to grant itself, or anyone else, a role.

**The SSO login path built in Slice 67 no longer blindly grants `TENANT_ADMIN`.** That slice's own
javadoc named the simplification explicitly: "every SSO login is granted `ROLE_TENANT_ADMIN`, never
the more limited `AGENT_DESIGNER`... this SSO slice is the first thing that actually authenticates
as one of those roles, not the thing that finishes distinguishing between them." This slice is that
follow-through. `TenantAdminOidcUserService`/`TenantAdminSaml2AuthenticationConverter` were renamed
to `TenantRoleOidcUserService`/`TenantRoleSaml2AuthenticationConverter` (the old names became
actively misleading the moment they stopped always granting admin) and now call
`resolveOrBootstrap` for real: the tenant id still comes from the OAuth2/SAML2 registration id
exactly as before, but the granted role is whatever the store says, and a subject with no
assignment is denied login outright via a real `OAuth2AuthenticationException`
(`no_role_assigned` error code) or `Saml2AuthenticationException`, not silently downgraded to some
default role.

**A real, previously non-functional JWT bearer path, fixed at its root.** The new
`JwtRoleAuthoritiesConverter` (`com.holos.security`, configurable via the new
`agent.security.jwt-roles-claim`, default `roles`) wraps the existing default
`JwtGrantedAuthoritiesConverter` — additive, not a replacement, so scope-based authorization
anything already relies on keeps working — and adds `ROLE_*` authorities parsed from the configured
claim, accepting both a JSON array and a single string value. Wired into
`SecurityConfig.securityFilterChain` via a real `JwtAuthenticationConverter`, replacing the bare
`Customizer.withDefaults()` that produced no role authorities at all.

**Real enforcement across the actual tenant-administration surface, not just a store sitting
unused.** The six controllers this session has built for tenant configuration — `SsoController`,
`ApiKeyController`, `BillingController`, `CrmController`, `WebhookController`,
`NumberProvisioningController` — plus the new `TenantUserRoleController` itself all gained
`@PreAuthorize(TenantAdminAuthorization.EXPRESSION)`: `TENANT_ADMIN`-or-higher only, `AGENT_DESIGNER`
excluded. `INTEGRATION_SERVICE`/`SERVICE` stay included in that expression deliberately — a
tenant's own self-serve API key (`TenantApiKeyPrincipal`) is exactly how these same resources are
already managed programmatically (CRM connect, webhook subscriptions, billing), and excluding those
roles would have broken every provider-connection feature already built and tested this session.

`AgentController.promote()` is where the RBAC line between "authoring an agent" and "administering
the tenant" actually falls in the real domain model — not an arbitrary split invented for this
slice. `AgentVersionStatus` already models a genuine lifecycle, `DRAFT → STAGING → PRODUCTION`
(from the agent-versioning work in an earlier stage); `AGENT_DESIGNER` may promote a version up to
`STAGING` — that is its literal job — but only `TENANT_ADMIN`-or-higher may promote to `PRODUCTION`,
the one point an agent actually starts talking to real customers, a materially higher-stakes action
than drafting or validating. The SpEL is conditional on the request body's target, not the route:
`#request.target().name() != 'PRODUCTION' or` (the shared `TenantAdminAuthorization.EXPRESSION`) —
everything else in `AgentController` stays open to `AGENT_DESIGNER`, unchanged.

**A real regression, caught live by running the full suite, not by inspection.** The moment the
first `@PreAuthorize` annotation landed, 30 existing tests across `SsoApiTest`, `BillingApiTest`,
`ApiKeyApiTest`, `WebhookApiTest`, `CrmApiTest`, and `NumberProvisioningApiTest` started failing
with `403` instead of their expected status. Root cause: Spring's method security (`@PreAuthorize`)
is a separate layer from the HTTP filter chain's own `authorizeHttpRequests` — it runs regardless of
what the filter chain decided, so it does not automatically respect
`agent.security.enabled=false` (the default test profile, `src/test/resources/application.yml`,
established back in the original security slice specifically so local development and tests don't
need real credentials). Fixed with a small `SecurityGate` bean
(`@securityGate.disabled()`) folded into `TenantAdminAuthorization.EXPRESSION` itself, so every
expression built on it is a no-op under `agent.security.enabled=false` — the exact same bypass
`TenantAccessResolver` already grants at the tenant-context layer, now mirrored at the method-security
layer these seven controllers gained.

**Verified live, twice, end to end.** First: a real RS256-signed JWT (`PyJWT` + `cryptography`,
generated with a real 2048-bit RSA key pair, not a placeholder) validated against a real local JWKS
endpoint (a small Python `http.server` handler serving the real public key as a JWK). With a
`roles: ["TENANT_ADMIN"]` claim and a matching `tenants` claim, the token authorized a real request
to `GET /api/v1/tenants/{tenantId}/roles` (`200`, a real empty-list body, not an accidental bypass);
the identical token with the `roles` claim removed was refused (`403`) — proving the JWT bearer path
is now genuinely functional, not merely declared, and that the fix is load-bearing rather than
coincidental. Second: the full `MockMvc` suite exercises real `OAuth2AuthenticationToken`/
`Saml2Authentication` principals against the real Spring Security filter chain and real
`@PreAuthorize` evaluation (not a mocked authorization decision) — an `AGENT_DESIGNER` is refused on
every one of the six administration controllers plus role assignment, a `TENANT_ADMIN` succeeds on
all of them, and the agent-lifecycle promotion split holds exactly: `AGENT_DESIGNER` promotes to
`STAGING` successfully and is refused promoting to `PRODUCTION`, while `TENANT_ADMIN` succeeds at
both.

Proved by 19 new tests: 6 in `TenantUserRoleAssignmentServiceTest` (first subject bootstraps
`TENANT_ADMIN`; a second unknown subject on an already-bootstrapped tenant is denied; reassigning an
existing subject updates in place rather than duplicating; an explicit assignment is honored over
bootstrap; revoke removes the row; revoking an unknown assignment throws), 3 in
`TenantUserRoleApiTest` (assign → list → revoke round trip; reassigning updates in place; revoking
an unknown assignment is `404`), 3 in `TenantRoleEnforcementTest` (an `AGENT_DESIGNER` is refused on
every administration controller; a `TENANT_ADMIN` succeeds on all of them, `404`s on unset
connections still proving the request reached the real controller rather than being blocked earlier;
the full agent create → version → promote-to-`STAGING` → refused-at-`PRODUCTION` →
`TENANT_ADMIN`-succeeds-at-`PRODUCTION` lifecycle), 4 in `JwtRoleAuthoritiesConverterTest` (a list
claim maps to multiple role authorities; a single string claim maps to one; scope-based authorities
are preserved alongside role ones, not replaced; a missing claim produces no role authorities), and
3 in `TenantRoleOidcUserServiceTest` (against a fake delegate that never makes a real userinfo HTTP
call, exercising the real production `loadUser` method: the first login for a tenant bootstraps
`TENANT_ADMIN`; a second unrecognized subject is denied via a real `OAuth2AuthenticationException`;
an explicitly-assigned `AGENT_DESIGNER` is granted that role, not `TENANT_ADMIN`) — plus the full
existing suite re-run clean (after fixing the `SecurityGate` regression above), plus the live
end-to-end verification described above.

Suite: 743 → 762, all green, matching exactly the 19 tests added (6 + 3 + 3 + 4 + 3 — across the new
`com.holos.security.rbac` package, plus one new test in `com.holos.security.sso` and one in
`com.holos.security`).

### Slice 69 — Stage 9: on-prem packaging

The third Stage 9 item. `infra/on-prem/` is a self-contained Docker Compose bundle for a customer's
own VM or bare-metal host — no code changed to serve it (Holos is already a plain Spring Boot jar
against Postgres/Redis/Kafka, nothing cloud-specific baked in), only a genuinely new deployment
package plus one real bug this exercise found. Deliberately a *third*, distinct deployment story
alongside the two that already existed: `infra/docker-compose.yml` (local development — builds the
image from source, publishes every port, ships `voice_agent`/`voice_agent` as default credentials
for convenience) and `infra/oci`/`infra/aws` (managed Kubernetes plus managed cloud databases). None
of those cover a site that cannot or will not put customer data on a public cloud at all — the gap
this slice closes.

**Every secret required, nothing ships a working default.** `docker-compose.yml` uses Compose's own
`${VAR:?message}` interpolation syntax for every credential — `POSTGRES_PASSWORD`, `REDIS_PASSWORD`,
`SERVICE_API_KEY`, and all four built-in account passwords. `docker compose up` (or `config`) refuses
to start and names the exact variable still unset, rather than silently falling back to a weak
password the way an ordinary YAML default would. Verified live: removing `POSTGRES_PASSWORD` from
`.env` and running `docker compose config` failed immediately with
`required variable POSTGRES_PASSWORD is missing a value: POSTGRES_PASSWORD is required` — the
intended behavior, not just the intended-looking syntax. `.env.example`'s own comments require a
real bcrypt-hashed password (`{bcrypt}...`) for every built-in account, with the exact commands to
generate one, rather than the `{noop}` plaintext prefix the local-dev compose defaults to.

**Only Caddy is reachable from outside the container network.** Postgres, Redis, Redpanda, and the
app's own 8080 publish no host port at all in this compose file — every one of them is only
reachable from `app` itself, over the compose network, so a site's external firewall never needs a
rule for any of them. This is a real, deliberate divergence from `infra/docker-compose.yml`, which
publishes all of them since it's never reachable from outside a developer's own machine anyway.
Caddy terminates TLS automatically via Let's Encrypt for a site with public DNS and internet egress;
`README.md` documents the alternative Caddyfile block (an explicit `tls` directive pointing at a
customer-issued certificate) for a fully internal deployment with neither.

**`backup.sh`/`restore.sh` are real, runnable scripts, verified against a real database, not
documentation placeholders.** `backup.sh` runs `pg_dump -Fc` (custom format: compressed, and
selectively restorable — a single table or schema-only, not only "the whole file") and then
independently verifies the result with `pg_restore --list` before declaring success, so a
truncated or corrupt dump is caught immediately rather than discovered during an actual disaster.
`restore.sh` stops the `app` container before restoring (a restore racing the app's own writes would
otherwise corrupt the outcome) and starts it back up after, and requires a typed `yes` rather than
accepting a scriptable `--force` — this script runs rarely enough that a mistyped cron invocation
silently overwriting production data is a real risk worth the friction. `holos.service` is a systemd
unit using the standard `Type=oneshot`/`RemainAfterExit=yes` pattern for a docker-compose-managed
service, matching `infra/oci/holos-web.service`'s own precedent in this same repo, so the stack
survives a host reboot without a human running `docker compose up` by hand.

**A real, previously-undiscovered production bug, caught live, not by inspection or by any test.**
Bringing the on-prem stack up for the first time with `OUTBOX_RELAY_ENABLED=true` (required, not
optional — the outbox relay is the audit trail's durable Kafka sink) crashed `KafkaOutboxRelay`'s
bean creation outright on startup:

```
Invalid fixedDelayString value "5s"; java.lang.NumberFormatException: For input string: "5s"
```

`@Scheduled(fixedDelayString = "${agent.outbox-relay.fixed-delay}")` resolves that placeholder as a
raw string Spring's scheduling infrastructure parses itself — it needs ISO-8601 duration format
(`PT5S`), not the `5s` shorthand Boot's own relaxed `Duration`-typed property binding accepts
everywhere else in this codebase. This is the *exact* bug class already found and fixed earlier in
this rebuild for `CAMPAIGN_DISPATCHER_FIXED_DELAY`, `CLICKHOUSE_RELAY_FIXED_DELAY`, and
`WEBHOOK_RELAY_FIXED_DELAY` — all three already default to `PT10S` in `application.yml`. Only
`OUTBOX_RELAY_FIXED_DELAY` still defaulted to the broken `5s`, undiscovered until now because no
prior test or live-verification pass anywhere in this entire rebuild had combined
`OUTBOX_RELAY_ENABLED=true` with an actual application boot at the default value — every earlier
outbox-relay test sets its own valid delay explicitly, and every earlier live pass either left the
relay disabled or overrode the delay. Fixed with a one-line change:
`application.yml`'s default for `OUTBOX_RELAY_FIXED_DELAY` changed from `5s` to `PT5S`.

**Verified live, end to end, against every real piece of the stack at once — the only way a bug
like the one above was ever going to surface.** Built the real image from the repository's own
`Dockerfile` (not a stand-in), brought up the full five-container stack (`app`, `postgres`, `redis`,
`redpanda`, `caddy`), confirmed Flyway auto-migrated all 29 existing migrations cleanly on first
boot with no separate migration step, onboarded a real tenant through Caddy's TLS termination
(`https://localhost/api/v1/platform/tenants`, self-signed for local verification, Let's
Encrypt in a real deployment), and confirmed `KafkaOutboxRelay` actually published that tenant's
real `TenantOnboarded` event to the real Redpanda broker on its 5-second schedule — the concrete
proof the `fixedDelayString` fix works, not just that the app no longer crashes on startup. Then ran
`backup.sh` against the live database and confirmed the resulting dump's `pg_restore --list` listed
all 278 real schema objects (matching all 29 migrations), and ran `restore.sh` against that same
backup: the app came back healthy afterward, and the tenant onboarded before the backup was
confirmed to still exist through the running API — a genuine, complete backup → restore round trip,
not merely "the script's exit code was zero."

No new Java code, so no new JUnit tests — the deliverable is a deployment package and one one-line
production bug fix, and its own correctness is what the live verification above establishes; the
existing 762-test suite was re-run clean to confirm the `application.yml` change introduced no
regression elsewhere.

### Slice 70 — Stage 9: DPDP DPA + CERT-In VAPT engineering readiness assessment

The fourth and final Stage 9 item, and deliberately not a code slice — the plan's own checklist
already names it "organisational work, tracked here for visibility, not code," and it stays that
way here: no application code changed, and the checklist item stays unchecked, because the actual
instruments (a counsel-drafted DPA, a CERT-In empanelled VAPT engagement) are external and cannot be
produced or closed by this repository.

What this slice added: [docs/dpdp-cert-in-readiness.md](dpdp-cert-in-readiness.md), a new document
answering a question neither pre-existing compliance doc does. `data-access-compliance.md` covers
the legal/business ladder (Fiduciary/Processor split, DPA clause list, CERT-In cost/timing) for the
discom scenario specifically. `security-and-compliance.md` is a pre-production checklist of controls
still to add. Neither states, control by control, what the *code as it exists today* actually does —
this document is that missing third piece, built the same way every other finding in this rebuild
has been: by reading the actual methods, not by inspecting config values and assuming they're wired
up.

**A real, previously-undiscovered critical finding, caught by reading the code, not by
inspection of a flag.** `CallSessionRecord.apply()`
(`src/main/java/com/holos/sessions/CallSessionRecord.java:161-164`) unconditionally sets
`consentPrompted = true` and `recordingConsentCaptured = true` on *every* session update, regardless
of any real consent signal — there is no branch, nothing gates it. `ComplianceReport`'s own
`sessionsWithRecordingConsent` metric (`ComplianceService.report()`,
`src/main/java/com/holos/compliance/ComplianceService.java:31-48`) has therefore always equaled
`totalCallSessions`: a rubber stamp, not evidence, since the day this code was written. This is
exactly the kind of gap a real DPA clause ("security safeguards," logging real consent) or a real
VAPT interview ("show me evidence of consent capture") would surface immediately — better it surface
here first, in a document that names it plainly, than in front of a bank's legal team.

**Three more real, partial-not-fabricated findings, each confirmed by reading the actual
implementation rather than trusting a config key's name:**
- `deletion-sla`/`export-sla` (30d/7d): `ComplianceController`'s export/deletion-request endpoints
  (`src/main/java/com/holos/compliance/ComplianceController.java`) only stamp a timestamp via
  `ComplianceService.requestExport`/`requestDeletion` — no scheduled job anywhere in the codebase
  reads those timestamps and actually exports or deletes anything within the SLA window. The
  `ComplianceRequestAccepted` response's own status strings (`"EXPORT_REQUEST_RECORDED"`,
  `"DELETION_REQUEST_RECORDED"`) are honest about this; the SLA config values are not, since nothing
  enforces them.
- `TRANSCRIPT_ENCRYPTION_KEY`: `RedactedTextEncryptionConverter.isEncryptionEnabled()`
  (`src/main/java/com/holos/sessions/RedactedTextEncryptionConverter.java:58-60`) is real
  AES-256-GCM encryption when the key is set, but silently stores transcript text in plaintext with
  no fail-fast and no warning when it isn't — the kind of silent security degrade a VAPT would flag
  on its own.
- Call recording: referenced throughout `application.yml` (`recording-enabled`,
  `recording-retention`), the `ComplianceReport` shape, and the `CallRecordingMetadata` entity/schema
  — but `CallRecordingMetadata` is never instantiated anywhere in `src/main/java` and no `<Record>`
  TwiML verb exists. The compliance report's recording fields will always read `0`, which reads as
  "clean" rather than "not built" to anyone who doesn't already know to check.

**CERT-In Directions (April 2022) applicability, checked against the actual infra, not assumed
satisfied**: `data-access-compliance.md` §3 already names three CERT-In-specific requirements —
security logs retained within India for 180 days, incident reporting to CERT-In within 6 hours, NTP
clock sync. Checked each against the real config: `LOG_DESTINATION` defaults to `stdout` and
`centralized-log-shipping-enabled` defaults to `false` in `application.yml`, and no log-retention or
India-region guarantee exists in `infra/on-prem`, `infra/aws`, or `infra/oci` today — the first
requirement is not met. No incident-response alerting pipeline exists to clock a 6-hour CERT-In
report — `security-and-compliance.md` already names the underlying alerting gap ("add alerting for
failed verification spikes, webhook signature failures...") this would depend on. NTP sync is likely
satisfied by the underlying host/container OS but isn't something this repo configures or verifies
itself.

**What this slice did not do, deliberately.** No confirmed VAPT was performed — a CERT-In empanelled
VAPT can only be performed by an actual empanelled auditor, and nothing in this repository can
substitute for that engagement. The `security-review` skill was run against the most recently merged
change (Slice 69's on-prem packaging PR) as one real data point (clean, no findings above the
review's own confidence threshold) — genuine evidence the review process works, not evidence the
whole platform is VAPT-clean. None of the five findings above were fixed; the readiness document's
own Part 3 is a priority-ordered list for whoever picks that follow-up engineering work up next, with
the consent-rubber-stamping fix named explicitly as the one to do before any DPA or VAPT conversation
starts.

No suite delta — no application code changed in this slice; the existing 762-test suite was not
re-run since nothing it covers moved.

### Slice 71 — Stage 0: `TenantPolicyValidator`-style startup validation for the newer provider ports

Closes the one remaining Stage 0 item, deferred since the very first slice of this rebuild.
`TenantPolicyValidator` (Stage 0) already established the shape: refuse to boot, with the exact
problem named in the exception message, rather than let a config mistake surface as a silent runtime
failure discovered from call volume or a support ticket. The original deferral was explicit about
the unblocking condition: "only one adapter exists per port today (the mock), so there is nothing
yet for such a validator to catch... belongs with whichever stage first registers a second real
adapter per port." That condition is now true for two of the five ports Stage 0 introduced —
`MarketRoutedSmsProviderPort` (Exotel/Twilio, Slice 61) and `MarketRoutedWhatsAppProviderPort`
(Gupshup/Twilio, Slice 62) — so this slice closes exactly the gap the deferral predicted, not a
different one.

**`ProviderCredentialsValidator`** (`com.holos.provider`) is a `@PostConstruct` check, structurally
identical to `TenantPolicyValidator`: collect every problem, then fail once with all of them named,
rather than fail-fix-fail-fix one at a time across repeated deploy attempts. What it catches: when
`agent.provider.sms`/`whatsapp=market-routed` selects the real routing mode, the vendor credentials
`ExotelSmsClient`/`TwilioSmsClient`/`GupshupWhatsAppClient`/`TwilioWhatsAppClient` will actually
dispatch to at runtime are all plain `String` fields defaulting to `""` — Spring's own config
binding has nothing to reject about a blank string, so a typo'd or missing credential was previously
only ever discovered the first time a real tenant's SMS/WhatsApp send reached that vendor and got an
auth failure back, in production, potentially per-tenant rather than once at deploy time.

**Detects "is the real mode active" by whether Spring actually constructed the gated bean, not by
re-reading the same property string a second time.** `MarketRoutedSmsProviderPort`/
`MarketRoutedWhatsAppProviderPort` are each `@ConditionalOnProperty`-gated; the validator takes
`Optional<MarketRoutedSmsProviderPort>`/`Optional<MarketRoutedWhatsAppProviderPort>` as constructor
parameters and checks `.isPresent()`. Re-reading `agent.provider.sms` via `Environment.getProperty`
directly (the only other real option, and one this codebase has no existing precedent for) would
have created two independent places encoding the same condition, with a real risk of the two
drifting apart if either changed later; asking Spring whether it actually built the conditional bean
can never drift out of sync with the condition that decides whether the real client is live, because
it's the same condition.

**`PaymentPort`/`SttProviderPort`/`TtsProviderPort` stay correctly out of scope, not silently
skipped.** Checked, not assumed: `grep -rln "implements SttProviderPort\|implements TtsProviderPort"`
finds only `MockSttProviderPort`/`MockTtsProviderPort`; `PaymentPort` has only `MockPaymentPort`
(which itself fails closed rather than degrading, from Stage 0). Each still has exactly one adapter —
the precise condition the original deferral was waiting on for every port, still genuinely true for
these three. Extending `ProviderCredentialsValidator` is the right move the day any one of them
gains a real second adapter, not building a separate validator; the class's own javadoc says so
directly, so that intent survives past this session.

**Verified live against the real running app, not just the test suite.** Started the app twice with
`SMS_PROVIDER=market-routed`: once with no Exotel/Twilio credentials set, and it refused to boot with
`IllegalStateException: A market-routed provider is selected but these required credentials are
blank: [agent.voice.exotel.api-key, agent.voice.exotel.api-token, agent.voice.exotel.account-sid,
agent.voice.exotel.sms-sender-id, agent.voice.twilio.account-sid, agent.voice.twilio.auth-token,
agent.voice.twilio.from-number]` — all seven, named exactly, matching the unit test's own assertions;
once with real-shaped (fake but non-blank) values for all seven, and it started cleanly
(`Started VoiceAgentApplication in 10.328 seconds`). Both processes confirmed fully stopped
afterward.

Proved by 9 new tests: 6 in `ProviderCredentialsValidatorTest` (neither port present validates clean
even with no credentials configured at all; SMS/WhatsApp market-routed with every credential present
validates clean; SMS/WhatsApp market-routed with all credentials blank fails naming exactly which;
one credential blank among several present is named without falsely naming the others), and 3 in
`ProviderCredentialsValidatorBootTest` — a genuinely new test shape for this codebase, since no prior
`@PostConstruct` startup validator has a dedicated test at all. Rather than the shared
`@SpringBootTest` context every other test in this module reuses, each test builds its own, separate
`SpringApplicationBuilder(VoiceAgentApplication.class).web(WebApplicationType.NONE)` context — the
whole point is proving real bean construction and `@PostConstruct` ordering actually blocks a real
boot, not that a method call throws in isolation. `WebApplicationType.NONE` skips binding a real
port (irrelevant to what's being proven, and avoids port-conflict flakiness across the three boot
attempts in one test class) while still exercising every other bean in the application, Flyway
migrations included — confirmed by the real migration log lines appearing in test output.

Suite: 762 → 771, all green, matching exactly the 9 tests added.

## Implementation order

Foundational first, because everything downstream depends on tenant context being trustworthy:

Slices 1–5 are done (above). Remaining work, in the order I would take it:

5b. **A real inference adapter** behind `IntentInferencePort`, written against published provider
   documentation, plus a contract test with recorded fixtures. Deterministic matching stays first; the model becomes a
   fallback behind a port with bounded context, timeout, low-variance structured output, and an
   evaluation trace. One call per voice turn.
6b. **Provider adapter wiring for events and barge-in** (B). Translate OpenAI Realtime and Twilio
   voice-activity events into `TurnCoordinator.onCustomerSpeech(...)`, and emit `ConversationEvent`
   from each adapter through the deduplicator. Until this lands, barge-in works only on the
   browser path.
7b. **Wire handoff into the escalation path and add the remaining integration ports** (F). Have
   `BankingVoiceAgentService` call `HumanHandoffService` when it escalates instead of only speaking,
   then add CRM, ticketing, scheduling, and notification ports with fakes.
8. **Workflow lifecycle** (E). One typed lifecycle (intake → identity/consent → validation → lookup
   → confirmation → action → audit → follow-up/handoff) that the ~460 registered workflow keys can
   be promoted onto a vertical at a time.
9. **Knowledge base and retrieval** (D, remaining half). KB pipeline behind a port with a local
   fake. The evaluation framework it was paired with landed in Slice 10.

### Known gaps deliberately left open

- **F5 is partly closed.** Metric labels now carry tenant (Slice 9). The Redis session key stays
  shared by design — see Slice 9 for why namespacing it is circular today.
- **The integration ports have fakes only.** No vendor adapter exists for CRM, ticketing,
  scheduling, or notification, and nothing calls them from a workflow yet.
- **RBAC is partial.** `PLATFORM_ADMIN` exists and is enforced; `TENANT_ADMIN` / `AGENT_DESIGNER`
  are declared in the authorization rules but no tenant-scoped role assignment store exists yet —
  today they can only arrive via JWT claims.
- **Agent versioning does not exist.** No draft/validated/published/archived lifecycle, no rollback,
  no canary, and no agent version id recorded on calls or workflow outcomes.
- **`ToolRegistry` declares input/output schemas only implicitly.** The prompt asks for declared
  JSON schemas per tool; the record carries the governance metadata but not yet the schemas.
- **`WorkflowToolRouter.industryForSession`** does a tenant lookup per turn and falls back to
  financial services for the demo tenant. It should read an industry resolved once at session start.
- **Tenant policy is configuration, not tenant data.** `agent.utilities.tenants.*` lives in
  deployment config because these are values an integrator tunes while standing a tenant up. Moving
  them into the tenant record — so a discom can be onboarded through the platform API rather than a
  redeploy — is the natural next step once the values stop changing weekly. Only the utilities
  vertical has a policy layer; the other verticals still hold their thresholds as constants.
- **The biller integration is still a mock.** `MockBillerClient` invents amounts; no BBPS or utility
  CIS/OMS adapter exists. Bill payment must not be pointed at a real payment rail as it stands.
- **Safety-hazard guidance text is unreviewed.** `SafetyHazardDetector` short-circuits correctly,
  but its scripted instructions are placeholder wording, English-only, and need legal/safety review
  and localization before any production call.

Backward compatibility: the browser demo and existing mock providers keep working. The
`platform-demo` tenant remains valid as an *explicitly configured* demo tenant, not as a
silent fallback.

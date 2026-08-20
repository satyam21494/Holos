# Holos Rebuild Plan — Full Capability Parity With Retell

A backend rebuild plan to match Retell's complete product surface — every feature, not a subset —
built fresh where the current code cannot carry the weight, on India-first infrastructure with a
Global path built in from the start, keeping the parts of Holos that are already ahead of Retell.

Status: **architecture, the nine-stage sequence, and WhatsApp as a channel are confirmed.** This
document is strategy and concrete execution combined — every stage below is meant to convert directly
into tickets, starting at Stage 0.

**What "complete copy" means here, precisely, because the word does two different jobs and only one
of them is buildable:**

- **Capability copy — yes, all of it.** Every feature on retellai.com gets a Holos equivalent:
  both agent types, node-graph builder, tools, knowledge base, telephony stack, post-call analysis,
  AI QA, live monitoring, versioning, batch calling, CRM sync, channels, SDKs, enterprise controls.
  Nothing on their feature list is skipped in this plan.
- **Pixel/brand/code copy — no.** Their UI, copy, and source are not reproduced. This is not a
  hedge — it is what actually wins here. Retell's defensibility is reliability and breadth, not
  button shapes, and copying their literal surface produces something that is legally exposed and
  still loses to them because it is always one release behind.
- **Architecture copy — no, deliberately not 1:1.** Retell runs an LLM every turn on US
  infrastructure priced for a $25–35/hr human agent. That architecture, copied exactly, inherits
  their cost structure — ₹10–18/min against a ₹4–7/min Indian human agent, a losing trade before the
  product does anything. The plan below matches every *capability* while replacing the parts of
  their *architecture* that only make sense in the US.

Companion docs: [technology-stack.md](technology-stack.md) (full reasoning and cost math per
component) · [retell-replication-spec.md](retell-replication-spec.md) (the original teardown) ·
[data-access-compliance.md](data-access-compliance.md) (what actually gates a sale in India).

---

## 1. Full capability inventory

Every item on retellai.com, mapped to what gets built. **Keep** = current Holos code carries forward.
**Rewrite** = current code exists but does not match Retell's capability, gets replaced. **New** =
nothing exists yet.

### Core voice engine

| Retell capability | Verdict | Notes |
|---|---|---|
| Real-time STT→LLM→TTS pipeline | **Rewrite** | Current path works but is not provider-agnostic or India-tuned. Rebuild on a clean streaming pipeline interface |
| ~600ms latency | **Rewrite** | Requires the full pipeline rework in §4 |
| Turn-taking / barge-in | **Keep, extend** | `TurnCoordinator` is the right design; add semantic (model-based) endpointing on top |
| Ultra-realistic voice | **New** | Wire Sarvam Bulbul v3 / Piper behind a `TtsProviderPort` |

### Agent definition

| Retell capability | Verdict | Notes |
|---|---|---|
| Single Prompt Agent | **New** | Does not exist; thin layer over the LLM fallback path |
| Conversation Flow Agent (node-graph) | **Rewrite** | `LifecycleWorkflow` is close in spirit (typed, phase-ordered) but is Java-coded, not data-defined. Needs a serializable graph schema an agent can be *authored into*, not compiled from |
| Drag-and-drop builder UI | **New** | React Flow on the existing frontend |
| Agent versioning (draft/staging/prod, promotion) | **New** | Net-new domain model: `AgentVersion`, `AgentEnvironment` |
| A/B testing between variants | **New** | Depends on versioning existing first |

### Tools / function calling

| Retell capability | Verdict | Notes |
|---|---|---|
| Preset functions (book, transfer, DTMF, SMS, end call) | **Rewrite** | `ToolRegistry` + `ToolAuthorizationService` are the *stronger* design (deterministic gate, model never authorises) — keep that core, add the missing preset tools as new implementations |
| Custom webhook functions | **New** | Tenant-defined HTTP tool with declared JSON schema, called through the existing authorization gate |

### Knowledge base

| Retell capability | Verdict | Notes |
|---|---|---|
| URL / site-crawl / PDF / DOCX / text ingest | **New** | Nothing exists |
| Auto-sync with source | **New** | Scheduled re-crawl + diff |
| Sub-100ms retrieval | **New** | pgvector + BGE-M3 |

### Telephony

| Retell capability | Verdict | Notes |
|---|---|---|
| Twilio / Vonage | **Keep** | Already adapted; Global secondary |
| Exotel | **Keep** | Already adapted; India primary |
| SIP trunking (bring your own carrier) | **New** | LiveKit Agents or Jambonz |
| Branded Call ID | **Replace concept** | India uses TRAI `1600`/`140` series, not caller-ID branding — different mechanism, same trust goal |
| Verified phone numbers | **New** | Carrier attestation flow |
| Batch calling, no concurrency cap | **New** | Campaign scheduler + queue |
| Warm transfer with context | **New** | Extends `HumanHandoffService`, which currently only speaks the handoff, not transfers live audio with state |
| IVR navigation (outbound, DTMF) | **New** | Tool that drives DTMF against a third-party IVR |

### Post-call intelligence

| Retell capability | Verdict | Notes |
|---|---|---|
| Post-call analysis (bool/text/number/selector extraction) | **New** | Tenant-defined schema evaluated against the transcript after each call |
| AI QA (sampled scoring rubrics) | **New** | Configurable sampling, weighted criteria, evidence-linked to transcript |
| Live call monitoring (transcript, sentiment, auto-action) | **New** | Streaming read side over the existing conversation event stream |

### Channels & integrations

| Retell capability | Verdict | Notes |
|---|---|---|
| Voice | **Keep** | |
| Chat (web/in-app) | **New** | Same orchestration core, text transport instead of audio |
| SMS | **New** | Via CPaaS (Exotel/Gupshup India, Twilio Global) |
| **WhatsApp** | **New, add** | Not on Retell's list; bigger than SMS in India — added anyway, confirmed |
| Public API | **New** | REST surface over the domain, versioned |
| Node + Python SDKs | **New** | Generated from the OpenAPI spec once the API exists |
| MCP server | **New** | Thin wrapper once the API exists |
| HubSpot / Salesforce two-way sync | **New** | Zoho + LeadSquared first for India |
| Make / n8n / GoHighLevel | **New** | Webhook-shaped, low effort once the public API exists |

### Enterprise / platform

| Retell capability | Verdict | Notes |
|---|---|---|
| Multi-tenancy | **Keep** | Already entitlement-based, isolated on every read/write/cache/event/metric — ahead of what a from-scratch build would produce in this timeframe |
| SSO | **New** | SAML/OIDC via Spring Security |
| RBAC | **Rewrite** | `PLATFORM_ADMIN` exists; `TENANT_ADMIN`/`AGENT_DESIGNER` are declared but unenforced per the delta doc — finish it |
| PII redaction | **Keep** | `TranscriptRedactor` is already architectural, not a paid add-on — a real differentiator, keep positioning it as free |
| Compliance (SOC2/HIPAA→DPDP/CERT-In) | **New process, not code** | Per data-access-compliance.md; not a backend task |
| On-prem deployment | **New** | Packaging work once the core is stable |
| Audit trail | **Keep** | Transactional outbox with tamper-evident hash is already stronger than typical SOC2-driven logging |

### Commercial

| Retell capability | Verdict | Notes |
|---|---|---|
| Per-minute component metering | **New** | Critical path — nothing charges without it |
| Free tier / self-serve signup | **New** | |
| Dashboard/console | **New** | Read side of everything above |

---

## 2. What stays exactly as-is

Naming these explicitly, because a "build it fresh" instruction can be read as "throw everything
out," and that would cost months for no benefit:

- `TenantAccessResolver` and the tenant isolation model
- `ToolAuthorizationService`'s core invariant: the model proposes, deterministic code authorises
- `TranscriptRedactor`
- The transactional outbox and its tamper-evident hash
- `WorkflowExecutor`'s phase-ordering enforcement (as the *runtime* under the new graph schema —
  see §4.2)
- The evaluation/scenario harness, extended to cover new capabilities as they land
- `agent.utilities.tenants.*` per-tenant policy pattern — becomes the template for per-tenant config
  on every new capability, including the India/Global market profile in §5

Everything else in the inventory above is genuinely new or a genuine rewrite.

---

## 3. What this plan deliberately excludes

Naming the inverse too, so scope stays bounded on purpose:

- Retell's literal UI, copy, or visual design
- Retell's LLM-per-turn architecture (replaced with deterministic-first)
- Telemarketing/auto-dialer as unrestricted outbound (DND/TCCCPR-compliant scoping only, per
  retell-replication-spec.md)
- SOC2/HIPAA (replaced with DPDP + CERT-In, per data-access-compliance.md)
- Branded Call ID as a literal feature (replaced with `1600`/`140` series support)

---

## 4. Target architecture

### 4.1 Split the runtime, keep the control plane

```
┌─────────────────────────────────────────────────────────┐
│  Control plane — Java 21 / Spring Boot  (kept, extended) │
│  tenant isolation · tool auth · workflow graph runtime    │
│  agent/version/KB domain · billing/metering · public API  │
└───────────────────────┬───────────────────────────────────┘
                         │ gRPC
┌───────────────────────┴───────────────────────────────────┐
│  Media runtime — Python  (new)                             │
│  LiveKit Agents · STT/TTS provider adapters · turn detect   │
└──────────────────────────────────────────────────────────┘
```

The control plane is the moat and stays Java. The media runtime is where the ML ecosystem lives and
Python is the only realistic choice — LiveKit Agents, streaming STT/TTS providers, and Sarvam/
AI4Bharat SDKs are Python-first. Doing the whole rebuild in Java means hand-rolling what these
libraries give for free; doing it in Python means rewriting the governance core that already works.
Split it at the gRPC boundary and each side does what it is good at.

### 4.2 Agent definition becomes data, not code

Today `LifecycleWorkflow` is a Java interface — one class per workflow, compiled in. A builder needs
agents to be **authored, not deployed**. New domain:

```
AgentDefinition
 ├─ AgentVersion (draft | staging | production, immutable once promoted)
 │   ├─ type: SINGLE_PROMPT | CONVERSATION_FLOW
 │   ├─ graph: FlowNode[] + FlowEdge[]        (CONVERSATION_FLOW only)
 │   ├─ prompt: String                        (SINGLE_PROMPT only)
 │   ├─ tools: ToolBinding[]                  (references ToolRegistry entries)
 │   ├─ knowledgeBases: KnowledgeBaseRef[]
 │   └─ policy: TenantPolicyRef               (same pattern as agent.utilities.tenants.*)
 └─ tenantId
```

`WorkflowExecutor`'s phase-ordering engine becomes the **interpreter** for `FlowNode[]` at runtime,
rather than each workflow being hand-coded against it. `LifecycleWorkflow` implementations do not
disappear — they become the built-in node types (`meter_reading_submission`, `billing_inquiry`) a
tenant can drop into their own graph alongside custom nodes. The exact schema is in §8.

### 4.3 Repo layout

Minimal churn to what exists. Java stays the root module; the media runtime joins as a sibling.

```
/                              (repo root — unchanged Maven layout)
├── pom.xml
├── src/main/java/com/bankvoiceagent/     (control plane — extended, not replaced)
├── src/test/java/com/bankvoiceagent/
├── media-runtime/              (NEW — Python, LiveKit Agents)
│   ├── pyproject.toml
│   ├── holos_media/
│   │   ├── session.py          (gRPC service impl)
│   │   ├── providers/
│   │   │   ├── stt/            (sarvam.py, indic_conformer.py, mock.py)
│   │   │   ├── tts/            (sarvam_bulbul.py, piper.py, mock.py)
│   │   │   └── turn_detection/ (silero_vad.py, semantic.py)
│   │   └── proto/              (generated from proto/media.proto)
│   └── tests/
├── proto/
│   └── media.proto             (NEW — the Java↔Python contract, §7)
├── web/                        (existing frontend assets — becomes the console, Stage 5)
└── docs/
```

**One cheap cleanup, not blocking anything:** the root Java package is `com.bankvoiceagent`, a name
from before the platform generalised past banking. Worth a mechanical rename to `com.holos` early in
Stage 0 while the codebase is still small enough for an IDE refactor to be a same-day task — it only
gets more expensive later. Not required; flagging it because Stage 0 is the cheapest possible time to
do it.

---

## 5. The India/Global provider matrix

The concrete answer to "best tech for both markets": every external capability sits behind a port
(already the house pattern — see `UtilityCustomerClient`'s three adapters). A new
`TenantMarketProfile` extends exactly the mechanism `TenantPolicyProvider` already proves out for
utilities policy — same field-level-fallback design, one more axis.

```java
public enum MarketProfile { INDIA, GLOBAL }
```

| Port | India default | Global default | Selection |
|---|---|---|---|
| `SttProviderPort` | Sarvam Saarika → self-hosted AI4Bharat IndicConformer past crossover | Deepgram / AssemblyAI | `TenantMarketProfile` |
| `TtsProviderPort` | Sarvam Bulbul v3 + Piper (CPU, fixed prompts) | ElevenLabs / Cartesia Sonic | `TenantMarketProfile` |
| `TelephonyProvider` | Exotel (primary), Ozonetel | Twilio (primary), Vonage | already ported — extend, don't replace |
| `LlmProviderPort` | Sarvam-M / small self-hosted (SGLang) | Claude / GPT frontier | routing already exists in `IntentInferenceGateway` |
| `SmsProviderPort` | Exotel / Gupshup | Twilio | `TenantMarketProfile` |
| `WhatsAppProviderPort` | Gupshup (official BSP) | Twilio WhatsApp Business API | `TenantMarketProfile` |
| `PaymentPort` | Razorpay + BBPS (UPI) | Stripe | `TenantMarketProfile` |
| `KnowledgeBasePort` | pgvector + BGE-M3 | same — no reason to diverge | — |
| Compute region | E2E Networks (MeitY empanelled) / AWS ap-south-1 | AWS us-east-1 / GCP | deployment config, not runtime |
| Compliance profile | DPDP + CERT-In VAPT + TRAI `1600`/`140` | GDPR + SOC2 + HIPAA | policy text + audit config per tenant, not code branching |

**Why this is free, not a new cost:** the ports-and-adapters pattern and the `@ConditionalOnProperty
disabled-by-default-with-a-mock` rule already govern every integration in the codebase. Adding a
second adapter per port is the normal cost of a second adapter — it does not require a second
codebase, a feature flag maze, or a fork. A global customer is a `MarketProfile=GLOBAL` row, not a
different deployment.

---

## 6. Platform technology — same everywhere

The rest of the stack, where India and Global share one choice because there is no reason to
diverge. Full reasoning and cost math for each is in [technology-stack.md](technology-stack.md).

| Component | Choice |
|---|---|
| Control plane | Java 21 / Spring Boot (kept) |
| Media runtime | Python + LiveKit Agents |
| Turn detection | Silero VAD + semantic (model-based) endpointing |
| Vector store | pgvector (already have Postgres) |
| Embeddings | BGE-M3 |
| Analytics store | ClickHouse |
| Recordings | Cloudflare R2, per-tenant swappable for India-residency tenants |
| Events | Postgres outbox (kept) → NATS JetStream if volume demands |
| Metering | OpenMeter or Lago |
| Console frontend | Next.js + shadcn/ui + React Flow (existing UI assets extended) |
| Observability | OpenTelemetry (kept) → SigNoz |

---

## 7. The Java↔Python boundary: what crosses, and what never does

This is the single most important design decision in the split, so it is stated as a rule, not left
implicit: **Python converts audio to text and text to audio. It never decides anything.** The LLM
call, the tool-authorization gate, and the workflow phase transition all stay in Java, exactly where
they are today. Python does not call an LLM and does not invoke a tool.

This matters because it is what keeps the rewrite from quietly weakening the one property the whole
platform is built around — that a model can propose but never authorise. If conversation logic lived
in the media runtime, that guarantee would depend on Python code instead of the
`ToolAuthorizationService` gate, and the rewrite would have spent its safety margin on a language
migration. Keeping the boundary at audio↔text keeps the guarantee exactly where it is.

### `proto/media.proto` — sketch of the contract

```protobuf
syntax = "proto3";
package holos.media.v1;

service MediaRuntime {
  rpc StartSession(StartSessionRequest) returns (StartSessionResponse);
  rpc StreamAudio(stream AudioFrame) returns (stream MediaEvent);   // bidirectional
  rpc EndSession(EndSessionRequest) returns (EndSessionResponse);
}

message StartSessionRequest {
  string call_id = 1;
  string tenant_id = 2;
  ProviderBinding stt = 3;        // resolved from TenantMarketProfile before this call
  ProviderBinding tts = 4;
  string language_hint = 5;       // e.g. "hi-en" for Hindi/English code-switching
}

message ProviderBinding {
  string provider = 1;            // "sarvam" | "indic_conformer" | "deepgram" | "mock"
  map<string, string> config = 2;
}

message AudioFrame {
  bytes pcm16 = 1;
  int64 sequence = 2;
}

message MediaEvent {
  oneof event {
    PartialTranscript partial_transcript = 1;
    FinalTranscript final_transcript = 2;
    TurnBoundary turn_boundary = 3;   // semantic endpointing decision
    BargeIn barge_in = 4;
    AudioOut audio_out = 5;           // synthesized speech, streamed back
  }
}

message FinalTranscript { string text = 1; float confidence = 2; }
message TurnBoundary { bool caller_finished = 1; }
message BargeIn { int64 at_frame = 1; }
message AudioOut { bytes pcm16 = 1; bool is_final_chunk = 2; }
```

Java sends `StartSessionRequest` (tenant, resolved provider bindings, language) and a stream of
`AudioFrame`s in; it receives a stream of `MediaEvent`s out — transcripts and turn boundaries to feed
into the existing `IntentClassifier`/`IntentInferenceGateway`/`WorkflowExecutor` chain, and synthesized
audio to play back once Java has decided what to say. `TurnCoordinator` keeps its existing job — it
just now consumes turn-boundary events sourced from the Python runtime's semantic endpointing instead
of the current heuristic.

---

## 8. Agent-as-data schema

The load-bearing schema for Stage 2. Everything from the builder UI to A/B testing reads and writes
this.

```sql
-- Postgres, jsonb for the graph itself: it is authored and versioned as one unit,
-- not queried node-by-node, so normalizing FlowNode/FlowEdge into tables buys nothing.

CREATE TABLE agent_definition (
    id            uuid PRIMARY KEY,
    tenant_id     text NOT NULL,
    name          text NOT NULL,
    industry      text NOT NULL,
    created_at    timestamptz NOT NULL DEFAULT now()
);

CREATE TABLE agent_version (
    id                  uuid PRIMARY KEY,
    agent_definition_id uuid NOT NULL REFERENCES agent_definition(id),
    version_number      int NOT NULL,
    status              text NOT NULL,   -- DRAFT | STAGING | PRODUCTION | ARCHIVED
    agent_type          text NOT NULL,   -- SINGLE_PROMPT | CONVERSATION_FLOW
    prompt_text         text,            -- SINGLE_PROMPT only
    graph               jsonb,           -- CONVERSATION_FLOW only: {nodes: [...], edges: [...]}
    tool_bindings       jsonb NOT NULL DEFAULT '[]',
    knowledge_base_refs jsonb NOT NULL DEFAULT '[]',
    created_at          timestamptz NOT NULL DEFAULT now(),
    promoted_at         timestamptz,
    promoted_by         text,
    UNIQUE (agent_definition_id, version_number)
);

CREATE TABLE knowledge_base (
    id             uuid PRIMARY KEY,
    tenant_id      text NOT NULL,
    name           text NOT NULL,
    source_type    text NOT NULL,   -- URL | SITE_CRAWL | PDF | DOCX | TEXT
    sync_schedule  text,            -- cron, nullable for one-shot sources
    last_synced_at timestamptz
);

CREATE TABLE knowledge_base_chunk (
    id                uuid PRIMARY KEY,
    knowledge_base_id uuid NOT NULL REFERENCES knowledge_base(id),
    content           text NOT NULL,
    embedding         vector(1024),   -- pgvector, BGE-M3 dimension
    source_ref        text
);
```

**The invariant that must survive the interpreter rewrite:** `WorkflowExecutor` today enforces phase
ordering (intake → identity/consent → validation → lookup → confirmation → action → audit →
follow-up/handoff) because the *author* of a `LifecycleWorkflow` cannot express an out-of-order
transition — the executor's method signatures make it structurally impossible, not merely checked.

A data-defined graph loses that for free, so it has to be re-earned deliberately: every `FlowNode` in
`graph.nodes` is tagged with one of the fixed phases above, and **graph validation at load time
rejects any edge that transitions phases out of order** — the same "deterministic gate, not a
convention" philosophy as `ToolAuthorizationService`, applied to graph loading instead of tool calls.
A malformed graph fails to save, not fails at call time.

Existing `LifecycleWorkflow` implementations (`MeterReadingSubmissionWorkflow`, `BillEnquiryWorkflow`,
etc.) become the **built-in node types** a tenant's graph can reference — they do not get rewritten,
they get registered as options in the node palette.

---

## 9. Public API — surface sketch

REST, OpenAPI-first so the Node/Python SDKs (Stage 8) generate rather than get hand-written.

```
POST   /v1/agents
GET    /v1/agents/{id}
POST   /v1/agents/{id}/versions
POST   /v1/agents/{id}/versions/{versionId}/promote     {toEnvironment: STAGING|PRODUCTION}
GET    /v1/agents/{id}/versions/{versionId}

POST   /v1/knowledge-bases
POST   /v1/knowledge-bases/{id}/sync

POST   /v1/calls                       (outbound)
GET    /v1/calls/{id}
GET    /v1/calls/{id}/transcript
GET    /v1/calls/{id}/analysis         (post-call extraction results, Stage 4)

POST   /v1/campaigns                   (batch calling, Stage 6)
GET    /v1/campaigns/{id}/status

POST   /v1/webhooks                    (tenant-registered event subscriptions)
```

Every route inherits the existing `TenantAccessResolver` — no new authorization model, the same
entitlement resolution that already gates every read and write.

---

## 10. Build order

Sequenced so the riskiest architectural change happens earliest while the surface area is smallest,
and so nothing later depends on something not yet built. Each stage lists why it is sequenced where
it is, then the concrete task checklist.

### Stage 0 — Foundations (4–5 wk) — done
Nothing user-facing yet; this is what every later stage bills and observes through. See
production-readiness-delta.md, Slice 19, for the full account.

- [x] `com.bankvoiceagent` → `com.holos` package rename — scoped to Java source, `pom.xml`, the
      Dockerfile jar name, and the two `application.yml` keys that are genuinely code-level.
      Deliberately not touched: `infra/k8s/**`, `infra/docker-compose.yml`, CI deploy config, and the
      `application.yml` defaults naming deployed resources (Kafka consumer group, OAuth2 audience,
      outbox topic, Redis key prefix) — that rename is a separate decision, not a code cleanup
- [x] `UsageEvent` domain: tenant, call, component enum (`VOICE_INFRA`, `TELEPHONY`, `STT`, `TTS`,
      `LLM`, `KNOWLEDGE_BASE`, `ADDON`), quantity, unit, timestamp — append-only `usage_ledger` table
- [x] `MeteringPort` interface + `OpenMeterClient` adapter + mock, wired through `UsageRecorder` at
      `BankingVoiceAgentService.endSession` — publishes via the *existing* `EventPublisher` outbox,
      not a new mechanism
- [x] ClickHouse — docker-compose service and `call_events`/`call_summary_mv` schema exist
      (`infra/analytics/clickhouse-init/`); the sink from the Postgres outbox into it is now wired
      (`ClickHouseOutboxRelay`, Stage 5). See the Stage 5 section for the full account, including two
      real, named gaps: only `CallCompleted` is synced (`aggregateId` only means "call id" for
      call-lifecycle event types), and `call_summary_mv`'s `min`/`max` currently coincide since no
      `CallStarted` event exists yet to give it a real span to aggregate
- [x] `TenantMarketProfile` domain (§5) — `INDIA`/`GLOBAL`, defaults to `INDIA` unconfigured, same
      rule as `TenantPolicyProvider`
- [x] Provider port interfaces, each with a safe default: `SttProviderPort`/`TtsProviderPort` as
      binding *resolvers* (speech itself runs in the Stage 1 media runtime, not here),
      `SmsProviderPort`/`WhatsAppProviderPort`/`PaymentPort` as genuine action ports.
      `MockPaymentPort` fails closed rather than degrading — a payment cannot silently "succeed"
- [x] `TenantPolicyValidator`-style startup validation for the new ports — closed now that the
      condition this item's own deferral named ("whichever stage first registers a second real
      adapter per port") is true for two of them. `ProviderCredentialsValidator`
      (`com.holos.provider`) fails the boot with an `IllegalStateException` naming every blank
      credential, exactly `TenantPolicyValidator`'s own "fail the deployment, don't discover it from
      call volume" shape, when `MarketRoutedSmsProviderPort`/`MarketRoutedWhatsAppProviderPort` are
      active (`agent.provider.sms`/`whatsapp=market-routed`) but the real Exotel/Twilio/Gupshup
      credentials they'll dispatch to are blank — none of which Spring's own config binding catches,
      since they're plain strings defaulting to `""`, not required fields. Detects "is the real mode
      active" by whether Spring actually constructed the conditional bean
      (`Optional<MarketRoutedSmsProviderPort>`), not by re-reading the same property string the
      bean's own `@ConditionalOnProperty` already gates on, so the two conditions can never drift
      apart. `PaymentPort`/`SttProviderPort`/`TtsProviderPort` are still correctly out of scope —
      each still has only the mock adapter, the exact condition the original deferral was waiting on;
      extending this validator is the right next step the day one of them gains a real second
      adapter, not building a separate one. Verified live against the real running app, not just
      tests: `SMS_PROVIDER=market-routed` with no credentials refused to boot with the real message
      naming all seven missing properties; the identical flag with real-shaped credentials started
      cleanly. Suite: 771 tests, 9 new (`ProviderCredentialsValidatorTest`,
      `ProviderCredentialsValidatorBootTest` — the latter a new pattern for this codebase, building a
      genuinely separate `SpringApplicationBuilder` context per test to prove a `@PostConstruct`
      validator really blocks a real boot, not just a direct method call).

### Stage 1 — Media runtime split (8–10 wk) — in progress
The highest-risk stage — the one place the plan asks you to replace a working system rather than
extend one, so it is sequenced first while the surface area is smallest. See
production-readiness-delta.md, Slice 20, for the full account of what has landed.

- [x] `proto/media.proto` finalised and codegen wired into both builds — protobuf-maven-plugin on
      the Java side, `grpcio-tools` on the Python side, both compiling from the same file at the
      repo root. Two real gaps in the original sketch were caught and fixed while wiring this up:
      `AudioFrame` had no `session_id` (nothing correlated a `StreamAudio` call back to a prior
      `StartSession`), and there was no message type for Java to tell the runtime what text to
      synthesize. Both would have been discovered the hard way once real wiring began; better here
- [x] `media-runtime/` Python service — but mock providers only. LiveKit Agents session lifecycle,
      Sarvam STT/TTS adapters, and Silero VAD + semantic turn detection are not built yet. What
      exists (`session.py`, the three mock providers, `server.py`) is verified: 6 Python tests
      against a real in-process server, a manual smoke test against a real running process, and —
      the one that actually matters for this stage — a Java test that starts the real Python server
      as a subprocess and drives it with the real Java-generated stub, proving the two independently
      generated codegen outputs agree on the wire format rather than assuming it
- [x] Java-side gRPC client — `MediaRuntimeRealtimeSessionClient`, a real `RealtimeSessionClient`
      implementation, disabled by default (`agent.realtime.provider=media-runtime`; `mock`/`openai`
      unaffected). `BargeIn` is translated directly into a `TurnCoordinator.onProviderDetectedSpeechStart`
      call — the one thing that fits this client's own responsibility, the same way
      `OpenAiRealtimeSessionClient` already does for the same reason. `FinalTranscript` is
      surfaced as an `"input_transcript"` output event rather than calling `handleCustomerUtterance`
      directly, because deciding when a transcript should become a call to orchestration is made
      where the existing telephony/browser handlers already make it — see the class javadoc for why
      that boundary is deliberate. Per-tenant selection is still a single global property, not yet
      per-tenant; that is explicitly part of the shadow-run/migration work below, not this client
- [x] `TurnCoordinator` consumes `BargeIn` (above), and `BankMediaStreamHandler` — the single
      handler already shared by the browser demo, Twilio, and Exotel — now acts on
      `"input_transcript"` by running it through `handleCustomerUtterance`, the same call a typed
      browser-demo utterance already triggers. `"turn_boundary"` is surfaced but deliberately left
      unacted on, matching the client's own documented boundary. **Worth being explicit about what
      this actually changes:** for a real Twilio/Exotel call today, selecting `openai` never reaches
      this platform's own `WorkflowExecutor` at all — OpenAI Realtime decides the response
      server-side and our orchestration never sees the turn. `media-runtime` is the first provider
      where a real phone call runs through the platform's own deterministic pipeline
- [x] Shadow-run mechanism — `ShadowRoutingRealtimeSessionClient`
      (`agent.realtime.provider=shadow`), routing each session to `candidate-provider` or
      `fallback-provider` by a tenant allowlist rather than random sampling, since this platform's
      tenants are named companies, not anonymous traffic, and "why did this call take the new path"
      needs a config-diff answer, not a coin flip. An empty allowlist (the default) opts nobody in,
      so selecting `shadow` with nothing else configured is identical to the fallback provider alone.
      **Deliberately does not auto-swap to the fallback mid-session on a candidate failure** — see
      the class javadoc: a shadow-run's job is to surface problems, not mask them, so a candidate
      failure is left visible as the same `"error"` event it would already produce, and counted
      separately (`recordShadowRunCandidateError`) so it is measurable rather than hidden.
      **Found and fixed while building this, not after:** the candidate-error visibility this whole
      mechanism depends on had a real race in `MediaRuntimeRealtimeSessionClient` — a synchronous
      gRPC connection failure during `startSession` could emit its error before `bindOutput` had run
      (the real call order is `startSession` then `bindOutput`), silently dropping it. Fixed at the
      root: `startSession` now uses the async stub so it returns immediately regardless of outcome,
      and events with no sink bound yet are buffered and flushed once one binds, so neither call
      order can lose an event. **Also found:** the gRPC channel was never closed on shutdown — a real
      leak, not just a test artifact — fixed with a `close()` default on `RealtimeSessionClient`,
      wired to `@PreDestroy`
- [ ] Route a subset of *real* Exotel calls through it and compare latency/transcript quality —
      i.e., actually exercising this mechanism against live traffic, which needs a deployed
      media-runtime instance and a real tenant's consent to be in the allowlist, not more code
- [ ] Per-tenant migration, one at a time, old path stays live as rollback until proven

### Stage 2 — Agent-as-data + versioning (8–10 wk) — in progress
The load-bearing stage for everything downstream — the builder UI, A/B testing, and even Single
Prompt Agent all sit on top of this data model. See production-readiness-delta.md, Slice 24, for the
full account of what has landed.

- [x] Schema from §8 migrated in (Flyway, `V11__agent_versioning.sql`) — with two deliberate,
      documented deviations from the planning sketch, both toward patterns this codebase already
      uses rather than the sketch's literal SQL: `BIGINT IDENTITY` primary keys with a separate
      opaque string id (matching `outbox_events.event_id`), and JSON stored as plain text rather
      than native `jsonb` (matching `outbox_events.payload_json`) — no new JSON-mapping dependency,
      identical behaviour under H2 and Postgres. `knowledge_base`/`knowledge_base_chunk` deliberately
      not created yet; those are Stage 3's, and adding them now would be schema ahead of the code
      that uses it
- [x] Graph load-time validator — `FlowGraphValidator`, reusing `WorkflowPhase` directly rather than
      inventing a parallel phase vocabulary that could drift from the one `WorkflowExecutor` already
      enforces. Rejects: an edge that moves to an earlier phase, an unknown workflow key (with the
      real registered keys named in the message, the same discipline as `TenantPolicyValidator`), a
      duplicate node id, an edge to a node that doesn't exist, and an empty graph. **Found while
      writing the test for it, not left implicit:** phase-ordering alone does not forbid every
      cycle — two same-phase nodes pointing at each other never crosses a phase boundary, so it
      never trips the backward-edge check. Fixed with an explicit DFS cycle check rather than
      quietly narrowing the javadoc's claim to match the gap
- [x] `AgentVersionService` — the actual save-time gate: a `CONVERSATION_FLOW` graph is validated
      before a row is ever written, matching "fails to save, not fails at call time" precisely.
      Promotion (`DRAFT → STAGING → PRODUCTION`, plus `ARCHIVED`) only moves forward — enforced on
      the entity itself, not just at the service layer — and the fields that matter (type, prompt,
      graph, tool bindings) are immutable from construction, not merely "immutable once promoted"
- [x] Interpreter — `FlowGraphInterpreter`, built by *composing* `WorkflowExecutor` rather than
      modifying it: the phase-ordering guarantee for whichever node actually runs comes entirely
      from that unchanged class. One node runs per call, never a silent chain of several — a
      `COMPLETED` node with a successor advances the interpreter's notion of the current node for
      the *next* call, but this call still returns the node that actually ran's own result, exactly
      as a caller already knows how to speak and log it for a single hand-coded workflow.
      `NEEDS_INPUT`/`NEEDS_VERIFICATION`/`NEEDS_CONFIRMATION`/`REJECTED` park the conversation on the
      same node — the same multi-turn-within-one-workflow pattern already used for a single run, just
      tracked one level up; `HANDED_OFF` ends the flow outright, successor or not. Two more save-time
      checks landed alongside it, both because the validator and interpreter must never disagree
      about what a graph is allowed to look like: exactly one root node (the interpreter needs one
      unambiguous place to start), and at most one outgoing edge per node (branching on a
      `WorkflowResult` is real, unbuilt complexity — accepting a graph shape the interpreter cannot
      correctly run would be worse than rejecting it early)
- [x] Existing `LifecycleWorkflow` implementations reachable as built-in node types — not a separate
      registration step, as it turns out: `FlowGraphInterpreter` resolves a node's `workflowKey`
      through the same `LifecycleWorkflowRegistry` every hand-coded workflow already registers
      itself into via `@Component` scanning, so anything `FlowGraphValidator` already accepts as a
      known key, the interpreter can already run
- [x] Wired into a live handler — `ConversationFlowRunner` (translates between real
      `CallSession` state and the interpreter's stateless contract, the same relationship
      `LifecycleConversationRouter` already has to `WorkflowExecutor`) and a new
      `"flow.utterance"` event on `BankMediaStreamHandler`, additive and parallel to the existing
      intent-classification path rather than merged into it. `CallSession` gained two small,
      in-memory-only fields — `pendingFlowNodeId` and `awaitingFlowConfirmation` — matching the
      existing `pendingWorkflowKey` precedent exactly: a session reload during a graph-driven call
      loses this state, the same accepted tradeoff already made for the hand-coded path. Verified
      with a real, three-turn conversation through the genuine `meter_reading_submission` workflow —
      intake, confirmation, and completion — not just interpreter transitions in isolation.
      `agentVersionId` is supplied on every message, not remembered on the session, since there is
      still no tenant-level "active production agent" concept for a session to resolve on its own
- [x] Draft → Staging → Production promotion **endpoint** — stale line, fixed: this shipped as
      `POST /api/v1/tenants/{tenantId}/agents/{agentId}/versions/{versionId}/promote` on
      `AgentController` during the Stage 5 frontend-wiring slice (§12 below), earlier than this line
      anticipated ("belongs with Stage 8's public API") since the graph editor needed it to close its
      own checklist item first. `AgentVersionPromotionException` maps to a 409 with the real
      "promotion only moves forward" message; verified live end to end (DRAFT → STAGING →
      PRODUCTION succeeded, PRODUCTION → STAGING correctly rejected). Later gained a real RBAC gate
      in Stage 9's RBAC-enforcement slice: `AGENT_DESIGNER` may promote up to `STAGING`, only
      `TENANT_ADMIN`-or-higher may promote to `PRODUCTION` — the one place in `AgentController` the
      line between "authoring an agent" and "administering the tenant" actually falls.
- [ ] A/B: route a configurable percentage of a tenant's calls to a second `PRODUCTION`-tagged
      version, outcomes tagged for comparison in the Stage 4 analysis pipeline
- [ ] Full evaluation-harness scenario suite re-run against the interpreter path — must pass
      unchanged before Stage 1's old path is retired for any tenant. Unblocked now that the
      interpreter exists, but not attempted yet: it needs a graph-based agent actually wired into
      `ScenarioRunner`, which is separate integration work, not a property of the interpreter class
      existing in isolation

### Stage 3 — Knowledge base + tools (6–8 wk) — every originally-scoped item done, including the REST surface gap found along the way
Ingest pipeline, retrieval, and the remaining tool types. See production-readiness-delta.md,
Slice 27, for the full account of what has landed.

**Gap found while closing this stage, closed 2026-08-20: `KnowledgeBaseController`.** Every
capability below (create a knowledge base, ingest text/URL, search, enable scheduled re-sync) had
only ever been exercised through direct service calls in tests — there was no REST API surface for a
tenant to actually use any of this. `KnowledgeBaseController` (`/api/v1/tenants/{tenantId}/
knowledge-bases`) now exposes all of it, following `AgentController`'s exact conventions: tenant
entitlement enforced centrally by `TenantContextInterceptor`, `@Valid @RequestBody` records, `201`
on genuine creation. Ingest (`POST .../ingest/text`, `POST .../ingest/url`) deliberately returns
`200`, not `201` — `syncChunks` (what both funnel through) diffs against what's already stored, so
calling it again is a re-sync, not a second creation of the same resource. Closing this surfaced two
real, adjacent bugs in the service layer it wraps, both fixed rather than worked around in the
controller: `KnowledgeBaseService.requireOwnedByTenant`'s "unknown or not yours" lookup threw
`IllegalArgumentException` (→ 400) instead of the `EntityNotFoundException` (→ 404)
`AgentVersionService.requireAgent` already established for the identical shape of lookup — now
consistent; and `enableScheduledSync`'s "ingest at least once first" precondition threw a bare
`IllegalStateException`, which `ApiExceptionHandler` deliberately reserves for genuine internal
failures and would have surfaced to a caller as an opaque 500 for a client-fixable problem — now
`IllegalArgumentException` (→ 400), consistent with the sibling precondition check one line above
it. Added to `OpenApiConfig.publicApi()`'s SDK-generating group; the checked-in `sdks/openapi.json`
and generated `node`/`python` clients are not yet regenerated for it (see `sdks/README.md`).
Full HTTP-level coverage in `KnowledgeBaseApiTest`, mirroring `AgentApiTest`'s shape.

- [x] `knowledge_base` / `knowledge_base_chunk` tables (`V12__knowledge_base.sql`) — with the same
      deliberate deviation as `V11`'s `agent_version`, and for the identical reason: no native
      `pgvector` column, since H2 (every test in this suite) has no vector type at all and a native
      column would work in production while being silently unexercised everywhere else.
      `embedding_json` is a plain serialized array; similarity is computed in application code. A
      real pgvector + HNSW adapter is later, separate work behind the same seam, not a redesign
- [x] `EmbeddingPort` + `MockEmbeddingProvider` — the disabled-by-default-with-a-real-mock pattern
      every other external integration in this codebase already follows. The mock is a deterministic
      hashed bag-of-words vector, not a no-op: it captures shared vocabulary, not meaning, which is
      a genuine and stated limitation, but enough to prove retrieval ranking is actually correct
      rather than merely present
- [x] `KnowledgeBaseService` — create, embed-and-store a chunk, and tenant-scoped similarity search.
      **The tenant-isolation check reuses the exact "403 that confirms nothing" discipline
      `TenantAccessResolver` already established**: a knowledge base owned by another tenant and one
      that plain does not exist produce the identical error template, `"Unknown knowledge base: "` +
      the id that was asked for — filtering by tenant before the lookup fails, not checking
      ownership afterward and choosing a different message, is what makes that true rather than
      merely intended. **Caught a flawed test, not a flawed implementation, while writing this
      check's test:** comparing error text across two *different* ids will always differ, since the
      id itself is embedded in the message — the property worth proving is that the message
      *template* is identical for both causes of failure, not that two different inputs produce
      identical text
- [x] Chunker + text/URL ingest — `TextChunker` (sentence-aware, configurable size and overlap,
      packs whole sentences rather than cutting mid-thought) and `KnowledgeBaseIngestService`
      (`ingestText`, `ingestUrl`), both calling `KnowledgeBaseService.addChunk` per chunk exactly as
      that class's own javadoc already named as the seam. **`SafeUrlFetcher` closes an SSRF hole
      before URL ingestion has any caller at all**, not after: a "fetch this URL" feature is a
      classic surface for reaching a private network on the caller's behalf (a cloud metadata
      endpoint, an internal admin panel), so every fetch resolves the hostname and refuses loopback,
      private, link-local, and multicast addresses, and refuses to follow a redirect rather than
      re-validating a redirect chain. Real, stated gaps, not full production-grade hardening:
      DNS-rebinding is not defended against, and a redirect is refused outright rather than followed.
      **`SITE_CRAWL`, `PDF`, and `DOCX` are deliberately still not handled** — a crawler is
      meaningfully more than a single fetch (link discovery, bounded depth/page count,
      `robots.txt`), and PDF/DOCX each need their own parsing dependency (Apache PDFBox, Apache POI)
      not yet added
- [x] Real embedding provider behind `EmbeddingPort` (2026-08-20) — `OpenAiEmbeddingProvider`
      (`POST /v1/embeddings`, confirmed against OpenAI's own API reference: `Authorization: Bearer`,
      `{model, input, dimensions}` → `{data: [{embedding: [...]}]}`). Neither option this bullet
      originally named panned out: Sarvam has no embeddings API at all (confirmed absent from its
      own published endpoint list — Chat Completion, Translation, STT, STT-Translate, TTS,
      Transliteration, Language Identification, no embeddings among them), and self-hosting BGE-M3
      is a genuinely separate model-serving infrastructure project, the same class of new component
      `media-runtime` itself is, not a small provider swap. OpenAI is already a real, wired-in vendor
      in this codebase (`OpenAiPostCallExtractionPort`), so this reuses that account rather than
      adding a fourth vendor relationship just for embeddings. Unlike the other model-backed ports
      in this codebase, `embed()` throws rather than degrading to a fallback value on failure — a
      silently-returned zero vector would corrupt every future similarity score against it far more
      quietly than an immediate, visible failure, and ingest/search are synchronous, user-facing
      calls with nothing sensible to degrade to.
- [x] Scheduled re-sync with diffing (2026-08-20) — both halves. **Diffing**:
      `KnowledgeBaseService.syncChunks` (now the single path both first-time ingest and every later
      re-sync go through) diffs freshly chunked content against what's already stored: an unchanged
      chunk keeps its existing row untouched (no embedding-provider call spent on it), content the
      source dropped since the last ingest is deleted rather than lingering forever, and only
      genuinely new content is embedded. **Scheduled**: `KnowledgeBaseResyncScheduler`, disabled by
      default (same reasoning as `CampaignDispatcher` — this re-fetches a real URL and calls a real
      embedding-provider API, a cost- and traffic-incurring action, not something that should run
      unattended). One process-wide sweep (default 15 min, not a per-knowledge-base scheduled task)
      checks each opted-in `URL` knowledge base's own cron (`KnowledgeBase.sync_schedule`, an inert
      column since `V12` until now) against its last sync time using Spring's own `CronExpression` —
      the same class `@Scheduled(cron=...)` itself parses with. `V34` adds `knowledge_base.source_ref`
      (mirroring `knowledge_base_chunk`'s own per-chunk column, this one per-knowledge-base): the
      URL a re-sync re-fetches from, since nothing previously recorded where a knowledge base's
      content had come from. `KnowledgeBaseService.enableScheduledSync` validates the cron
      expression eagerly (a typo fails the call immediately, not silently never-firing later) and
      refuses a `TEXT`-sourced knowledge base outright — text was supplied directly, not fetched
      from anywhere, so there is nothing to periodically re-fetch it from. Now reachable via
      `POST .../knowledge-bases/{knowledgeBaseId}/sync-schedule` (2026-08-20; see the
      `KnowledgeBaseController` entry above) — no longer a service method with no caller.
- [x] Retrieval wired into the LLM-fallback path (2026-08-20) — the "LLM-fallback path" turned out
      not to exist yet at all: tracing `OrchestrationPipeline`/`BankingVoiceAgentService` found no
      free-text LLM generation port anywhere in this codebase before this slice — `IntentInferenceGateway`
      is closed-vocabulary intent *classification*, not generation, and every conversational
      response (including `CallIntent.GENERAL_SUPPORT`'s own fallback) was a hardcoded string. Built
      the missing piece: `KnowledgeBaseAnswerPort` (+ `DisabledKnowledgeBaseAnswerPort` /
      `OpenAiKnowledgeBaseAnswerPort`, the same narrow disabled-by-default-with-a-real-adapter shape
      `IntentInferencePort`/`PostCallExtractionPort` already established) generates a free-text
      answer grounded in retrieved chunks, with a system prompt that instructs the model to say
      plainly when the context doesn't contain an answer rather than inventing one.
      `KnowledgeBaseFallbackGateway` is the "only path" wrapper (the same role
      `IntentInferenceGateway`/`PostCallExtractionGateway` play for their own model calls): retrieves
      across every knowledge base the tenant has (`KnowledgeBaseRepository.findByTenantId`, already
      existed, never had a caller outside tests before this), filters to chunks clearing a real
      similarity threshold, and never calls the LLM port at all if nothing relevant was found — an
      LLM call with no grounding context is worse than the existing canned text, not just
      unnecessary spend. `BankingVoiceAgentService` tries this gateway only for
      `GENERAL_SUPPORT` — deliberately scoped to the one intent `IntentInferenceGateway`'s own
      model-ineligible-intents list would also allow a model to touch, never `CARD_BLOCK`/
      `BILL_PAYMENT`/`FRAUD_REPORT` or a workflow-pending fallthrough — and falls back to the
      existing canned string on any empty result, exactly as before this slice for every tenant that
      hasn't configured a knowledge base or the answer provider. 24 new tests across both new ports,
      the gateway's retrieval/threshold/tenant-isolation/fail-safe behavior, and the
      `BankingVoiceAgentService` wiring itself (including a test proving a balance inquiry never
      touches the gateway at all). Not live-verified against a real OpenAI account in this slice —
      proven against a mocked HTTP transport instead, the same limit already named for the STT/TTS
      provider work.
- [x] Custom webhook tool type: tenant declares a JSON schema + endpoint, calls flow through the
      existing `ToolAuthorizationService` gate unchanged — literally unchanged: the gate's
      allow/deny/confirm rules are the same code path for a built-in tool and a tenant's custom one,
      only what counts as a "registered tool" to look up got broader. `CustomToolDefinition` builds a
      real `RegisteredTool` view (`toRegisteredTool()`), so it is checked by that record's own
      construction-time invariant, not a second copy of it. A shared `PrivateAddressGuard` (extracted
      from `SafeUrlFetcher`) backs both a light, tolerant registration-time check and the real,
      always-current enforcement point at every call in `WebhookToolInvoker`
- [x] Preset tools: DTMF injection, SMS send, warm transfer, end-call — `PresetToolExecutor`, built on
      infrastructure already in this codebase (`SmsProviderPort`, `HumanHandoffService`) plus one new
      disabled-by-default-with-mock port (`DtmfInjectionPort`, since no outbound-DTMF provider
      integration exists yet)

### Stage 4 — Post-call intelligence (6–7 wk) — done
All three items were described as read-side work over the conversation event stream that already
exists. **That premise was checked against the actual code before building on it, and it was false:**
nothing published an event when a call ended — see the first item below, added to this checklist
because closing that gap turned out to be Stage 4's real prerequisite, not pre-existing
infrastructure.

- [x] `CallCompleted` domain event, published from `BankingVoiceAgentService.endSession()` — the
      event every item below actually keys off. Bounded and transcript-free by design (duration,
      intent, escalation state, verification state only); consumers look up the full transcript from
      `call_transcript_entries` by session id rather than carrying it in the event, the same
      reasoning `HumanHandoffService.publish` already states for excluding transcript text from its
      own payload
- [x] Post-call analysis: tenant-defined extraction schema (boolean/text/number/selector fields),
      evaluated against the final transcript, delivered via webhook + stored for API/dashboard read
      — stale parent checkbox, fixed: all six sub-items below are done
    - [x] The schema half: `PostCallAnalysisSchema` (`V14__post_call_analysis_schema.sql`) — a
          tenant-owned, named, JSON-validated field list (`ExtractionSchema`/`AnalysisField`,
          validated by `ExtractionSchemaValidator` before a row is ever written, the same
          save-time-gate discipline `AgentVersionService` already applies to `FlowGraph`). The
          boolean/text/number/selector vocabulary is closed deliberately — whatever evaluates a
          schema against a transcript needs a small, fixed set of shapes to prompt for and parse a
          response into, not an open-ended type system
    - [x] The evaluation half's deterministic gate: `PostCallExtractionGateway` — the first real
          "send text, get structured JSON back" model boundary in this codebase, built by
          structurally mirroring `IntentInferenceGateway`'s discipline (opt-in, one call, hard
          timeout, bounded input, fails safe) applied to a different closed vocabulary — a schema's
          declared fields rather than a fixed `CallIntent` enum. Every proposed value is validated
          against its own field's declared type (a boolean must be `true`/`false`, a number must
          parse, a selector value must be one of the field's declared options) before it is kept; a
          value for a key the schema never declared, or one that fails its type check, is discarded —
          that single field, not the whole result. Ships with `DisabledPostCallExtractionPort`, the
          same disabled-by-default-with-a-real-mock-shape pattern every other provider boundary here
          follows (this one has no mock, since there is nothing plausible to fabricate for an
          open-ended extraction task — `Optional.empty()` is the honest default)
    - [x] The `CallCompleted` listener: `PostCallAnalysisRunner`, called directly from
          `BankingVoiceAgentService.endSession()` right where the event is published — a real
          in-process reaction, not a generic pub-sub dispatch, since there is exactly one kind of
          listener this event needs today. Loads the tenant's enabled schemas first (most tenants
          have none, and that is the cheap, common, zero-transcript-load path), builds one ordered
          transcript string from `call_transcript_entries`, evaluates each schema through
          `PostCallExtractionGateway`, and stores one `PostCallAnalysisResult`
          (`V15__post_call_analysis_result.sql`) per schema. One schema's evaluation failing is
          logged and does not prevent another schema from running — the same "a provider that throws
          must not take the call down with it" discipline `HumanHandoffService` already applies.
          **Deliberately synchronous, named as a real limitation, not fixed**: a real provider taking
          the gateway's full configured timeout still adds that long to `endSession()` before it
          returns; moving this off the call-teardown path is future work
    - [x] A real LLM provider behind `PostCallExtractionPort`: `OpenAiPostCallExtractionPort`, the
          first synchronous "send text, get structured JSON back" LLM client anywhere in this
          codebase (`OpenAiRealtimeSessionClient` is a WebSocket speech-to-speech stream, an
          unrelated shape; `IntentInferencePort` still has only a disabled stub). Selected by the
          same `agent.post-call.extraction.provider` property `DisabledPostCallExtractionPort`
          already gates on, just a different value (`openai`, no `matchIfMissing`) — Spring activates
          exactly one bean per value, the identical coexistence pattern
          `OpenAiRealtimeSessionClient`/the mock realtime client already use. Deliberately does none
          of `PostCallExtractionGateway`'s job over again — no transcript truncation, no timeout
          enforcement beyond the request-level one, no per-field type validation — since the gateway
          already does all three; this class only turns a schema into a prompt and a reply into an
          `ExtractionProposal`, one more untrusted proposal for the same gate every other provider's
          output already passes through. Every failure mode (missing API key, network failure,
          non-2xx status, non-JSON body, JSON body whose `content` isn't itself valid JSON, JSON
          content that isn't an object) degrades to `Optional.empty()` behind one outer catch, per
          the port's own contract — proved by seven of eight new tests, each asserting empty rather
          than an exception
    - [x] Delivering results via webhook: `PostCallAnalysisDeliveryRelay`, structurally
          `KafkaOutboxRelay` applied to a tenant's webhook instead of Kafka — `PENDING`/`DELIVERED`/
          `FAILED` bookkeeping mirroring `OutboxEvent`'s own status/attempts/failure-reason shape
          exactly. Reuses `WebhookToolInvoker` for the actual POST rather than a third independent
          SSRF-guarded HTTP client; adds exactly what that class deliberately doesn't do itself —
          durable retry bookkeeping on a schedule. Disabled by default
          (`agent.post-call.delivery.enabled=false`), the same opt-in discipline every scheduled
          relay in this codebase already follows; pending deliveries accumulate durably and
          harmlessly until an operator turns it on. A schema's webhook is configured separately from
          registration (`PostCallAnalysisSchemaService.configureWebhookDelivery`, its own tenant-scoped,
          address-validated step) since most schemas may exist purely for dashboard read
    - [x] An API/dashboard read path over the now-stored `post_call_analysis_result` rows:
          `PostCallAnalysisController`, entirely read-only and additive to `PostCallAnalysisRunner`
          (the sole writer). Every route carries `{tenantId}`, so entitlement is enforced centrally
          by the existing `TenantContextInterceptor` — no new authorization model, the same
          convention `DashboardController`'s own tenant-scoped route already follows. Schemas
          (`GET .../schemas`, `.../schemas/{name}`), results (`GET .../results[?sessionId=]`,
          `.../results/{resultId}`), and a result's delivery attempts
          (`GET .../results/{resultId}/deliveries`) are each tenant-scoped reads returning a 404, not
          a 403, for both an unknown id and one belonging to another tenant — the same
          "unowned and unknown are indistinguishable" natural-key discipline this codebase already
          applies everywhere else, now via `jakarta.persistence.EntityNotFoundException` (the read
          path's 404) rather than the write path's `IllegalArgumentException` (400), since the two
          failure semantics are genuinely different for a read vs. a mutation
- [x] AI QA: configurable sampling (by agent, date range, duration), weighted rubric scoring,
      evidence linked to transcript offsets — stale parent checkbox, fixed: every sub-item below is
      done except one dimension named as honestly, currently impossible rather than merely deferred
      (see the sampling sub-bullet) — not a gap in this feature, a gap in a different one
      (`CallSession` recording which `AgentVersion` ran a call) that this feature correctly declines
      to fake around
    - [x] The rubric half: `QaRubric` (`V18__qa_rubric.sql`) — a tenant-owned, named,
          structurally-validated list of weighted criteria (`ScoringRubric`/`RubricCriterion`,
          validated by `RubricValidator` before a row is ever written), following
          `PostCallAnalysisSchema`'s exact shape. Each `RubricCriterion` declares its own weight
          (relative importance, not required to sum to any total) and `maxScore` (its own scoring
          scale, e.g. 0–5); local invariants (blank key/label, non-positive weight, a sub-one max
          score) are enforced at construction on the record itself, the same "invariant a single
          class can enforce locally, enforce locally" split `AnalysisField`/`ExtractionSchemaValidator`
          already draws — `RubricValidator` checks only what needs the whole criterion list at once
          (at least one criterion, no duplicate keys)
    - [x] Configurable sampling — date range and duration, the two dimensions that were genuinely
          buildable. `QaRubric` gained four nullable columns (`V20__qa_rubric_sampling.sql`),
          configured as their own step via `QaRubricService.configureSampling`, the same
          "attached separately from registration" pattern `configureWebhookDelivery` already
          established: a rubric with no sampling policy configured keeps evaluating every call,
          unchanged from before sampling existed. `minDurationSeconds` skips calls shorter than a
          floor; `samplingEffectiveFrom`/`samplingEffectiveUntil` bound an active window. A
          `sampleRatePercent` is genuinely a percentage sample, but deterministic rather than a coin
          flip: a call is bucketed by hashing its own session id, so the same call always lands on
          the same side of the threshold — the same "a config diff, not a die roll, explains why"
          reasoning `ShadowRunProperties` already applies to choosing an allowlist over a random
          rollout percentage, now reconciled with a literal percentage-sampling ask instead of
          rejecting the ask outright. **"By agent" sampling remains genuinely impossible and stays
          named as a real, current gap**: no call today records which `AgentVersion`/`AgentDefinition`
          ran it — `CallSession` and `call_sessions` have no such column, confirmed by `CallSession`'s
          own doc comment ("there is no tenant-level 'active production agent' concept yet")
    - [x] The scoring gateway: `QaScoringGateway` — `PostCallExtractionGateway`'s discipline
          (opt-in, one call, hard timeout, bounded input, fails safe) applied to a rubric's weighted
          criteria, plus one genuinely new validation step neither existing gateway needed: an
          evidence citation. Each criterion's proposed score must both parse within that criterion's
          own `[0, maxScore]` range *and* cite a `TranscriptLine.sequenceNumber` that was actually
          sent to the provider — a valid score with an invalid or missing evidence citation is
          discarded entirely, not kept ungrounded, since "evidence linked to transcript offsets" is
          the whole point of this checklist line, not an optional decoration on the score.
          Truncation is by whole line, never mid-line, specifically so a kept line's own sequence
          number always stays a valid citation. Ships with `DisabledQaScoringPort` (the same
          "nothing honest to fabricate" default `DisabledPostCallExtractionPort` already
          established — no mock, since there's no plausible score to invent for an open-ended
          rubric)
    - [x] A real LLM provider behind `QaScoringPort`: `OpenAiQaScoringPort`, following
          `OpenAiPostCallExtractionPort`'s exact shape — same request/response mechanics, same
          single-outer-catch fail-safe contract — adapted for a rubric prompt (criterion key, label,
          and its own max score) and a numbered transcript instead of a plain one, so the model has
          real line numbers to cite as evidence. The response shape is genuinely different: each
          criterion's reply is itself a nested JSON object (`{"score":...,"evidence":...,"rationale":...}`),
          not a flat string like an extracted field's value, so a criterion whose reply isn't shaped
          as an object is skipped individually — the rest of the response still parses, the same
          "one bad entry costs that entry, not the whole call" handling the gateway's own per-field
          validation already applies one layer up
    - [x] Wiring into a completed call and storing results: `QaRunner`, the exact
          `PostCallAnalysisRunner` shape — called directly from
          `BankingVoiceAgentService.endSession()` right alongside it, loads the tenant's enabled
          rubrics first (most tenants have none, the cheap common path), scores each independently
          through `QaScoringGateway`, and stores one `QaResult` (`V19__qa_result.sql`) per rubric.
          Also computes and stores one derived number per result: `overallScore`, a weighted
          average across whichever criteria actually survived validation, each first normalized to
          a 0–1 fraction of its own `maxScore` so criteria on different scales combine fairly rather
          than a larger scale silently dominating — `null` when nothing survived, since there is
          nothing honest to average
    - [x] A read path: `QaController`, `/api/v1/tenants/{tenantId}/qa/...` — the identical shape
          `PostCallAnalysisController` already established, down to the exact route convention
          (`.../rubrics`, `.../rubrics/{name}`, `.../results[?sessionId=]`, `.../results/{resultId}`),
          the same centralized `TenantContextInterceptor` entitlement, and the same 404-not-400
          convention for an unknown or not-owned resource via `EntityNotFoundException`. No
          deliveries sub-resource — AI QA has no webhook delivery concept, so there was nothing to
          mirror there
- [x] Live call monitoring: streaming read model over the existing conversation event stream —
      transcript, sentiment, and a configurable auto-action trigger (e.g. flag for review)
    - [x] Transcript and sentiment, as a polling read model — checked "the existing conversation
          event stream" against the actual code first, the same discipline that already caught the
          identical false premise for `CallCompleted`: `ConversationEvent`/`ConversationEventType`/
          `ConversationEventDeduplicator` exist in `com.holos.conversation` but nothing anywhere
          constructs a `ConversationEvent` or calls the deduplicator — vocabulary with no pipe
          behind it, the Stage-4-wide pattern repeating one level down at turn granularity. Built
          the honest version instead: `SentimentSignal` (moved from `com.holos.orchestration` to
          `com.holos.domain` to avoid a package cycle, since `CallSession` needed to hold it and
          `orchestration` already depends on `domain`) is now captured onto `CallSession` every
          turn instead of being computed and discarded, and `LiveCallController`
          (`/api/v1/tenants/{tenantId}/calls/{sessionId}/live`) reads it back alongside the live
          transcript straight from the in-memory `CallSession` — the same tenant-scoped,
          `EntityNotFoundException`-on-unowned shape `QaController`/`PostCallAnalysisController`
          already established. **Polling, not push, and named as a real scope boundary**: no
          SSE/WebSocket-to-browser infrastructure exists anywhere in this codebase — the one
          WebSocket endpoint, `/media-stream`, is a caller-facing audio/text transport, the wrong
          shape to repurpose for a supervisor watching a call
    - [x] A configurable auto-action trigger (e.g. flag for review) — its own concept,
          `CallFlagReason`, distinct from `EscalationReason`: every `EscalationReason` value means
          "hand off to a human right now" and interrupts the call, while a flag is a durable
          annotation left for a supervisor to review later and never touches the call's own flow.
          `CallFlagPolicyService` (package `com.holos.flagging`, a new top-level feature package,
          not `com.holos.monitoring` — `monitoring` already depends on `service` through
          `LiveCallMonitoringService`, so putting this class there too would have opened a
          `service -> monitoring -> service` cycle, the same shape of problem `SentimentSignal`'s
          own move already avoided) lets a tenant configure the minimum sentiment severity
          (`FRUSTRATED` or `DISTRESSED`; `NEUTRAL` is rejected as a threshold since nearly every call
          would flag) that flags a call, evaluated once per turn right where sentiment is captured.
          A tenant with no policy configured never flags a call — unchanged from before this existed.
          Once flagged, a call stays flagged even if its sentiment later recovers, since the point is
          a durable record worth a supervisor's attention, not a live "currently distressed"
          indicator (`sentiment` already is that). `LiveCallView` now also carries
          `flaggedForReview`/`flagReason`, so the existing polling endpoint surfaces the flag with no
          new route needed

### Stage 5 — Builder UI + console (10–14 wk) — done
This is where the existing frontend assets get used.

- [x] React Flow graph editor reading/writing `agent_version.graph` directly (§8's schema is the
      wire format, not just storage)
    - [x] The frontend scaffold — checked both of this item's premises against the real codebase
          first: no React project existed anywhere (the root `package.json` only bundles marketing
          motion scenes with `esbuild`), and no read/write API exists yet for `agent_version.graph`
          (`com.holos.agent.AgentVersionService` has no `@RestController` in front of it). Stood up
          `console/` — Vite + React + TypeScript + `@xyflow/react` — as a genuinely separate
          toolchain from the marketing bundle rather than merged into the same `package.json`, since
          the two build completely different things. `vite.config.ts` builds a single fixed-name
          IIFE bundle (`graph-editor.js`/`.css`) straight into `static/assets/`, matching every
          other page's "one hand-authored HTML file, one `<script>` tag" convention instead of
          inventing a second one. `graph-editor.html` reuses the existing product shell chrome
          (`GraphEditorController`, `/admin/graph-editor`, gated by the same
          `ADMIN`/`OPERATOR`/`AUDITOR` roles as the dashboard). The canvas itself is real and
          working — add nodes, drag them, connect edges — but explicitly not wired to any agent's
          data, with a banner saying so directly on the page, since the backend half of this item
          does not exist yet
    - [x] The `agent_version.graph` read/write API — `AgentController`
          (`/api/v1/tenants/{tenantId}/agents/...`), the tenant-scoped create/read/promote surface
          over `AgentVersionService`. "Write" means "author a new draft version," never "edit a
          version's graph in place" — `AgentVersion`'s type/prompt/graph/tool-bindings fields have
          no setters and never did, a versioning discipline that predates this slice, not one it
          introduced; a create-and-promote API is the only shape the entity actually allows. A
          `CONVERSATION_FLOW` version's graph still runs through `FlowGraphValidator` before a row is
          ever written — the create endpoint changed nothing about that gate, it only gave HTTP
          callers a way to reach it, and a rejected graph now comes back as a 400 with
          `FlowGraphValidator`'s own message instead of only ever being enforced from Java code.
          Promotion conflicts (an archived version, or promoting backward) come back as 409, via a
          new `AgentVersionPromotionException` — deliberately narrower than a blanket
          `IllegalStateException → 409` handler, since several existing services throw plain
          `IllegalStateException` for genuine internal failures that must stay a 500.
    - [x] Wiring the scaffold to the API — the canvas now creates real `AgentDefinition`s, lists
          and loads a tenant's agents/versions, populates the canvas from a loaded
          `CONVERSATION_FLOW` version's real graph, and saves the canvas as a new draft version
          through `AgentController`, surfacing `FlowGraphValidator`'s own rejection message inline
          when a graph is invalid. Two real bugs found only by loading the page in a browser and
          exercising the full round trip, not by `npm run build` or the automated suite: (1) a
          genuine CSS bug — `.graph-editor-canvas` relied on `flex:1`/`height:100%` resolving
          against an ancestor's height, which broke once the new agent/version panels sat above the
          canvas with no fixed-height ancestor to resolve against, collapsing XyFlow's own root
          container to `height:0` and silently hiding every node and edge; fixed with an explicit
          height on the canvas wrapper instead of asking a percentage chain to resolve correctly.
          (2) A `ResizeObserver` starvation quirk specific to the headless browser pane used for
          verification — confirmed with a standalone test (`new ResizeObserver(...).observe(div)`
          never fired its callback at all, even for a static div, until a screenshot forced a real
          compositor frame) — not an application bug, since XyFlow depends on `ResizeObserver` to
          mark nodes measured before showing them, and real browsers fire it promptly; noted here
          rather than silently worked around, since a workaround for a testing-tool artifact has no
          business in application code. Node layout is not persisted server-side, so a loaded graph
          is re-laid-out left to right every time rather than remembering where an author dragged
          each node — `FlowGraph` itself carries no position data, so this is a real, named gap, not
          a UI oversight
    - [x] Promoting a version from the canvas — acts on the selected version directly, not on
          whatever happens to be on the canvas (promoting and editing are unrelated operations, the
          same "no in-place edit, only create-and-promote" shape `AgentController`'s own javadoc
          already states). `DRAFT` is excluded from the promotion-target dropdown client-side —
          it is never a valid target since a version is already created as `DRAFT`, so there is no
          reason to let an author pick it just to watch the server reject it. A disallowed
          transition (an archived version, or promoting backward) surfaces
          `AgentVersionPromotionException`'s own message directly, verified end to end in a
          browser: promoted a real seeded version DRAFT → STAGING → PRODUCTION, then attempted
          PRODUCTION → STAGING and got back exactly "Cannot promote version ... from PRODUCTION to
          STAGING — promotion only moves forward." in the panel, not just in a network tab
- [x] Call list, transcript viewer, cost-per-call breakdown (reads ClickHouse `call_summary`)
    - [x] The write side — `ClickHouseOutboxRelay` populates `call_events` (see Stage 0's own
          checklist entry and the Status narrative below for the full account)
    - [x] Call list — `CallHistoryController`
          (`/api/v1/tenants/{tenantId}/calls`/`.../calls/{sessionId}`). Deliberately reads
          `call_sessions` in Postgres, not ClickHouse, despite this line's own "reads ClickHouse
          `call_summary`" phrasing — checked against the real schema first, the same discipline
          applied throughout this rebuild: `call_summary_mv` (the materialized view actually named
          in the schema; `call_summary` doesn't exist) carries only a `min`/`max(occurred_at)` and an
          event count per call, none of the caller/intent/escalation/verification detail a call list
          needs, and that detail only ever lived in Postgres. Genuinely paginated (a first for this
          codebase's read controllers, all of which return "every result the tenant has,"
          unpaginated) — `call_sessions` has no retention/purge job and grows without bound
    - [x] Cost-per-call breakdown — built honestly as `.../calls/{sessionId}/usage`, not `.../cost`.
          Checked before building: there is no price-per-`UsageComponent` rate anywhere in this
          codebase — no pricing table, no rate config class, nothing to multiply a recorded quantity
          by. `usage_ledger`'s own javadoc calls it "the local source of truth for billing," but that
          only means quantities (STT minutes, LLM tokens) are captured durably, not that a currency
          figure exists anywhere to report. Returns real summed quantities per component instead of
          fabricating a dollar amount; pricing is real, separate, unbuilt work, named rather than
          faked
    - [x] Transcript viewer — `.../calls/{sessionId}/transcript`, reading the already-redacted
          `call_transcript_entries` via `CallTranscriptEntryRepository
          .findBySessionIdOrderBySequenceNumberAsc` (that query already existed, built for
          `QaRunner`). `call_transcript_entries` carries no `tenantId` column of its own — it's
          joined to `call_sessions` only by the shared `session_id` string, not a formal foreign
          key — so `CallHistoryService.transcriptForCall` calls `requireCall` first specifically so
          a transcript can only ever be reached through a session id this tenant is confirmed to
          own, the same discipline the usage endpoint already established for `usage_ledger`
- [x] QA drill-down from portfolio score to individual flagged calls — `QaController`'s
      `/qa/portfolio` and `/qa/portfolio/flagged`. Checked first whether "portfolio score" already
      meant something in this codebase: it didn't — zero hits anywhere beyond this checklist line
      itself, so the aggregate (an average of every `QaResult.overallScore` the tenant has, null-
      score results excluded from the average the same "null, not zero" way `QaRunner` already
      treats a single result) had to be defined from scratch, not re-derived. `threshold` (default
      `70` on the same 0–100 scale `QaRunner` already scores on) is a plain query parameter, not new
      persisted per-tenant config — the smallest thing that makes drill-down real. **A genuinely
      different "flagged" from `com.holos.flagging`'s own** — that mechanism flags a *live* call in
      real time from sentiment and never persists past the call ending (confirmed: `call_sessions`
      has no `flagged_for_review` column, and `CallSessionRecord.apply` never copies
      `session.isFlaggedForReview()`); a call-level flag from live monitoring is not durably
      queryable at all, so drill-down here means something else entirely — a completed call whose
      stored AI QA score fell below a threshold, which the durable `qa_result` table already
      supports with no new persistence needed
- [x] Existing `web/` assets integrated as the marketing/demo shell around the console — checked
      what "integrated" actually meant against the real site first, since the marketing homepage
      (`index.html`) already linked to `/admin/dashboard` in three places before this slice; the real
      gaps were narrower than "wire up the console," specifically: no link anywhere on the homepage
      to the graph editor, none of the three console pages (`dashboard.html`, `graph-editor.html`,
      `voice-demo.html`) had a footer at all (only the marketing homepage did), no link from any
      console page back into an industry page, and `console/`'s Vite build was a manual, undocumented
      step outside the root `npm run build:web` pipeline. Addressed each narrowly rather than
      reworking the homepage's information architecture:
      - Added a second CTA (`Open the graph editor`, `.btn-outline`) beside the existing "Open the
        dashboard" button at the close of the operations-band section — deliberately not a new tab or
        new marketing copy block, since the existing three-tab structure (Voice/Reasoning/Operations)
        has no natural home for a fourth "Build" concept without inventing content nothing asked for.
      - Added one shared `.product-footer` (brand mark, Industries/Trust/API-docs/Start-a-pilot links
        back into the marketing homepage's own anchors, copyright) to all three console pages, styled
        minimally in `product-shell.css` — deliberately not the marketing homepage's full multi-column
        footer grid, since these are app-like console surfaces, not landing pages, and a heavy
        marketing footer would misrepresent what they are.
      - Wired `console/`'s Vite build into the root pipeline via two new npm scripts —
        `build:console` (`npm --prefix console install && npm --prefix console run build`) and
        `build:site` (`build:web` then `build:console`) — so one command now builds every static asset
        the site serves; previously this was two separate, undocumented manual steps.
      - Found and fixed a real, load-bearing stale-copy bug while touching `graph-editor.html`: its
        page copy still read "Not yet wired to any agent's real data — there is no read/write API for
        it yet," directly above the React app's own banner reading "Wired to the real
        `agent_version.graph` API" — leftover from the first slice, never updated when the second
        slice actually wired the API. Fixed the copy, the stale "Scaffold only" header badge (now
        "Live API"), and the "first slice" kicker (now "second slice"); `GraphEditorApiTest` asserted
        the old stale string directly, so it needed updating too (also renamed
        `servesTheGraphEditorScaffoldPage` → `servesTheGraphEditorPage`, since "scaffold" was no longer
        accurate either). This was a pre-existing bug on `main`, not something this slice introduced —
        it surfaced only because this slice's own verification pass required loading that exact page.
      - Deliberately not attempted: an "industries" hub page (footer links point at the homepage's own
        `#solutions` anchor instead, since no such hub exists anywhere in the codebase and inventing
        one is out of scope for this slice); `web/telecom-globe-data.mjs`, a near-empty, unbuilt,
        unreferenced file noted during research — left untouched as genuinely unrelated dead code, not
        part of "integrating the web assets," flagged separately rather than folded in here.

### Stage 6 — Telephony depth (6–8 wk) — in progress (batch calling done; SIP trunking bridge live-verified, real STT/TTS and real carrier trunking remain)

- [ ] SIP trunking via LiveKit Agents (native) or Jambonz
    - [x] Provider research + connectivity scaffold — researched against the real current
          architecture first, not from general knowledge: this codebase's inbound call path today
          is Twilio/Exotel webhook → TwiML `<Connect><Stream>` → raw WebSocket →
          `BankMediaStreamHandler` → `RealtimeSessionClient`, with `media-runtime` already speaking
          gRPC to the Java side over `proto/media.proto` for STT/TTS. No `TelephonyPort` exists; the
          seam is `VoiceProvider` (signaling) + `RealtimeSessionClient` (media), not a formal
          interface. `HandoffChannel.SIP` is an unimplemented enum value — no adapter performs a
          real SIP transfer today. Confirmed the provider choice this codebase's own docs already
          pointed at still holds: `docs/technology-stack.md` §2 and `media-runtime/README.md`'s own
          "not built yet" list both independently named LiveKit Agents (not Jambonz) before this
          slice started — the research reconfirmed that recommendation against the real code rather
          than silently trusting a doc that could have gone stale. Jambonz remains the right call
          only if raw per-minute carrier cost becomes a priority at volume later, not a reason to
          reopen the decision now.

          Stood up self-hosted LiveKit (`livekit-server` + `livekit-sip` + a dedicated Redis) under
          a new `telephony` profile in `infra/docker-compose.yml`, and `holos_media/livekit_agent.py`
          — a room participant that reuses the *existing* mock STT/turn-detection/TTS providers
          `MediaRuntimeServicer` already drives, proving LiveKit's low-level `livekit.rtc` room/track
          API can carry real audio through that exact loop. Deliberately not the high-level
          `livekit-agents` AgentSession/dispatch framework, which assumes an LLM lives in the agent
          process — here every decision belongs to the Java control plane (§7), so the low-level
          room/track API is the right altitude for a component whose only job is audio in, audio
          out.

          Two real bugs found only by running this against a real LiveKit server, not by writing the
          code: (1) Docker Desktop's `network_mode: host` only reaches containers inside its own
          Linux VM, not the macOS host itself, so a host-networked `livekit-server` was unreachable
          from a Python process running on the Mac — fixed by giving `livekit-server` explicit port
          publishing and a narrow local RTC UDP range instead (`infra/livekit/config.yaml`), while
          leaving `livekit-sip` on host networking since its job this slice was only "starts cleanly
          and binds 5060," not "reachable from the host" — no real SIP carrier is available in this
          environment to call it anyway. (2) LiveKit rejects any API secret under 32 characters once
          you use an explicit config file instead of `--dev` mode — the obvious short dev secret
          failed startup with a real validation error; fixed with a committed 64-character dev-only
          value (safe to commit, matching every other dev-only credential already in this file).

          Verified live, twice: first the infra alone (both `livekit-server` and `livekit-sip` start
          cleanly, `livekit-sip` genuinely resolves its external IP via STUN and binds SIP signaling
          on 5060/udp+tcp), then the full loop — the agent joined a room and published its reply
          track, and a second, separate script joined the same room, published a synthetic caller
          track past the mock turn detector's 5-frame threshold, and received the agent's reply
          track back, confirming the mock loop ran against genuinely LiveKit-delivered audio, not
          synthetic test data.

          **Deliberately not attempted, named rather than silently skipped:** wiring this into the
          Java control plane (a real SIP call needs Java to learn the call exists before any
          decision can be made, and today Java only ever reaches out to `media-runtime` via gRPC —
          inverting or bridging that is a real design question, not a mechanical follow-on); real
          STT/TTS providers (still the mocks); and testing against an actual SIP carrier trunk (no
          carrier account exists in this environment — `livekit-sip` binding cleanly and resolving a
          real external IP is the honest limit of what could be verified here).
    - [x] Java learns about a LiveKit-native call — `LiveKitWebhookController`
          (`/voice/livekit/webhook`, gated by `agent.livekit.enabled`, off by default) does for
          LiveKit exactly what `VoiceCallController`'s Twilio/Exotel endpoints already do for
          theirs: one provider webhook, one `BankingVoiceAgentService.startSession` call, done.
          Uses LiveKit's own `io.livekit.server.WebhookReceiver` to verify a real signed-JWT
          webhook (HMAC256 over the exact raw body, `iss` matching the configured API key) rather
          than trusting an unauthenticated POST. Listens for `participant_joined` specifically, not
          `room_started` — a SIP dispatch rule can start a room before the caller's own participant
          (and therefore their phone number, which LiveKit puts in the SIP participant's identity)
          exists, so `room_started` alone would mean starting a session with no caller identity.
          Filters to `ParticipantInfo.Kind.SIP` so an ordinary browser participant joining the same
          room later never starts a second session for one call. This is deliberately the full
          extent of the Java-side wiring for now — it creates a `CallSession` exactly as every other
          inbound provider does, but does not yet bridge that session to
          `holos_media.livekit_agent`'s own room participant; that bridge is still the same
          unresolved design question named in the slice above, not solved by adding a webhook.

          One real, three-way dependency conflict found only by running this, not by reading
          versions off a dependency tree: `io.livekit:livekit-server`'s own generated protobuf
          classes are compiled against protobuf-java 4.x and fail to even class-load against this
          project's existing 3.25.5 (pinned for `media.proto`'s gRPC stubs) — excluding
          `livekit-server`'s protobuf-java made the class-loading crash worse, not better, since
          Maven's "nearest wins" mediation was already picking this project's older 3.25.5 over
          LiveKit's newer transitive version regardless of the exclusion. Fixed with a
          `dependencyManagement` pin forcing `protobuf-java` to LiveKit's 4.29.4 project-wide, then
          verified — not assumed — that protobuf-java 4.x reads and writes protoc-3.25-generated
          wire format correctly, by re-running the *entire* existing suite including
          `MediaRuntimeCrossLanguageTest` (the one test that actually round-trips real bytes through
          `media.proto`'s generated classes against a live Python process) clean. A second, entirely
          separate bug surfaced only against the real running app, not the test suite: an explicit
          `<scope>test</scope>` on the `com.auth0:java-jwt` dependency (added so the test could
          hand-sign a realistic webhook JWT) shadowed the `runtime`-scope transitive dependency
          `WebhookReceiver` itself needs, so the test suite passed clean while the actual running
          app crashed every real webhook with `NoClassDefFoundError`. Live verification — not the
          test suite — is what caught it: a `docker compose --profile telephony` LiveKit server
          configured with a real `webhook:` block pointing at `host.docker.internal:8080`, and a
          plain LiveKit room join from the host, produced a genuine `giving up after 5 attempt(s)`
          failure in LiveKit's own log before the fix and a genuine `"statusCode": 200` after it —
          for `room_started`, `participant_joined`, `participant_left`, and `room_finished` alike.

          Proved by 5 new tests in `LiveKitWebhookControllerTest`, each hand-signing its own request
          the exact way `WebhookReceiver` verifies one (a real HMAC256 JWT, not a mocked receiver):
          a SIP participant joining starts a real session with the right room name and caller
          identity; a non-SIP participant does not; `room_started` alone does not; a bad signature
          is rejected, not silently trusted; and a tampered body fails the checksum even carrying an
          otherwise-valid JWT — plus the full existing suite (585 total) re-run clean, plus the live
          webhook-delivery verification described above, which no unit test could perform on its
          own.
- [x] Batch calling: campaign entity, queue, concurrency management, conversion tracking. New
      `com.holos.campaign` package: `Campaign` (tenant-scoped, `DRAFT` → `RUNNING`/`PAUSED` →
      `COMPLETED`) and `CampaignTarget` (one row per phone number in the dial queue, `PENDING` →
      `CALLING` → `COMPLETED`/`FAILED`). `CampaignDispatcher` — a `@Scheduled`, disabled-by-default
      (`agent.campaign-dispatcher.enabled`) component, the same "off until an operator opts in"
      posture as `NumberProvisioningController`'s own gate, since this places real, cost-incurring
      outbound calls the moment it runs — claims `PENDING` rows via
      `CampaignTargetRepository.lockPendingBatch`, the identical pessimistic-write-locked-batch
      shape `OutboxEventRepository.lockBatchUnsyncedToClickHouse` already established, capped each
      poll at a campaign's own remaining concurrency headroom
      (`maxConcurrentCalls - currently CALLING targets`). Dials through the existing
      `TwilioOutboundCallClient.createCall`, deliberately reusing `TwilioDemoCallService`'s exact
      `inboundPath`/`statusCallbackPath` webhook URLs rather than inventing a parallel call-handling
      path — an answered campaign call flows into the real `BankingVoiceAgentService` conversation
      engine exactly like a demo call or a real inbound call does.

      Conversion tracking closes the loop the dispatcher opens: `CampaignConversionResolver`, a
      plain always-on `@Component` (not gated behind the dispatcher's own flag, since resolving a
      webhook that happens to match a campaign call should work independent of whether new calls
      are currently being dialed), is now called from the existing `/voice/twilio/status` webhook
      — the same endpoint every inbound and demo call already reports through — and looks the
      reported `CallSid` up via `CampaignTargetRepository.findByCallSid`. A `CallSid` that isn't a
      campaign target (a demo call, a direct inbound call) is a silent no-op, not an error. "Converted"
      is this codebase's own judgment call, not a field Twilio reports: a `completed` call only
      counts as `ANSWERED_CONVERTED` once its `CallDuration` clears
      `agent.campaign-dispatcher.converted-min-duration-seconds` (default 30s) — named explicitly as
      a working assumption (a call answered and hung up in a few seconds was probably not a real
      engagement), not a fact. `busy` → `BUSY`, `no-answer`/`canceled` → `NO_ANSWER`, `failed` →
      `FAILED`; non-terminal statuses (`queued`, `ringing`, `in-progress`) resolve nothing yet.

      `CampaignConversionSummary.conversionRate` is `null`, not `0`, when nothing has completed —
      the same "null, not zero" discipline `QaResultQueryService`'s portfolio average already
      established. One real gotcha caught only by a failing controller test, not by inspection:
      `conversionRate` was originally a derived method on the record rather than a stored component
      — Jackson's record serialization only emits canonical components, so the field silently
      vanished from the JSON response even though the Java-side value was correct. Fixed by making
      it a stored 4th component computed once via a `CampaignConversionSummary.of(...)` factory,
      the same "store the derived value, don't compute it on read" shape `QaPortfolioSummary`
      already uses for its own average.

      `CampaignController` (`/api/v1/tenants/{tenantId}/campaigns`) follows the exact tenant-scoped
      route shape `QaController` already established. Creating a campaign only queues targets;
      starting it is a separate call — the only thing that lets the (still disabled-by-default)
      dispatcher begin dialing.

      No real Twilio account exists in this environment, so live verification followed the same
      honest-limit pattern already established for the sibling Stage 6 slices (warm transfer,
      number provisioning): started the app with `agent.campaign-dispatcher.enabled=true`, confirmed
      clean bean wiring (no missing dependency, no ambiguous constructor — the same class of bug
      that broke `HttpTwilioOutboundCallClient` and `HttpExotelPhoneNumberClient` earlier this
      stage), created and started a real campaign through the live HTTP API, and confirmed the
      dispatcher's scheduled poll reached the real `HttpTwilioOutboundCallClient` and failed with a
      genuine Twilio `401`/connection-level rejection (no real credentials configured) rather than
      silently doing nothing — proving the dial path is real, not stubbed, exactly as already
      documented for warm transfer's Twilio calls and number provisioning's Exotel calls.
- [x] Warm transfer with live context handoff — extends `HumanHandoffService` from "speak and end"
      to "speak, then bridge audio with state attached". Built against Twilio, the only call
      transport that actually carries a live conversation today — checked this before writing any
      code, since the Stage 6 SIP-trunking slices above already established that a LiveKit-native
      call has no conversation flowing through it yet for there to be anything to bridge.
      `TwilioWarmTransferAdapter` (a new `HumanHandoffPort` implementation, selected via the
      existing `agent.handoff.provider=twilio-warm-transfer` switch, opt-in like every other new
      integration) implements Twilio's own warm-transfer shape rather than inventing one: redirect
      the customer's already-connected call into a named conference via Twilio's "Update a Call"
      API, then place a second outbound call to the human agent's number into the same conference —
      Twilio bridges every participant's audio automatically once both legs are in it, no media
      handling of our own required. The conference name is derived straight from the session id,
      which for every Twilio-originated call already *is* the Twilio `CallSid` (confirmed by
      reading `VoiceCallController`'s existing inbound webhooks, which pass the provider's own
      `CallSid` through as `startSession`'s session id) — no new correlation mechanism was needed.

      A real, named partial-failure gap, not silently ignored: if redirecting the customer into the
      conference succeeds but dialing the agent then fails, the customer is left in an empty
      conference with no automatic fallback to move them back out — they hear hold audio until an
      operator intervenes or the call times out. Fixing that (rolling the customer's leg back, or
      retrying the agent dial) is real, deferred work, named here rather than either silently
      accepted or over-engineered into this first slice.

      Also closed a real, pre-existing gap found while extending this client: `HttpTwilioOutboundCallClient.createCall`
      had no wire-level test at all before this slice — every existing test mocked
      `TwilioOutboundCallClient` away rather than exercising the real HTTP contract. Added a real
      local-`HttpServer` test for both `createCall` and the new `updateCall`, the same "test the
      wire contract, not a reimplementation" discipline every other HTTP client in this codebase
      already follows, which required adding a package-private constructor overload so the base URL
      could be pointed at a test server instead of the real Twilio API.

      Verified live (no real Twilio account exists in this environment, the same honest limit
      already named for the SIP-trunking slices' carrier testing): started the app with
      `agent.handoff.provider=twilio-warm-transfer` and confirmed `TwilioWarmTransferAdapter` wires
      up with no missing dependencies, then called the new conference TwiML endpoint directly and
      got back a correct `<Dial><Conference>conf-test123</Conference></Dial>` response.
- [x] `1600`/`140` series number provisioning support — built against Exotel, the "Primary CPaaS"
      docs/technology-stack.md's own telephony section already names for India, rather than adding
      a second provider client for something Twilio's numbering scheme doesn't distinguish the same
      way. Researched Exotel's real, published REST API before writing any code: a
      search-then-purchase pair (`GET .../AvailablePhoneNumbers/{country}/{type}`, then
      `POST .../IncomingPhoneNumbers`), Basic Auth, no explicit "series" filter anywhere in the
      contract. `1600`/`140` turn out to be distinguished purely by a number's own digit prefix, not
      a category any provider API exposes — `PhoneNumberSeries.getSearchPrefix()` maps each series
      to the substring Exotel's own `Contains` search parameter needs, the only mechanism the real
      API actually offers for this.

      `TenantPhoneNumber` (new entity, `V23__tenant_phone_numbers.sql`) is one row per number, not
      one row per tenant — unlike `CallFlagPolicy`, a tenant can reasonably hold both a
      transactional 1600 number and a promotional 140 number at once, so `tenant_id` alone isn't a
      natural key here. `NumberProvisioningController`
      (`/api/v1/tenants/{tenantId}/phone-numbers`) is gated behind
      `agent.telephony-provisioning.enabled` (off by default) for a reason none of this stage's
      other new integrations share: unlike a webhook listener or an outbound call placer, a
      successful `POST` here is a real, cost-incurring action — Exotel starts billing monthly
      rental the moment the number is purchased — so it stays behind an explicit flag rather than
      being one misconfigured environment variable away from an accidental real purchase.

      Verified live within the honest limit of what's possible here (no real Exotel account exists
      in this environment, the same limitation already named for the SIP-trunking and warm-transfer
      slices' own provider testing): started the app with the feature enabled, confirmed
      `GET .../phone-numbers` returns a real, correct empty list for an unprovisioned tenant, and
      confirmed `POST .../phone-numbers` reaches the real `HttpExotelPhoneNumberClient` and fails
      with a genuine `502 Bad Gateway` (the real client's own error mapping) rather than a
      configuration or wiring error — proving the full path from HTTP request through the real
      client class works, right up to the point where a real Exotel account would be needed to go
      further.

### Stage 7 — Channels (6–8 wk) — done

- [x] Chat: same orchestration core, text transport in place of the media-runtime audio path.
      Checked the codebase before writing anything: `AiOrchestratorController`
      (`/api/v1/ai/sessions`) already existed as a plain synchronous HTTP session/turn API —
      `handleTurn` was already text in, text out through the exact same `BankingVoiceAgentService`
      every phone call runs through, with no telephony, WebSocket, or `media-runtime` involved. It
      just wasn't the *designated* chat channel: every session it started carried the channel
      string `"BROWSER_API"`, which nothing downstream ever checked, so it silently drove the
      voice-flavored realtime/TTS provider (harmless under the default `mock` provider, genuinely
      wrong — and wasteful — under a real one like `media-runtime`) and billed every session's
      minutes as `UsageComponent.VOICE_INFRA`, exactly as if it had been a phone call.

      Closing that gap meant giving `CallSession` a real, if intentionally narrow, notion of
      channel: a `channel` field (`"VOICE"` default, set once at `startSession` from the
      caller-supplied string, never persisted through `restore()` — Redis session persistence is
      off by default, and this is a named, accepted gap rather than a ~30-call-site constructor
      change for a case that can't arise while it stays off) and `isChatChannel()`. Every one of
      `BankingVoiceAgentService`'s ~15 direct `realtimeSessionClient` calls now goes through three
      new `notifyRealtimeStart`/`notifyRealtimeText`/`notifyRealtimeEnd` helpers that no-op for a
      chat session instead — real logic centralized in three places rather than fifteen
      conditionals. `endSession`'s `UsageComponent.VOICE_INFRA` billing is skipped the same way: no
      `UsageComponent.CHAT`/`MESSAGING` entry exists yet, and billing a text conversation as voice
      minutes would be fabricated data, not just an omission — the honest move is recording nothing
      for now and naming the missing usage component as Stage 8 billing work, not approximating it.
      `AiOrchestratorController.startSession` now passes `"CHAT"` instead of `"BROWSER_API"` — a
      pure internal rename (the value was never echoed to any client), and `AiSessionResponse`
      gained a `channel` field so a client can see what it got.

      A real, honest limitation surfaced by live verification, not by any test: this API still
      identifies a customer purely by `callerPhoneNumber`, the same phone-number-keyed lookup every
      voice channel uses — there is no separate text-channel identity mechanism (login, customer
      ID) yet. A chat session started with a non-phone-shaped caller value (`"web-chat-user"`)
      immediately escalates (`ESCALATED`/`HUMAN` required) because the mock bank API's customer
      lookup finds nobody; a session started with a real phone-shaped value works exactly like a
      verified voice caller's would. Named here as a real, deferred gap — a text-channel identity
      story is genuinely separate future work, not something this slice's checklist item asked for
      ("same orchestration core, text transport" — which is what got built).

      Verified live: started the real app, onboarded a tenant, started a chat session with a real
      phone-shaped caller id and got back `"channel":"CHAT"`, sent a balance-inquiry turn, submitted
      the OTP, and got back a real balance figure from the mock core-banking provider — the complete
      verified-workflow path, over plain HTTP JSON, no audio anywhere. Confirmed in the server's own
      log that no `MockRealtimeSessionClient` line appeared for any of this session's turns (every
      voice session's log is full of them), the direct, observable proof the skip logic actually
      runs, not just something a mock assertion claims.
- [x] SMS via Exotel (India) and Twilio (Global) behind `SmsProviderPort`, routed by
      `TenantMarketProfile` — the first real consumer of that provider, which existed since Stage 0
      with nothing routing through it. Built Exotel, not Gupshup, for the India leg: this
      codebase's own `HttpExotelPhoneNumberClient` already established a working Exotel account
      integration (same credentials, same API family — Exotel's SMS API is part of the same
      account, not a separate product), and `docs/technology-stack.md` already names Exotel the
      "Primary CPaaS." Adding Gupshup as a second India adapter is real, deferred work, not
      something this slice's checklist item required.

      `MarketRoutedSmsProviderPort` (the real, disabled-by-default `agent.provider.sms=market-routed`
      mode; `MockSmsProviderPort` stays the default) resolves each tenant's `MarketProfile` via
      `TenantMarketProfileProvider` and routes to a plain `ExotelSmsClient` (India) or
      `TwilioSmsClient` (Global) — the same "plain `java.net.http.HttpClient` over a vendor SDK,
      package-private baseUrl-override constructor for tests" shape every other provider client in
      this codebase already follows. Researched both real, published APIs before writing any code:
      Exotel's `POST /v1/Accounts/{sid}/Sms/send.json` (Basic Auth, `From`/`To`/`Body` form fields,
      response wrapped under an `SMSMessage` key) and Twilio's `POST /2010-04-01/Accounts/{sid}/Messages.json`
      (the same Basic Auth and account credentials this codebase's outbound-call client already
      uses).

      India's DLT (Distributed Ledger Technology) requirement — every commercial SMS sender id must
      be linked to a carrier-registered template — is real and unavoidable, not something to
      default around: `ExotelSmsClient` sends `DltEntityId`/`DltTemplateId` only when both are
      configured non-blank, since a tenant without real DLT registration cannot legally send
      commercial SMS in India regardless of what this codebase does.

      A pre-existing gap, found while tracing where `send_sms` would actually be invoked from, not
      introduced by this slice: nothing in the live orchestration path (`WorkflowToolRouter`,
      `BankingVoiceAgentService`) actually calls `PresetToolExecutor` yet — it exists, is registered
      in `ToolRegistry`, and is fully unit-tested, but no customer utterance today reaches it. That
      gap predates this slice (the Stage 3 checklist item marking `PresetToolExecutor` "done" was
      about the executor and its ports existing, not about live dispatch), and closing it is
      genuinely separate work from "which real provider sends the SMS once something decides to" —
      named here rather than silently assumed fixed or expanded into this slice's scope.

      Verified live: started the real app with `agent.provider.sms=market-routed` and real Exotel
      and Twilio credentials configured, confirmed clean Spring context startup with no missing
      dependency or ambiguous-constructor bug — the exact class of failure that broke
      `HttpTwilioOutboundCallClient` and `HttpExotelPhoneNumberClient` earlier this stage, caught
      here before it could recur a third time.
- [x] **WhatsApp** via Gupshup official BSP (India) and Twilio WhatsApp Business API (Global) behind
      `WhatsAppProviderPort` — no Retell equivalent; added because it outranks SMS in India. The
      exact same `MarketRoutedSmsProviderPort` shape this rebuild already established for SMS,
      applied to a second port: `MarketRoutedWhatsAppProviderPort` resolves each tenant's
      `MarketProfile` via the same `TenantMarketProfileProvider` and dispatches to
      `GupshupWhatsAppClient` (India) or `TwilioWhatsAppClient` (Global).

      Researched both real APIs before writing code, and found a genuinely different shape than
      SMS: Gupshup's `POST /wa/api/v1/msg` authenticates with a single `apikey` header (not Basic
      Auth) and its form body carries the actual message as a JSON object in a `message` field
      (`{"type":"text","text":"..."}`), not a bare string — confirmed by reading Gupshup's own API
      reference rather than assumed to match Twilio/Exotel's SMS conventions. Twilio's WhatsApp leg
      reuses the exact Messages resource `TwilioSmsClient` already posts to, just with every address
      prefixed `whatsapp:` — the same account credentials, a new `whatsapp-from-number` field since a
      WhatsApp sender must be individually registered with Meta and is rarely the same number a
      Twilio account uses for voice calls.

      A real constraint named explicitly rather than engineered around speculatively: WhatsApp
      Business Platform policy (Meta's rule, identical for both Gupshup and Twilio as the underlying
      transport) requires a pre-approved, Meta-reviewed content template for any business-initiated
      message sent more than 24 hours after the customer's last inbound message. Both new clients
      send free-text only — building template support (registering templates, mapping named
      variables) is real, deferred work this checklist item didn't ask for, not a corner silently
      cut.

      The same pre-existing gap already named for SMS applies here too, and is not re-litigated:
      nothing in the live orchestration path calls a WhatsApp-sending tool today — `WhatsAppProviderPort`
      has no consumer at all yet, not even a preset tool, unlike `SmsProviderPort`'s existing
      (also-unwired) `send_sms`. Wiring an actual "send WhatsApp" action into orchestration is
      separate future work.

      Verified live: started the real app with `agent.provider.whatsapp=market-routed` and real
      Gupshup/Twilio credentials configured, confirmed clean Spring context startup with no missing
      dependency or ambiguous-constructor bug.

### Stage 8 — Integrations + public surface (5–6 wk) — done

- [x] OpenAPI spec generated from the §9 surface; Node + Python SDKs generated from it. Checked the
      codebase before writing anything: springdoc-openapi was already a dependency, already
      auto-generating a real, 82-route spec from the live controllers with zero manual annotation —
      the missing piece was scoping it to the genuinely customer-facing subset and actually wiring
      up SDK generation, not building spec generation from scratch.

      `OpenApiConfig.publicApi()` (a `GroupedOpenApi` bean, `/api-docs/public`) scopes the spec to
      the three §9 areas that actually exist as real endpoints today — agents, calls (read-only),
      campaigns. §9 also names knowledge-bases and tenant-registered webhooks; neither has a REST
      endpoint in this codebase yet, so neither is in the spec — a real, named gap, not something
      pretended to be covered. A real defect found only by actually running a generated client
      against the live app, not by inspection: springdoc emits no `securitySchemes`/`security` block
      at all unless one is explicitly declared (Spring Security's filters are invisible to its
      introspection), so every generated SDK method was silently dropping any credentials a caller
      configured — the first Node smoke test failed with a bare 401 before `OpenApiConfig` declared
      the HTTP Basic scheme this app's `SecurityConfig` actually enforces by default.

      `sdks/node` (TypeScript, `typescript-axios`) and `sdks/python` (`urllib3`/`pydantic`) are
      genuinely generated by OpenAPI Generator (open source, not hand-written), via `sdks/generate.sh`
      — matching this codebase's existing precedent for committing generated code
      (`media-runtime/holos_media/proto/media_pb2*.py` is committed, not gitignored) so consumers
      don't need the generator toolchain just to use the SDK. Both generators' own defaults needed
      real fixes, confirmed by actually building rather than assumed from issue trackers: Node's
      `axios: "^1.6.1"` resolves to a version whose changed internal types break the generated
      `common.ts` outright; Python's echoed `license.name` produces a `pyproject.toml` modern
      setuptools rejects. Neither has a generator config property to override it, so both are
      patched post-generation by the same script that produced them, not by hand-editing generated
      output.

      Proved with real, not synthetic, end-to-end smoke tests (`sdks/smoke-tests/`, deliberately
      outside `sdks/node`/`sdks/python` since `generate.sh` does `rm -rf` on both every run): each
      generated client lists a tenant's agents (real HTTP call) and creates one (real HTTP call,
      real persisted row) against the actual live app — proof the generated request/response shapes
      match the real API, not just that they compile.

      A real, honest test-infrastructure gap: this codebase's own pre-existing
      `SecurityConfigTest.restrictsSwaggerAndPrometheus` already documents that `/api-docs` 404s
      under `MockMvc` even with valid credentials — a known springdoc-under-test-bootstrap quirk
      that predates this slice, confirmed by reading that test rather than assumed. The same holds
      for `/api-docs/public` under a real embedded server via `TestRestTemplate` (tried, and 404s
      the same way) — so this slice's own regression coverage for the public group's exact route
      scoping is the live verification below, not an automated Java test, the same call this
      codebase's own existing test already made for the ungrouped endpoint.

      Verified live: started the real app, confirmed `/api-docs/public` returns exactly the 16
      expected routes with the declared security scheme, onboarded a tenant, and ran both smoke
      tests to completion against it — a real agent created through each SDK, visible back through
      the same API.
- [x] Zoho + LeadSquared sync first (India), HubSpot + Salesforce second (Global) — all four
      vendors built in one slice, matching the plan's own India-then-Global ordering but covering
      both legs rather than picking one primary per market, since unlike SMS/WhatsApp carrier
      selection, which CRM a tenant uses is the tenant's own choice, not something derivable from
      `TenantMarketProfile`. `TenantRoutedCrmSyncPort` (disabled by default like every other real
      provider port in this codebase) looks up each tenant's own `CrmConnection` row
      (`tenant_id UNIQUE` — one connection per tenant at a time) and dispatches to the matching
      vendor client by `CrmProvider` enum, not by market.

      Each vendor client hits its real, researched API contract — no fabricated endpoints or
      response shapes: Zoho CRM (`POST {api-domain}/crm/v6/Leads/upsert` with
      `duplicate_check_fields:["Mobile"]`, then a Notes POST); LeadSquared
      (`Lead.CreateOrUpdate` with query-string `accessKey`/`secretKey` auth, an
      `[{Attribute,Value}]` body shape, and a real business-logic check most clients would miss —
      LeadSquared can return HTTP 200 with `"Status":"Error"` in the body, so the client parses
      the body rather than trusting the status code alone); HubSpot
      (`POST /crm/v3/objects/contacts/batch/upsert` with `idProperty:"phone"`, then a Note POST
      using the real, confirmed `associationTypeId: 202` for note-to-contact associations);
      Salesforce (`PATCH /services/data/v59.0/sobjects/Lead/{externalIdField}/{externalIdValue}`,
      the "upsert by external ID" resource, followed by a `Task` POST).

      Three real, named prerequisites this slice does not silently paper over: HubSpot's `phone`
      property is not unique by default, so `idProperty:"phone"` upserts fail until the tenant's
      own portal admin marks it unique; Salesforce's external-ID upsert has no built-in
      phone-number match the way Zoho/LeadSquared do, so it requires a real, org-admin-provisioned
      custom External ID field (`CrmConnection.secondaryCredential` carries its API name — no safe
      default exists); LeadSquared's activity-logging endpoint could not be verified against a
      real contract (its docs site returned HTTP 403 to both `WebFetch` and the in-app browser,
      worked around via `WebSearch` for everything else) and so is explicitly NOT implemented,
      named as a gap in the client's own javadoc rather than guessed at.

      Two real bugs caught live, not by inspection. First, all four vendor clients initially broke
      Spring's implicit single-constructor autowiring the same way every previous provider client
      in this codebase already has — a second, package-private, test-only constructor left Spring
      with no unambiguous constructor to autowire, fixed by adding `@Autowired` to each intended
      production constructor. Second, and more interesting:
      `CrmConnectionService.connect()` (create-or-replace, since a tenant has exactly one CRM
      connection at a time) deleted the existing row and saved a new one in the same transaction —
      under Hibernate's default flush deferral, the DELETE's SQL can execute *after* the INSERT's,
      so the INSERT trips the real `crm_connection.tenant_id UNIQUE` constraint against a row that,
      from the database's mid-transaction perspective, still exists. Caught by a real
      reconnect-to-a-different-provider test throwing `DataIntegrityViolationException`, not
      inspection; fixed with an explicit `repository.flush()` between the delete and the save.

      Verified live end to end: started the real app with `CRM_PROVIDER=tenant-routed`, onboarded
      a real tenant, connected it to a local Zoho-shaped HTTP receiver via
      `PUT /api/v1/tenants/{tenantId}/crm/connection`, and triggered
      `POST /api/v1/tenants/{tenantId}/crm/sync` — the receiver's log confirmed two real requests
      arrived in the right order: the `Leads/upsert` POST with the correct
      `Authorization: Zoho-oauthtoken ...` header and `Mobile`/`duplicate_check_fields` body shape,
      followed by the `Leads/{id}/Notes` POST carrying the interaction summary. Suite: 675 -> 696
      (21 new tests: `ZohoCrmClientTest`, `LeadSquaredCrmClientTest`, `HubSpotCrmClientTest`,
      `SalesforceCrmClientTest`, `TenantRoutedCrmSyncPortTest`, `CrmApiTest`).
- [x] Make/n8n webhook-shaped integration — genuinely platform-agnostic, matching the plan's own
      "webhook-shaped, low effort" framing: any tool that can receive a signed JSON POST (Make,
      n8n, GoHighLevel, or a tenant's own endpoint) subscribes the same way, no per-platform code.
      `POST/GET/DELETE /api/v1/tenants/{tenantId}/webhooks` registers/lists/deletes a subscription
      (a target URL plus an optional comma-separated event-type filter); the signing secret is
      shown exactly once, in the creation response, never persisted anywhere a later read could
      leak it back out — the same discipline any real webhook provider (Stripe, GitHub) already
      applies to its own signing secrets.

      `WebhookDeliveryRelay` (disabled by default like every other real relay in this codebase) is
      a genuinely new consumer of the existing outbox — not a parallel notification mechanism.
      `OutboxEvent` gained a third independent cursor (`webhookFannedOutAt`), the same "second
      cursor, not a shared one" reasoning `clickhouseSyncedAt` already established for the
      ClickHouse sink, since fan-out (deciding which subscriptions an event matches) has its own,
      genuinely different progress to track from either the Kafka relay's own status field or
      ClickHouse's sync timestamp. `WebhookDelivery` is one row per (event, matching subscription)
      pair, so a delivery failure to one subscriber never blocks or retries delivery to another.
      Deliveries are HMAC-SHA256 signed (`X-Holos-Signature`), the same well-known pattern every
      real webhook provider uses, verified live end to end: a local receiver confirmed the
      signature matches an independently recomputed HMAC using the returned secret.

      A real, pre-existing gap surfaced only by live-verifying this relay against a running app,
      not by inspection: fan-out silently skips any event whose `tenantId` is null, and that
      turned out to be the *common* case, not a rare edge — `DomainEvent.now()` reads
      `TenantContextHolder`, which only `TenantContextInterceptor` populates, and only for routes
      carrying a `{tenantId}` path variable. Every event published from `/api/v1/ai/sessions` (the
      Stage 7 chat channel) or a Twilio/Exotel webhook carries a null `tenantId` today, so none of
      those events can ever fan out to a subscriber — not a bug in this relay, but a real,
      separate architectural gap in how ambient tenant context propagates across route families,
      named explicitly rather than silently worked around. One narrowly-justified instance was
      fixed alongside this relay, since nothing else could be live-verified without it:
      `TenantOnboardingService` published `TenantOnboarded` via `DomainEvent.now()` even though it
      already has the tenant id in hand (onboarding a tenant is a platform-admin operation with no
      ambient tenant context to read in the first place) — switched to `DomainEvent.forTenant`.

      Verified live end to end, not just via tests: started the real app with
      `agent.webhook-relay.enabled=true`, registered a real subscription pointing at a local HTTP
      receiver, created a real tenant-scoped record (a consumer-services request, published through
      a route `TenantContextInterceptor` actually covers), and confirmed the receiver got a real,
      correctly-signed POST — independently verified by recomputing the HMAC signature in Python
      against the subscription's own returned secret and confirming an exact match.
- [x] Self-serve signup, API key issuance, Razorpay billing wired to the Stage 0 metering ledger —
      closes the fourth and final Stage 8 item. `POST /api/v1/signup` (deliberately `permitAll`,
      the same as any real signup form: there is no credential to present before the tenant and its
      first key exist) does all three in one call — onboards the tenant via the existing
      `TenantOnboardingService`, issues a real, DB-backed API key, and creates a `FREE`-plan
      billing account. Explicitly out of scope for this slice, named rather than silently skipped:
      email verification, a password, a captcha, and rate limiting — this proves the
      tenant-creation-to-first-API-call path end to end, not a production-hardened public
      registration flow.

      **API keys are a genuinely new, DB-backed credential**, distinct from
      `agent.security.tenant-api-keys` (the pre-existing static, ops-configured map
      `ServiceApiKeyAuthenticationFilter` already checked): that map is for credentials an operator
      hand-provisions ahead of time, while `tenant_api_key` is for credentials a tenant issues
      itself, at any time, through `POST/GET/DELETE /api/v1/tenants/{tenantId}/api-keys`. Only a
      SHA-256 hash is ever persisted — the plaintext is generated once and returned in that one
      response, the same "shown once" discipline `WebhookSubscription`'s signing secret already
      established. Both credential sources are checked against the same `X-Service-Api-Key` header
      by the same filter, so no client-facing behavior changed for the existing static-key path.

      **Billing is deliberately per-tenant, not derived from usage.** A tenant's `BillingPlan`
      (`FREE`/`STARTER`/`GROWTH`/`ENTERPRISE`) is a label; the amount on any given invoice is always
      supplied explicitly by the caller generating it, never computed from usage quantities. This
      was a direct, deliberate consequence of reading `UsageLedgerQueryService`'s own javadoc before
      writing a line of billing code — it already names, precisely, that there is no
      price-per-`UsageComponent` rate anywhere in this codebase, and explicitly frames inventing one
      as dishonest. Building a per-unit rate table for this slice would have contradicted that
      already-made call, not extended it. Instead, `BillingInvoiceService` still genuinely wires the
      Stage 0 metering ledger into every invoice: `UsageLedgerQueryService.breakdownForPeriod`
      (a new method, reusing `breakdownForCall`'s exact grouping logic against a new
      `findByTenantIdAndOccurredAtBetween` query) pulls the real per-component quantities for the
      billing period and attaches them as the Razorpay invoice's `notes` field — real numbers from a
      real source, informational only, never multiplied into the charged amount.

      **`com.holos.billing` is a new package, deliberately separate from
      `com.holos.provider.payment`** — that port is in-call customer bill-pay (Razorpay + BBPS, a
      utility rail), this is tenant subscription billing (Razorpay Customers + Invoices, a card/UPI
      rail); they share a vendor, not a concern. `RazorpayGatewayPort` (mock default, `real` gated
      behind `agent.provider.billing=razorpay`, disabled by default like every other real provider
      adapter this session has built) is split from persistence exactly the way `CrmSyncPort` is
      split from `CrmConnectionService` — it only ever talks to Razorpay, never touches a
      repository. `RazorpayClient` hits Razorpay's real, researched API contract: `POST
      /v1/customers` (Basic Auth, `key_id`:`key_secret`, `fail_existing:"0"` so re-ensuring an
      account never errors on a duplicate) and `POST /v1/invoices` (`type:"invoice"`, one
      `line_items` entry for the full amount, `notes` carrying the usage summary) — confirmed
      against Razorpay's own published API reference before writing the client, the same discipline
      every other vendor client this session has built already followed.

      Verified live end to end: started the real app with `BILLING_PROVIDER=razorpay` pointed at a
      local Razorpay-shaped HTTP receiver, called `POST /api/v1/signup` with no credentials at all,
      and confirmed the response carried a real customer id from the receiver
      (`razorpayCustomerId: cust_live_razorpay1`) and a real, usable API key. Used that self-serve
      key — not admin Basic Auth — to call `POST /api/v1/tenants/{tenantId}/billing/invoices`,
      proving the new DB-backed auth path works end to end, not just the billing logic behind it.
      The receiver's log confirmed two real requests: the customer-creation POST with the correct
      `Basic` auth header, and the invoice POST with the correct `line_items`/`notes` shape — notes
      correctly read `"No metered usage recorded for this period."` since no usage had been
      recorded for that tenant, proving the ledger wiring reports real absence honestly rather than
      fabricating a number. Suite: 696 → 724, all green (28 new tests: `ApiKeyServiceTest`,
      `ApiKeyApiTest`, `ApiKeyAuthenticationTest`, `RazorpayClientTest`, `BillingAccountServiceTest`,
      `BillingInvoiceServiceTest`, `BillingApiTest`, `SignupApiTest`).

### Stage 9 — Enterprise (parallel, ongoing) — code items done; DPDP DPA + CERT-In VAPT remain organizational, not code

- [x] SSO (SAML/OIDC) via Spring Security — real, tenant-scoped browser login via each tenant's own
      IdP (Okta, Azure AD, Google Workspace, or any real SAML/OIDC provider), not just the existing
      OAuth2 *resource-server* bearer-token validation (`agent.security.oauth2`, unchanged). A new
      `com.holos.security.sso` package: `SsoConnection` (one per tenant, `tenant_id UNIQUE`,
      create-or-replace with the same `repository.flush()` fix `CrmConnectionService` already
      needed), managed via `PUT/GET/DELETE /api/v1/tenants/{tenantId}/sso/connection`.

      **The tenant id is the OAuth2/SAML2 registration id, directly, with no separate identifier
      ever introduced.** `TenantOidcClientRegistrationRepository`/
      `TenantSamlRelyingPartyRegistrationRepository` both resolve `findByRegistrationId(tenantId)`
      straight from that tenant's stored `SsoConnection`, so `/oauth2/authorization/{tenantId}` and
      `/saml2/authenticate/{tenantId}` are the real login-start URLs, and
      `TenantAccessResolver` (extended with two new branches) confirms the *authenticated*
      registration id equals the requested path's tenant id before granting access — the same
      "entitlement from what was proven, never from the path alone" discipline every other tenant
      credential type in this codebase already follows.

      OIDC registration is built via Spring Security's own `ClientRegistrations.fromIssuerLocation`
      — real discovery against `{issuer}/.well-known/openid-configuration`, not hand-assembled
      endpoint URLs. SAML relying-party registration parses the tenant's stored X.509 verification
      certificate via `CertificateFactory`, the real parsing path production traffic exercises. Both
      are genuinely separate from the existing `agent.security.oauth2` resource-server config: this
      is the app acting as a relying party (redirecting a browser to an IdP and back), not validating
      bearer tokens issued elsewhere.

      **A real, deliberately scoped simplification, named rather than silently assumed**: every
      SSO login is granted `ROLE_TENANT_ADMIN`, never the more limited `AGENT_DESIGNER` — mapping an
      IdP's own group/role claims to Holos's finer-grained roles is real, separate, deferred work,
      matching this same checklist's next unstarted item ("Finish `TENANT_ADMIN`/`AGENT_DESIGNER`
      RBAC enforcement — currently declared, not enforced"). This SSO slice is the first thing that
      actually authenticates as one of those roles, not the thing that finishes distinguishing
      between them. Similarly, this relying party sends unsigned AuthnRequests and expects
      assertions over TLS rather than additionally encrypted — real, separate hardening for a
      production rollout, not silently assumed to already be in place.

      **A real, unplanned dependency conflict, found live not by inspection**: adding
      `spring-security-saml2-service-provider` pulls in OpenSAML, whose
      `net.shibboleth.utilities:java-support` dependency needs Guava's `jre` flavor
      (`Predicate`/`Function` extending `java.util.function`); this project's existing gRPC
      dependencies already pull in Guava's `android` flavor at the same version number, and Maven's
      nearest-declaration mediation picked that one — a real `IncompatibleClassChangeError` at SAML
      AuthnRequest-signing time, not a version mismatch. Fixed by declaring an explicit top-level
      `com.google.guava:guava:33.2.1-jre` dependency so it wins mediation over the transitive
      `android` flavor.

      Verified live end to end against a real running app (`SSO_ENABLED=true`): connected a tenant
      to a local OIDC discovery server and confirmed `GET /oauth2/authorization/{tenantId}`
      redirects to that server's real `authorize` endpoint with the correct `client_id`/
      `redirect_uri`/`scope`; connected the same tenant to a SAML asserting party and confirmed
      `GET /saml2/authenticate/{tenantId}` redirects to the configured SSO URL with a real,
      correctly-formed, base64/deflate-encoded `SAMLRequest` — independently decoded and confirmed
      to carry the right per-tenant ACS URL and Issuer. Suite: 724 → 743, all green (19 new tests:
      `SsoApiTest`, `TenantOidcClientRegistrationRepositoryTest`,
      `TenantSamlRelyingPartyRegistrationRepositoryTest`, `SsoLoginFlowTest`).
- [x] Finish `TENANT_ADMIN`/`AGENT_DESIGNER` RBAC enforcement (currently declared, not enforced) —
      closed two separate, real gaps the delta doc had already named honestly rather than assumed
      away: (1) no tenant-scoped role assignment store existed, so no request could ever prove it
      held one of these two roles for a specific tenant; (2) the JWT bearer resource-server path —
      the mechanism the delta doc's own text described as how these roles "arrive" — never actually
      worked, because no converter mapped any JWT claim to a `ROLE_*` authority at all.

      **A new `com.holos.security.rbac` package** adds `TenantUserRoleAssignment`
      (`tenant_user_role`, unique on `(tenant_id, subject)`) and
      `TenantUserRoleAssignmentService.resolveOrBootstrap`: the first subject to ever authenticate
      for a tenant becomes its `TENANT_ADMIN` automatically (the same "first user becomes admin"
      pattern most real multi-tenant SaaS platforms use), every subsequent unrecognized subject is
      denied — fail closed, matching this codebase's own established discipline — until an existing
      `TENANT_ADMIN` explicitly grants one via `PUT/GET/DELETE /api/v1/tenants/{tenantId}/roles/{subject}`.

      **The SSO login path (Stage 9's first item) no longer blindly grants `TENANT_ADMIN`.**
      `TenantAdminOidcUserService`/`TenantAdminSaml2AuthenticationConverter` were renamed to
      `TenantRoleOidcUserService`/`TenantRoleSaml2AuthenticationConverter` and now call
      `resolveOrBootstrap` for real, granting whichever role the subject actually holds (or denying
      login outright via a real `OAuth2AuthenticationException`/`Saml2AuthenticationException` if
      none). This closes the exact simplification named honestly in Slice 67's own SSO work.

      **A real, previously-nonfunctional JWT bearer path, fixed.** `SecurityConfig`'s
      `oauth2ResourceServer(...)` used `Customizer.withDefaults()`, whose default converter only
      ever produces `SCOPE_*` authorities from a `scope`/`scp` claim — a bearer JWT with a real
      `roles: ["TENANT_ADMIN"]` claim from a real IdP was rejected by every `hasAnyRole(...)` check
      on `/api/v1/tenants/**` regardless, no matter what it asserted. The new
      `JwtRoleAuthoritiesConverter` (configurable via `agent.security.jwt-roles-claim`, default
      `roles`) adds `ROLE_*` mapping alongside the existing scope-based one, not instead of it.

      **Real enforcement, not just a store**: the six tenant-administration controllers this session
      has built (SSO, API keys, billing, CRM connections, webhooks, telephony provisioning) plus the
      new role-assignment controller itself all gained `@PreAuthorize(TenantAdminAuthorization.EXPRESSION)`
      — `TENANT_ADMIN`-or-higher only, excluding `AGENT_DESIGNER`. `AgentController.promote()` drew
      the actual RBAC line at the one place it genuinely exists in the agent lifecycle
      (`DRAFT → STAGING → PRODUCTION`): `AGENT_DESIGNER` may promote up to `STAGING` — that is its
      job — but only `TENANT_ADMIN`-or-higher may promote to `PRODUCTION`, the point an agent starts
      talking to real customers. A `SecurityGate` bean makes every one of these expressions a no-op
      under `agent.security.enabled=false`, the same bypass `TenantAccessResolver` already grants at
      the tenant-context layer — without it, every existing test running with security disabled
      (the default test profile) would have started failing the moment any controller gained
      `@PreAuthorize`, caught live by running the full suite, not by inspection.

      Verified live end to end, twice: (1) a real RS256-signed JWT, `openssl`/PyJWT-generated,
      validated against a real local JWKS endpoint — with a `roles: ["TENANT_ADMIN"]` claim it
      authorized a `TENANT_ADMIN`-only route (`200`); the identical token without that claim was
      refused (`403`), proving the JWT bearer path is now real, not just declared. (2) the full
      MockMvc suite exercises real `OAuth2AuthenticationToken`/`Saml2Authentication` principals
      against the real filter chain and real `@PreAuthorize` evaluation — an `AGENT_DESIGNER` is
      refused on every administration controller, a `TENANT_ADMIN` succeeds, and the
      `STAGING`-vs-`PRODUCTION` promotion split holds exactly as designed. Suite: 743 → 762, all
      green (19 new tests: `TenantUserRoleAssignmentServiceTest`, `TenantUserRoleApiTest`,
      `TenantRoleEnforcementTest`, `JwtRoleAuthoritiesConverterTest`, `TenantRoleOidcUserServiceTest`).
- [x] On-prem packaging — closes the third Stage 9 item. `infra/on-prem/` is a self-contained
      Docker Compose bundle for a customer's own VM/bare-metal host, deliberately separate from
      `infra/docker-compose.yml` (local development: builds from source, publishes every port,
      ships default `voice_agent`/`voice_agent` credentials) and from `infra/oci`/`infra/aws`
      (managed Kubernetes + managed cloud databases) — the one deployment target none of the
      existing infra covered: no cloud, no Kubernetes, a site that cannot put customer data on a
      public cloud at all.

      **Every secret is required, none has a working default.** `docker-compose.yml` uses Compose's
      `${VAR:?message}` syntax throughout — `docker compose up` refuses to start and names exactly
      which variable is still unset, rather than silently falling back to a weak password. Verified
      live: unsetting `POSTGRES_PASSWORD` and running `docker compose config` fails immediately with
      that variable named, not a downstream Postgres auth error discovered later. `.env.example`'s
      own comments require a real bcrypt-hashed admin/support/operator/auditor password
      (`{bcrypt}...`), not the `{noop}` plaintext prefix the local-dev compose uses for convenience.

      **Only Caddy (80/443) is reachable from outside the container network.** Postgres, Redis,
      Redpanda, and the app's own 8080 publish no host port at all — a site's external firewall
      never needs a rule for any of them, a real hardening difference from the dev compose (which
      publishes all of them, deliberately, since it's never reachable from outside a developer's own
      machine). Caddy handles TLS automatically via Let's Encrypt by default; `README.md` documents
      the alternative Caddyfile block for a fully internal deployment with no public DNS or internet
      egress (a customer-supplied certificate file instead).

      **`backup.sh`/`restore.sh` are real, runnable scripts, not documentation placeholders.**
      `backup.sh` produces a `pg_dump -Fc` (compressed, selectively restorable) dump and verifies it
      with `pg_restore --list` before declaring success — a truncated or corrupt dump is caught
      immediately, not discovered during an actual disaster. `restore.sh` stops the app before
      restoring and starts it back up after, requiring a typed `yes` confirmation rather than
      accepting a scriptable `--force` flag, since this script runs rarely enough that a mistyped
      cron job overwriting production data is a real risk worth the friction. `holos.service` is a
      systemd unit (the standard `Type=oneshot`/`RemainAfterExit=yes` pattern for a
      docker-compose-managed service, matching `infra/oci/holos-web.service`'s own precedent) so the
      stack survives a host reboot without a human running `docker compose up`.

      **A real, previously-undiscovered production bug, caught live, not by inspection.** Bringing
      the stack up for the first time with `OUTBOX_RELAY_ENABLED=true` (required — the outbox relay
      is the audit trail's durable sink, not optional infrastructure a site can skip) crashed
      `KafkaOutboxRelay`'s bean creation outright:
      `Invalid fixedDelayString value "5s"; NumberFormatException`. `@Scheduled(fixedDelayString=...)`
      needs Spring's raw ISO-8601 duration format (`PT5S`), not the relaxed `5s` shorthand Boot's own
      `Duration`-typed property binding accepts elsewhere — the exact bug class this codebase had
      already found and fixed for `CAMPAIGN_DISPATCHER_FIXED_DELAY`/`CLICKHOUSE_RELAY_FIXED_DELAY`/
      `WEBHOOK_RELAY_FIXED_DELAY`'s own defaults, just never caught for `OUTBOX_RELAY_FIXED_DELAY`
      specifically because no prior test or live run in this whole rebuild had combined
      `OUTBOX_RELAY_ENABLED=true` with an actual application boot using its default value. Fixed by
      changing `application.yml`'s default from `5s` to `PT5S`, matching the other three relays
      exactly.

      Verified live end to end: built the real image from the repo's own `Dockerfile`, brought up
      the full five-container stack (`app`, `postgres`, `redis`, `redpanda`, `caddy`), confirmed
      Flyway auto-migrated all 29 migrations on first boot, onboarded a real tenant through Caddy's
      TLS termination (`https://localhost/api/v1/platform/tenants`), confirmed
      `KafkaOutboxRelay` actually published that tenant's `TenantOnboarded` event to the real
      Redpanda broker on its 5-second schedule (proving the `OUTBOX_RELAY_FIXED_DELAY` fix), ran
      `backup.sh` against the live database and confirmed the resulting dump's `pg_restore --list`
      showed all 278 real schema objects, then ran `restore.sh` against that same backup — the app
      came back healthy afterward and the tenant onboarded before the backup was confirmed to still
      exist through the running API, a genuine backup → restore round trip, not just "the script
      exited zero."
- [ ] DPDP DPA + CERT-In VAPT process — organisational work, tracked here for visibility, not code.
      Stays unchecked deliberately: the actual instruments (a counsel-drafted DPA, a CERT-In
      empanelled VAPT engagement) are external and cannot be produced or "closed" by this repo.
      What *is* done: [docs/dpdp-cert-in-readiness.md](dpdp-cert-in-readiness.md), a control-by-
      control engineering self-assessment answering the one question the two pre-existing compliance
      docs didn't — for each DPDP/CERT-In control either of them assumes, does the code actually do
      it. It found one critical, previously-undiscovered gap live in the code, not by inspecting
      config: `CallSessionRecord.apply()` unconditionally hardcodes `consentPrompted`/
      `recordingConsentCaptured` to `true` on every call regardless of any real signal — the
      compliance report's own consent metric has been meaningless since it was built. Also confirmed
      real but partial: retention/export/deletion SLAs are tracked (counted) but never enforced
      (nothing purges or fulfills them); transcript encryption is real but silently falls back to
      plaintext if its key is unset; the audit-trail hash is application-level, not database-
      enforced; call recording is referenced throughout config/schema but was never actually
      implemented. None of these were fixed in this pass — deliberately, matching this item's own
      "not code" framing — the readiness doc's own Part 3 is a priority-ordered list for whoever
      picks that follow-up work up next.

**Total: roughly 60–80 person-weeks**, sequenced so Stages 0–2 alone (~20–25 weeks) already produce
a rebuilt, dual-market-priced, versioned-agent voice platform — sellable before the builder UI or the
remaining channels exist.

---

## 11. Risk register

| Risk | Mitigation |
|---|---|
| Media runtime split breaks live-call reliability during cutover | Run Python runtime alongside the existing Java path behind a per-tenant flag; migrate tenants one at a time, keep the Java path as rollback until Stage 1 is proven in production |
| Graph interpreter (Stage 2) regresses the safety guarantees of hand-coded `LifecycleWorkflow` | The interpreter must enforce the same phase-ordering `WorkflowExecutor` already guarantees — this is a port of an invariant, not a redesign of it. Every existing scenario in the evaluation harness must still pass unchanged |
| Solo-founder bandwidth against 60–80 weeks of work | Sequence (§10) is designed so Stages 0–2 alone are independently sellable; the plan does not require finishing before revenue |
| STT/TTS quality on real 8kHz Indian telephony audio is unproven at this scope | Benchmark Sarvam and AI4Bharat against real call recordings before Stage 1 commits to a provider, per technology-stack.md's WER warning |

---

## 12. Status

**Stage 0** is mostly done — package rename, usage metering end to end, the market-profile domain,
and all five provider ports with safe defaults. Two items deliberately deferred rather than
half-built: the Postgres→ClickHouse sink, and the market-profile startup validator. Full account in
production-readiness-delta.md, Slice 19.

**Stage 1** has four slices done. First: the proto contract (two real correlation/design gaps caught
and fixed while building it, not left for later), the Python media runtime with mock providers, and
a cross-language test proving the Java and Python codegen outputs agree on the wire format. Second:
`MediaRuntimeRealtimeSessionClient`, a complete, tested `RealtimeSessionClient` implementation behind
the same disabled-by-default pattern as every other provider. Third: `BankMediaStreamHandler` — the
one handler already shared by the browser demo, Twilio, and Exotel — now runs an `"input_transcript"`
event through `handleCustomerUtterance`, the same call a typed browser utterance already triggers.
Fourth: `ShadowRoutingRealtimeSessionClient`, a per-tenant allowlist router between a candidate and
fallback provider that deliberately does not auto-swap mid-session on failure — a shadow-run's job is
to surface problems, not mask them. Full account in Slices 20 through 23.

**Worth restating plainly, because it is the actual significance of the third slice:** for a real
Twilio/Exotel call today, selecting `openai` never reaches this platform's own `WorkflowExecutor` —
OpenAI Realtime decides the response server-side and this platform's own orchestration never sees
the turn. Selecting `media-runtime` is the first realtime provider where that stops being true.

**Two real bugs found and fixed while building the fourth slice, not after:** a genuine race in
`MediaRuntimeRealtimeSessionClient` where a synchronous connection failure could emit its error
before a sink was ever bound to hear it — the exact failure the shadow-run mechanism exists to catch
— fixed by making `startSession` properly asynchronous and buffering any event emitted before a sink
binds. And a real resource leak: the gRPC channel was never closed on shutdown, fixed with a
`close()` default added to `RealtimeSessionClient` and wired to `@PreDestroy`.

Not started, and not attempted yet: real LiveKit Agents integration, real STT/TTS adapters, semantic
turn detection, actually routing real traffic through the shadow-run mechanism, and any live-traffic
migration. Nothing touches the current, working, in-process audio path — `agent.realtime.provider`
still defaults to `mock`, and an empty `shadow-run.tenant-allowlist` (the default) means selecting
`shadow` routes every session to the fallback provider unchanged.

Actually exercising the shadow-run mechanism — deploying `media-runtime/` somewhere reachable and
opting a real tenant into it — needs something outside this repository (a running deployment) and is
still open; Stage 2 work is not blocked on it, so it was picked up in parallel rather than waited on.

**Stage 2** has two slices done. First: the schema (`V11__agent_versioning.sql`), the domain model
(`AgentDefinition`/`AgentVersion`), and `FlowGraphValidator`, which re-earns the phase-ordering
guarantee a data-defined graph loses for free the moment it stops being Java — including a same-phase
cycle gap found while testing the validator itself, fixed with an explicit DFS check rather than
narrowed away. `AgentVersionService` is the save-time gate this all serves. Second: `FlowGraphInterpreter`
— the piece everything else in this stage actually depends on — built by *composing* the existing
`WorkflowExecutor` rather than modifying it, so the phase-ordering guarantee for whichever node runs
comes entirely from that unchanged class. One node runs per call, never a silent chain of several: a
`COMPLETED` node with a successor advances the interpreter's notion of the current node for the next
call, but this call still returns that node's own result — the same discipline that already governs a
single hand-coded workflow's multi-turn interactions, just tracked one level up. Two more validator
checks landed alongside it, both because the validator and interpreter must never disagree about what
a graph is allowed to look like: exactly one root node, and at most one outgoing edge per node, since
branching on a `WorkflowResult` is real, unbuilt complexity rather than something to fake. Full
account in Slices 24 and 25.

**Registering built-in workflows as invokable node types turned out not to be a separate task at
all** — `FlowGraphInterpreter` resolves a node's `workflowKey` through the same
`LifecycleWorkflowRegistry` every hand-coded workflow already registers itself into, so anything the
validator already accepts as a known key, the interpreter can already run.

**Third slice: wired into a live handler.** `ConversationFlowRunner` translates between real
`CallSession` state and the interpreter's stateless contract — the same relationship
`LifecycleConversationRouter` already has to `WorkflowExecutor`, one level up — and a new
`"flow.utterance"` event on `BankMediaStreamHandler` reaches it, additive and parallel to the
existing intent-classification path rather than merged into it. `CallSession` gained two small,
in-memory-only fields (`pendingFlowNodeId`, `awaitingFlowConfirmation`) matching the existing
`pendingWorkflowKey` precedent exactly. Verified with a real three-turn conversation — intake,
confirmation, completion — through the genuine `meter_reading_submission` workflow, not just
interpreter transitions in isolation. Full account in Slices 24 through 26.

**Fourth slice (2026-08-20): A/B routing and evaluation-harness wiring.** `AgentVersion` gained a
mutable `trafficPercentage` column (`V35__agent_version_traffic_percentage.sql`) — mutable unlike
every other field on that otherwise-immutable-once-created entity, since it is routing configuration,
not authored content. `AgentVersionTrafficRouter` picks which of a tenant's `PRODUCTION` versions
serves one call, bucketed deterministically by hashing the call's own session id — the same idiom
`QaRunner.isSampledIn` already established for percentage sampling, for the same reason: a config
diff explains why a call landed where it did, not a coin flip a log line has to reconstruct after the
fact. Versions with no explicit percentage split whatever the explicit ones didn't claim, evenly, with
any remainder going to the earliest versions by id so shares always sum to exactly 100.
`BankingVoiceAgentService.resolveSystemInstructions` now calls the router instead of an arbitrary
`.findFirst()` over `findByAgentDefinitionAndStatus` — which is what silently made two simultaneous
`PRODUCTION` versions possible to create in the first place (no exclusivity check in
`AgentVersion.promoteTo`), but never decided between them. The version actually chosen is recorded on
`CallSession.agentVersionId` (new field, same non-constructor/not-restored shape as the existing
`agentId`) and persisted to `call_sessions.agent_version_id`
(`V36__call_sessions_agent_version_id.sql`) — closing the exact gap Stage 4's own "by agent" QA
sampling entry named as blocking it.

`ScenarioRunner` now drives `ConversationScenario.throughFlow(agentVersionId)` scenarios through
`ConversationFlowRunner` instead of the hand-coded `BankingVoiceAgentService` turn methods, adapting
`FlowExecutionResult` into a synthetic `AgentTurn` so the existing assertion machinery applies
unchanged to both paths. That adapter is honest about a real structural gap: `WorkflowResult` has no
`CallIntent`/`toolName`/`EscalationReason` equivalent, so a flow scenario that asserts
`expectedIntent`/`expectedTool`/`expectedReason` fails loudly rather than silently passing on a
fabricated value — verified with a test that asserts exactly that failure. Only `UTTERANCE` steps run
through the interpreter; a flow scenario with a `SECURE_OTP`/`VOICE_BIOMETRIC` step is rejected rather
than misrouted, since `ConversationFlowRunner` starts no authentication challenge on that path (see
its own javadoc). The new `ScenarioRunnerConversationFlowTest` reuses the same one-node
`meter_reading_submission` graph fixture as `ConversationFlowRunnerTest`, run end to end through
`ScenarioRunner` rather than calling `ConversationFlowRunner` directly, and exercises the interpreter's
real, un-verified-session behaviour (intake still runs before the identity gate, matching
`WorkflowExecutor`'s existing phase ordering) rather than a synthetic happy path — there was no seam to
inject a pre-verified session into `ScenarioRunner`'s own `startSession` call, and building one was out
of scope for this slice.

Not started: the promotion REST endpoint (belongs with Stage 8's public API), any UI/API to actually
set `trafficPercentage` from outside a direct service call, extending `CallSessionSnapshot` to surface
`agentVersionId` on dashboard/monitoring surfaces (deliberately not done in this slice — a display
concern separate from the persistence gap being closed), and any tenant-level concept of "the active
production agent for this tenant" — `agentVersionId` is still supplied by the caller on every turn,
not resolved from the tenant.

**Stage 3** has its first slice done: `knowledge_base`/`knowledge_base_chunk`
(`V12__knowledge_base.sql`, the same jsonb-as-text deviation as `V11` and for the identical
H2-testability reason), `EmbeddingPort` + a mock that does real, deterministic, testable work rather
than standing in as a no-op, and `KnowledgeBaseService` — create, embed-and-store, and tenant-scoped
search. The tenant-isolation check reuses `TenantAccessResolver`'s exact "a cross-tenant attempt and
a genuinely unknown id must be indistinguishable" discipline: filtering by tenant before the lookup
fails is what makes that true, not a separately-thrown message. Full account in Slice 27.

**Second slice: TEXT and URL ingestion.** `TextChunker` packs whole sentences up to a configurable
size with configurable overlap, rather than cutting at a fixed offset — a chunk boundary landing
mid-sentence would otherwise leave that sentence findable by neither neighbouring chunk.
`KnowledgeBaseIngestService` calls it and stores the result through `KnowledgeBaseService.addChunk`.
`SafeUrlFetcher` closes an SSRF hole *before* URL ingestion has any caller — a "fetch this URL"
feature is a classic vector for reaching a private network on the tenant's behalf (a cloud metadata
endpoint, an internal admin panel with no auth because it assumed only internal callers could reach
it), so every fetch resolves the hostname and refuses loopback/private/link-local/multicast
addresses and refuses to follow redirects rather than re-validating a redirect chain. DNS-rebinding
is a stated, real gap, not a hidden one. Full account in Slice 28.

**Third slice: both remaining tool types.** Custom webhook tools are declared, not coded:
`CustomToolDefinition` (`V13__custom_tools.sql`) holds a tenant's own name, description, industries,
endpoint, and the same authorization metadata a built-in `RegisteredTool` declares.
`CustomToolDefinitionService.register` runs two gates before a tool can ever be authorized or
called — a name collision check against the built-in `ToolRegistry` (a tenant can never shadow a
platform tool, also re-checked live in `ToolAuthorizationService`'s resolution order, built-in
first) and a light endpoint check reusing a newly-extracted `PrivateAddressGuard` (the same address
predicate `SafeUrlFetcher` already enforced, now shared rather than duplicated). `ToolAuthorizationService`
gained exactly one new thing: a `resolve()` step that falls back to a tenant's own custom tools when
no built-in tool claims the name — every decision rule after that resolution (industry, auth level,
confirmation) is the identical, unmodified code every built-in tool already runs through.
`WebhookToolInvoker` is the real enforcement point — it re-resolves and re-checks the address on
every actual call, not just once at registration, and refuses redirects the same way `SafeUrlFetcher`
does.

**A registration-time design correction found while writing its own tests, not a workaround:** the
first cut of `CustomToolDefinitionService.register` hard-failed if the endpoint hostname could not be
resolved right then. That is the wrong failure mode — DNS can be provisioned after registration, a
transient DNS hiccup should not block onboarding, and a registration-time snapshot could not defend
against a host that starts resolving to a private address later anyway (`WebhookToolInvoker`'s
per-call check is what actually matters for that). Fixed to only reject a *resolvable* address that
turns out private; an unresolvable one is let through, matching what security value the check can
honestly provide.

Preset tools are a new `PresetToolExecutor` built almost entirely on infrastructure this codebase
already has: `send_sms` calls the existing `SmsProviderPort`, `warm_transfer` calls the existing
`HumanHandoffService`. `end_call` and `send_dtmf` needed something new — `end_call` because the
executor has no access to the transport that would actually hang up (only the live handler does), so
it records the request on `CallSession` (`requestEndCall()`/`isEndCallRequested()`, the same
"session records intent, handler owns the transport" split already used for `pendingFlowNodeId`) for
the handler to act on; `send_dtmf` because no outbound-DTMF provider integration exists yet, so it
gets a new `DtmfInjectionPort` behind the same disabled-by-default-with-mock pattern as every other
external integration here. All four are state-changing, so all four require at least
`ToolAuthLevel.IDENTIFIED` — `RegisteredTool`'s own construction-time invariant would reject `NONE`
for a non-`READ_ONLY` tool, and that invariant is doing real work here too.

**Both tool types are deliberately not yet wired into a live call.** The only live tool-dispatch path
today, `WorkflowToolRouter`, is a fixed switch over the `CallIntent` enum, not an arbitrary
model-proposed tool name — there is nowhere for a custom or preset tool call to arrive from during a
real call yet. Generalizing that dispatch to let a model propose any registered or custom tool name is
separate work, not attempted here. Full account in Slice 29.

Not started: site crawling (meaningfully more than a single fetch — link discovery, bounded
depth/page count, `robots.txt`), PDF/DOCX parsing (each needs its own new dependency), a real
embedding provider behind `EmbeddingPort` (Sarvam or self-hosted BGE-M3), the scheduled/diffing half
of re-sync (freshness tracking itself now exists), and wiring retrieval into the LLM-fallback path.

**Next:** site crawling, or generalizing live tool dispatch beyond the fixed `CallIntent` switch so
this slice's two tool types (and Stage 2's data-driven flow graphs) can actually be reached from a
real call — both genuinely independent of what exists now.

**Stage 4** has its prerequisite slice done. The plan's own framing — "all three items are read-side
work over the conversation event stream that already exists" — was checked against
`BankingVoiceAgentService.endSession()` before anything was built on top of it, and the premise did
not hold: every call ended silently, with a durable transcript and a durable `call_sessions` row but
no event fanned out anywhere. `endSession` now publishes one `CallCompleted` `DomainEvent` per call,
carrying duration, final intent, escalation state, and verification state — deliberately not the
transcript itself, the same "audit events fan out with different retention than the session store"
reasoning `HumanHandoffService.publish` already applies to its own payload. A consumer that needs the
full transcript looks it up from `call_transcript_entries` by session id.

`EventPublisher` is a new, nullable constructor dependency on `BankingVoiceAgentService` — nullable
because the legacy 7-argument test constructor still exists and intentionally leaves optional
collaborators (`operationalMetrics`, `humanHandoffService`, `usageRecorder`, now `eventPublisher`)
unset, the same pattern already used for the others, so `endSession` guards the publish call the same
way it already guards `operationalMetrics`/`usageRecorder`. Verified that ending an already-ended
session does not double-publish, and that a service built via the legacy constructor still ends a
session cleanly with no listener attached. Full account in Slice 30.

**Second slice: the tenant-defined extraction schema.** `PostCallAnalysisSchema`
(`V14__post_call_analysis_schema.sql`) follows `CustomToolDefinition`'s shape closely — a tenant-owned,
named entity, unique per `(tenant_id, name)`, the same "unowned and unknown are indistinguishable"
natural key. Where it goes further: `CustomToolDefinition.requestSchemaJson` is validated for JSON
syntax only, because an arbitrary tenant webhook's request shape is not this platform's to define.
An extraction schema's field vocabulary *is* — `boolean`/`text`/`number`/`selector`, closed
deliberately, because whatever evaluates a schema against a transcript needs a small, fixed set of
shapes to prompt for and parse a response into. So `ExtractionSchema`/`AnalysisField` are real,
structurally-validated data, not a JSON blob: each field's own local invariants (blank key/label, a
selector needing at least two non-blank options, a non-selector declaring none) are enforced at
construction on the record itself — the same "invariant a single class can enforce locally, enforce
locally" reasoning `RegisteredTool` already applies — while `ExtractionSchemaValidator` checks only
the two things that genuinely need the whole field list at once: at least one field, and no duplicate
field keys. `PostCallAnalysisSchemaService.register` runs that validator *before* a row is written,
mirroring `AgentVersionService`'s save-time gate for `FlowGraph` exactly.

**Third slice: the deterministic model boundary for extraction.** `PostCallExtractionGateway` is
`IntentInferenceGateway`'s discipline applied to a new closed vocabulary. That discipline —
opt-in by default, one call, hard timeout via a cancellable `Future`, bounded input, fails safe on
any exception — is structurally identical between the two; what differs is what "closed vocabulary"
means for each. `IntentInferenceGateway` validates a proposal against a fixed `CallIntent` enum;
`PostCallExtractionGateway` validates each proposed value against its *own field's* declared type
from a tenant's schema — `AnalysisFieldType.BOOLEAN` accepts only `true`/`false`, `NUMBER` must
parse, `SELECTOR` must land in that field's own declared option list, and a key the schema never
declared is dropped before any type check even runs. Each field is validated independently, so one
bad value costs that field, not the whole evaluation — a partial result, not a failure.

`DisabledPostCallExtractionPort` is the shipped default, same as every other new provider boundary —
but unlike a mock STT/TTS/SMS provider, there is nothing honest to fabricate for an open-ended
extraction task, so the mock is simply "propose nothing," identical in shape to
`DisabledIntentInferencePort`.

**Fourth slice: the `CallCompleted` listener, closing the loop end to end even though nothing
intelligent happens inside it yet.** `PostCallAnalysisRunner` is called directly from
`BankingVoiceAgentService.endSession()`, immediately after `CallCompleted` is published — a genuine
in-process reaction rather than a new generic pub-sub layer, which would have been premature
abstraction for the one listener this event needs today (no other event type has one). The cheap
path is the common one: most tenants have registered no schema, and `listForTenant` returning empty
means the transcript is never even loaded and the extraction gateway is never touched.

When a tenant does have enabled schemas, the runner builds one ordered transcript string from
`call_transcript_entries` (`speaker: text`, joined by sequence number — the same table
`DurableCallSessionPersistence` already flushes to before `CallCompleted` is published, so the
transcript is guaranteed complete by the time this reads it), evaluates each schema independently
through `PostCallExtractionGateway`, and stores one `PostCallAnalysisResult`
(`V15__post_call_analysis_result.sql`) per schema. One schema's evaluation throwing is caught, logged,
and does not stop the next schema from running — proved directly: a test registers a
throwing-then-succeeding gateway across two schemas and asserts the second's result still lands.

**A real, named limitation, not an oversight: this runs synchronously on the call-teardown path.**
`PostCallExtractionGateway` is already timeout-bounded, so this cannot hang forever, but a real
(non-disabled) provider taking the full configured timeout still adds that long to `endSession()`
before the WebSocket close path continues. With the shipped `disabled` extraction provider this is
negligible today; moving it off the hot path (a scheduled poller, or genuine async dispatch with its
own transaction) is real future work, stated rather than silently deferred.

**Fifth slice: the first real LLM provider in this codebase.** `OpenAiPostCallExtractionPort` calls
OpenAI's chat completions API in JSON mode, translating a schema's fields into a system prompt
(`- key (TYPE): label [one of: options]` per field) and the model's reply into an
`ExtractionProposal` — nothing more. It deliberately re-does none of `PostCallExtractionGateway`'s
job: no transcript truncation (already bounded), no independent timeout enforcement beyond the
request-level one (the gateway's own hard-timeout-via-`Future` already bounds the whole call), and
no per-field type validation (the gateway checks every returned value against its field's declared
type after this returns). This class exists only to produce one more untrusted proposal for the same
deterministic gate every other provider's output already has to pass through — the "model output is
untrusted" rule holds exactly as much for a real LLM as it did for the disabled stub.

Coexists with `DisabledPostCallExtractionPort` through the identical mechanism
`OpenAiRealtimeSessionClient` already coexists with the mock realtime client: both gate on the same
property (`agent.post-call.extraction.provider`), different `havingValue`s, no `matchIfMissing` on
the real one — Spring activates exactly one bean per value, so there is nothing to reconcile between
them.

**Every failure mode degrades to empty behind one outer catch, not scattered per-failure-mode
handling — proved directly, one test per mode.** A missing API key is refused before any HTTP call
is made at all (asserted by never registering a server handler for that test, so any accidental
request would fail loudly). A non-2xx status, a response body that isn't JSON at all, a
well-formed response whose `content` field isn't itself valid JSON, and a `content` that parses as
JSON but isn't a JSON *object* (a bare array) each get their own test — four genuinely different ways
a real API response can go wrong, not one generic "throws → empty" check standing in for all of them.

**Sixth slice: webhook delivery, reusing rather than re-deriving two things this codebase already
got right.** `PostCallAnalysisDeliveryRelay` is `KafkaOutboxRelay` applied to a different
destination — same shape, same disabled-by-default opt-in, same "lock a batch of `PENDING` rows,
attempt each, mark delivered or retry" scheduled loop. `PostCallAnalysisDelivery`'s
`status`/`attempts`/`lastError` columns mirror `OutboxEvent`'s `status`/`publishAttempts`/
`failureReason` deliberately — the retry discipline already proven correct there needed no
reinvention here. The actual HTTP call reuses `WebhookToolInvoker` directly rather than building a
third independent SSRF-guarded POST client (the first two are `SafeUrlFetcher` and
`WebhookToolInvoker` itself) — a tenant-configured delivery webhook is the identical address-validation
risk a custom tool's endpoint already is. What this slice adds is exactly the part
`WebhookToolInvoker` deliberately doesn't do itself: durable, scheduled retry bookkeeping across
multiple attempts, not one synchronous call.

A schema's webhook is attached as its own step, deliberately not a `register()` parameter —
`PostCallAnalysisSchemaService.configureWebhookDelivery` reuses the exact tolerant-of-unresolvable,
reject-if-resolvable-and-private validation `configureWebhookDelivery`'s registration-time sibling
in `CustomToolDefinitionService` already established as the right amount of registration-time
checking (Slice 29's own correction, applied consistently rather than re-litigated).
`PostCallAnalysisRunner` enqueues a `PENDING` delivery — never calls the webhook itself — right
after storing a result, keeping the actual network call off the already-synchronous call-teardown
path for the same reason evaluation itself is timeout-bounded there.

**Seventh slice: the read path, closing "post-call analysis" as a checklist item entirely.**
`PostCallAnalysisController` inherits `TenantContextInterceptor`'s existing entitlement enforcement
for free, the same way `DashboardController`'s tenant-scoped route already does — every method here
just takes `{tenantId}` as a path variable and trusts it, because the interceptor has already
resolved and validated it before the method runs. No new authorization model was written, and none
was needed.

**A read path surfaced a real semantic gap between two exception types this codebase already had, not
a new one to invent.** `PostCallAnalysisSchemaService.disable`/`configureWebhookDelivery` throw
`IllegalArgumentException` for "unknown schema," which `ApiExceptionHandler` maps to 400 — correct
for a mutation, since the caller sent a bad request. A *read* of an unknown or not-owned resource is
a 404, not a 400 — a genuinely different HTTP semantic for a genuinely different situation, not
inconsistency to paper over. The new read methods (`PostCallAnalysisSchemaService.require`,
`PostCallAnalysisResultQueryService.requireForTenant`) throw `jakarta.persistence.EntityNotFoundException`
instead, which `ApiExceptionHandler` already mapped to 404 — no controller advice changes were
needed, only choosing the exception type that already meant the right thing.

**Ownership checking for deliveries had nowhere to live at the repository layer, so it lives in the
service instead, explicitly.** `PostCallAnalysisDeliveryRepository` has no `tenant_id` column of its
own — a delivery's ownership is transitive, through the result it was generated from. Rather than
adding a denormalized tenant column purely to make one query simpler,
`PostCallAnalysisResultQueryService.deliveriesForResult` calls the already-tenant-scoped
`requireForTenant` first and only queries deliveries by the now-verified result id — the ownership
check happens once, explicitly, in the one place that needs it, not duplicated into the schema.

**No pagination**, matching every existing list endpoint in this codebase (`TenantPlatformController`,
`DashboardController` — none of them use `Pageable`/`Page<T>`, all return a full unpaged `List<T>`);
`PostCallAnalysisResultRepository.findByTenantId` returning everything is consistent with that, not
a gap specific to this endpoint, and not a decision this slice needed to revisit on its own.

Post-call analysis itself (schema, evaluation, listener, real provider, delivery, and the read path)
is now complete.

**AI QA has its first slice done in parallel: the rubric.** `QaRubric` is `PostCallAnalysisSchema`
read side by side and copied — tenant-owned, unique per `(tenant_id, name)`, a bounded JSON string
rather than a normalized child table, validated structurally before a row is ever written.
`RubricCriterion` carries its own `weight` (relative importance against a rubric's *other* criteria,
not required to sum to any total) and `maxScore` (that criterion's own scoring scale) — both
genuinely new concepts extraction's `AnalysisField` didn't need, validated at construction on the
record itself, the same "local invariant, enforced locally" split already drawn between
`AnalysisField` and `ExtractionSchemaValidator`.

**"By agent" sampling was checked against the real schema before being assumed possible, and it
isn't — named explicitly, not silently dropped.** `CallSession` carries its own doc comment stating
plainly that no call today records which `AgentVersion` ran it; `call_sessions` has no such column
either. Date-range and duration sampling remain genuinely buildable — `started_at`/`endedAt` are
always populated for a completed call — but the sampling policy itself, the scoring gateway, the
wiring into `CallCompleted`, storage, and a read path are all still ahead.

**AI QA's second slice: the scoring gateway, closing the "evidence linked to transcript offsets"
half of the checklist line before any storage or wiring exists to make it visible.**
`QaScoringGateway` copies `PostCallExtractionGateway`'s discipline wholesale — opt-in, one call,
hard timeout, fails safe — and adds exactly one new validation step neither existing gateway needed:
a score's evidence citation must resolve to a `TranscriptLine.sequenceNumber` that was actually sent
to the provider, or the whole criterion (score included) is discarded, not kept ungrounded.
Truncation is by whole line rather than by character count, specifically so a kept line's own
sequence number is always still a valid citation — a mid-line cut, the way `PostCallExtractionGateway`
truncates a transcript string, would have made "cite line 4" ambiguous the moment line 4 got cut in
half. `DisabledQaScoringPort` is the shipped default, same "nothing honest to fabricate" reasoning
already applied to `DisabledPostCallExtractionPort`.

**AI QA's third slice: the real provider, following post-call extraction's own build order —
gateway proven with a disabled default, then a real provider behind it.** `OpenAiQaScoringPort`
copies `OpenAiPostCallExtractionPort`'s request/response mechanics exactly, adapted for a rubric
prompt (each criterion's key, label, and own max score) and a numbered transcript so the model has
real line numbers to cite. The one structurally new piece: each criterion's reply is itself a
nested JSON object (`score`/`evidence`/`rationale`), not a flat string the way an extracted field's
value is — so a single malformed criterion reply is skipped without discarding the rest of the
response, the same per-entry resilience the gateway's own field-level validation already has one
layer up.

**AI QA's fourth slice: `CallCompleted` wiring and result storage, closing the gap post-call
extraction closed with `PostCallAnalysisRunner` — the same shape, called right alongside it.**
`QaRunner` loads a tenant's enabled rubrics first and returns immediately if there are none (most
tenants), never touching the transcript store or `QaScoringGateway`. When rubrics exist, it scores
each independently and stores one `QaResult` per rubric — one failing rubric is logged and does not
block another, the same discipline `PostCallAnalysisRunner` already established for its own risky
call.

**One genuinely new computation this slice needed that extraction's runner never did: an overall
score.** `PostCallAnalysisResult` stores raw field values with no derived summary — there's nothing
to summarize for typed fields. A rubric's whole point is producing one QA number for the call, so
`QaRunner` computes a weighted average across whichever criteria actually survived
`QaScoringGateway`'s validation, each first normalized to a 0–1 fraction of its own `maxScore` before
weighting — a criterion scored 5/5 and one scored 2/4 don't average as `(5+2)/2`; they average as
`((5/5)*weight + (2/4)*weight) / totalWeight`, so a criterion on a larger scale can't silently
dominate one on a smaller scale just because its raw numbers are bigger. `null`, not `0`, when no
criterion survived validation at all — there is nothing honest to average, and `0` would misreport
"scored zero" as indistinguishable from "nothing could be scored."

**AI QA's fifth slice: configurable sampling, closing the two dimensions that were genuinely
buildable and naming the one that still isn't.** `QaRubric` gained a nullable sampling policy
(`V20__qa_rubric_sampling.sql`), configured as its own step the same way a schema's webhook already
is — a rubric with nothing configured evaluates every call, exactly as before this slice.
`minDurationSeconds` and an effective window (`samplingEffectiveFrom`/`Until`) both fit the
real-time `CallCompleted` listener naturally, since `QaRunner` already has the call's duration and
"now" in hand at evaluation time. `sampleRatePercent` reconciles a real tension: the checklist asks
for percentage-based sampling, but `ShadowRunProperties` already argued against probabilistic
rollout in this codebase, for good reason — "why did this call take this path" needs a deterministic
answer, not a coin flip. The resolution is a deterministic hash bucket on the session id: a genuine
percentage sample across many calls, but the same call always lands on the same side of the
threshold, so a config diff still explains the outcome. "By agent" sampling remains what it always
was — genuinely impossible without a schema change neither this slice nor the ones before it made,
and it stays named as a real gap rather than quietly dropped from the checklist line.

**AI QA's sixth and final slice: the read path, closing AI QA entirely as a checklist item.**
`QaController` is `PostCallAnalysisController` copied down to the exact route convention —
`/api/v1/tenants/{tenantId}/qa/rubrics`, `.../rubrics/{name}`, `.../results[?sessionId=]`,
`.../results/{resultId}` — inheriting `TenantContextInterceptor`'s entitlement enforcement for
free, and reusing the same 404-not-400 read-vs-mutation exception distinction
`PostCallAnalysisController` settled two slices ago (`QaRubricService.require`/
`QaResultQueryService.requireForTenant` throw `EntityNotFoundException`, not the
`IllegalArgumentException` the write-path methods still correctly throw for a bad mutation). One
genuine difference, not an oversight: no deliveries sub-resource, since AI QA has no webhook
delivery concept to expose — mirroring a route that doesn't apply here would have been copying the
shape past the point it still fit.

With this, **AI QA is complete end to end**: rubric, evaluation gateway with evidence-linked
validation, a real LLM provider, `CallCompleted` wiring with a weighted overall score, configurable
sampling, and now a read path. Both of Stage 4's remaining items from the original plan doc —
post-call analysis and AI QA — are done. Only live call monitoring is left in the entire stage.

**Live call monitoring has its first slice done: transcript and sentiment, as a polling read
model.** Checked "the existing conversation event stream" against the actual code before building
on it, the same discipline that already caught the identical false premise for `CallCompleted` two
levels up: `ConversationEvent`/`ConversationEventType`/`ConversationEventDeduplicator` exist in
`com.holos.conversation`, but nothing anywhere constructs a `ConversationEvent` or calls the
deduplicator — the Stage-4-wide "vocabulary with no pipe behind it" pattern, now confirmed at turn
granularity too, not just call-completion.

Built the honest version instead of the aspirational one. `SentimentSignal` — already computed every
turn inside `OrchestrationPipeline.decide(...)` and then discarded, used only transiently to bias an
escalation decision — moved from `com.holos.orchestration` to `com.holos.domain` (avoiding a package
cycle: `CallSession` needed to hold it, and `orchestration` already depends on `domain`) and is now
captured onto `CallSession` unconditionally, every turn, before any branch in
`handleCustomerUtterance` can return. `LiveCallController`
(`/api/v1/tenants/{tenantId}/calls/{sessionId}/live`) reads it back alongside the live transcript
straight from the in-memory `CallSession` via `BankingVoiceAgentService.findSession` — the same
tenant-scoped, `EntityNotFoundException`-on-unowned-or-unknown shape `QaController`/
`PostCallAnalysisController` already established, reused rather than reinvented a third time.

**Polling, not push, and that is a named, deliberate scope boundary, not an oversight.** No
SSE/WebSocket-to-browser infrastructure exists anywhere in this codebase — the one existing
WebSocket endpoint, `/media-stream`, is a caller-facing audio/text transport (one connection, one
call leg), architecturally the wrong shape to repurpose for a supervisor watching a different call's
state from a separate connection. A client polls this endpoint for current state, the same shape
`DashboardController` already uses for the rest of the operator-facing read surface; true push is
real, separate future work.

**The configurable auto-action trigger is done, closing live call monitoring and, with it, all of
Stage 4.** `CallFlagReason` is its own vocabulary, not `EscalationReason` — every `EscalationReason`
value means "hand off to a human right now" and interrupts the call, while a flag is a durable
annotation for a supervisor to review later and never touches the call's own flow. `CallSession`
gained `flaggedForReview`/`flagReason`, set once and never cleared for the rest of the call even if
sentiment later recovers, since the point is a durable record worth attention, not a live "currently
distressed" indicator (`sentiment` already covers that).

**One real architectural decision this slice forced: where the new configuration service could live
without creating a cycle.** `CallFlagPolicyService` is called directly from
`BankingVoiceAgentService` (package `com.holos.service`), the same as `QaRunner`/
`PostCallAnalysisRunner` before it. But `com.holos.monitoring` — where `LiveCallView`/
`LiveCallController` already live — already depends on `com.holos.service` through
`LiveCallMonitoringService`. Putting the new service in `monitoring` too would have opened a
`service -> monitoring -> service` cycle, the exact shape of problem `SentimentSignal`'s own move to
`com.holos.domain` avoided one slice ago. Resolved the same way: `CallFlagPolicyService` (plus its
entity and repository) lives in a new top-level package, `com.holos.flagging`, mirroring how
`com.holos.qa` and `com.holos.postcall` already sit as feature packages `service` depends on
one-way, never back.

A tenant configures a minimum sentiment severity (`FRUSTRATED` or `DISTRESSED`; `NEUTRAL` is
rejected as a threshold, since nearly every call would flag) via `CallFlagPolicyService.configure`,
persisted one row per tenant (`call_flag_policy`, `V21__call_flag_policy.sql`) — a tenant with no
policy configured never flags a call, unchanged from before this existed, the same "absence means
off" precedent `QaRubric`'s sampling policy already established. `evaluate` runs once per turn, right
alongside `session.updateSentiment` in `handleCustomerUtterance`, comparing the session's current
sentiment against the configured threshold by ordinal (`SentimentSignal` is declared mild-to-severe).
`LiveCallView` now carries `flaggedForReview`/`flagReason` too, so the existing polling endpoint
surfaces the flag with no new route needed.

**With this, Stage 4 is complete end to end:** post-call analysis, AI QA, and live call monitoring —
every item the stage originally listed.

**Stage 5 has begun: the frontend scaffold for the React Flow graph editor.** Checked the item's own
premise before building on it, the same discipline applied throughout Stage 4: no React project
existed anywhere in the repo (the root `package.json` only bundles marketing motion scenes with
`esbuild` — no `@types/react`, no `tsconfig.json`, nothing), and no read/write API exists yet for
`agent_version.graph` (`AgentVersionService` has no controller in front of it). Both gaps are real,
not just unbuilt.

`console/` is a genuinely separate toolchain — Vite + React + TypeScript + `@xyflow/react` — from the
marketing site's `esbuild` bundle, on purpose: the two build entirely different things and gain
nothing from sharing a `package.json`. `vite.config.ts` builds a single fixed-name IIFE bundle
(`graph-editor.js`/`.css`) directly into `static/assets/`, matching the "one hand-authored HTML page,
one `<script>` tag" convention every other page on this site already follows, rather than letting
Vite generate its own `index.html` and starting a second convention. `graph-editor.html` reuses the
existing product shell chrome, and `GraphEditorController` (`/admin/graph-editor`) is gated by the
same `ADMIN`/`OPERATOR`/`AUDITOR` roles `SecurityConfig` already applies to the dashboard.

**One real bug caught by actually loading the page in a browser, not just running the build:** React
reads `process.env.NODE_ENV` directly, and Vite's library mode — unlike its default app mode — does
not define it, so the first build threw `process is not defined` the instant the bundle loaded (and
shipped React's much larger development-mode code paths in the meantime: 665KB before the fix, 328KB
after). Fixed with an explicit `define` in `vite.config.ts`. Caught only because this slice was
verified the same way every UI change in this codebase must be: started the app, loaded the page,
checked the browser console, not just a green `npm run build`.

The canvas itself is real and working — nodes render, "Add node" adds one, edges connect by
dragging — but it is honestly, visibly not wired to any agent's data: a banner says so directly on
the page. Wiring it to a real `agent_version.graph` read/write API is the next slice, not this one.

**The `agent_version.graph` read/write API is done.** `AgentController`
(`/api/v1/tenants/{tenantId}/agents/...`) is the tenant-scoped surface over `AgentVersionService` —
create an `AgentDefinition`, list/read it, create a new `AgentVersion` (`SINGLE_PROMPT` or
`CONVERSATION_FLOW`), list/read versions, and promote one forward through its lifecycle.

**"Write" means "author a new draft version," never "edit a version's graph in place" — and that
was already true before this slice, not a constraint it introduced.** `AgentVersion`'s
type/prompt/graph/tool-bindings fields have had no setters since Stage 2; a version is immutable
once created by design, so a create-and-promote API is the only shape the entity actually allows.
Checking that against the checklist's "reading/writing `agent_version.graph` directly" phrasing
mattered: it would have been easy to read "writing" as "PATCH a version's graph" and either build an
endpoint the entity can't honestly support or quietly weaken the entity's own immutability to make
one fit. Neither happened — the API matches what the domain already enforces.

**A rejected graph reaches a caller as an actionable 400, not a 500, without changing what gets
validated or when.** `FlowGraphValidator` already ran inside `AgentVersionService
.createConversationFlowVersion` before this slice; a malformed graph never reached the database
either way. What was missing was an HTTP-facing translation of that failure —
`ApiExceptionHandler.handleFlowGraphValidation` maps `FlowGraphValidationException` to 400 with the
validator's own message, so a builder UI can show a caller exactly which phase-ordering or unknown-
workflow-key problem it needs to fix.

**Promotion conflicts needed their own exception type, not a blanket handler.** An archived version,
or a promotion moving backward, is a real client-facing conflict (409), but `AgentVersion.promoteTo`
previously threw a plain `IllegalStateException` — and several other services (`QaRubricService`,
`PostCallAnalysisSchemaService`) throw that same type for genuine internal failures (a JSON payload
that fails to deserialize) that must stay a 500. Rather than reclassify all of those, `promoteTo` now
throws `AgentVersionPromotionException` (a subclass of `IllegalStateException`, so every existing
test asserting `isInstanceOf(IllegalStateException.class)` still passes unchanged), and only that
specific subclass maps to 409.

**The frontend scaffold is now wired to this API, closing out the graph editor checklist item.**
Create an agent, list an tenant's agents and their versions, load a `CONVERSATION_FLOW` version's
real graph onto the canvas, and save the canvas as a new draft — all through `AgentController`, with
`FlowGraphValidator`'s own rejection message shown inline when a graph is invalid rather than only
visible in a network tab.

**Two real bugs, both found only by actually loading the page and exercising the full round trip —
`npm run build` and the automated suite both stayed green through both of them.** First, a genuine
CSS bug: `.graph-editor-canvas` relied on `flex:1`/`height:100%` resolving against an ancestor's
definite height, which broke the moment the new agent/version panels sat above the canvas with no
fixed-height ancestor in the chain — XyFlow's own root container silently collapsed to `height:0`,
hiding every node and edge with no console error at all. Fixed with an explicit height on the canvas
wrapper instead of asking a percentage chain to resolve correctly. Second, a `ResizeObserver`
starvation quirk specific to the headless browser pane used to verify this slice — confirmed with a
standalone test (`new ResizeObserver(cb).observe(div)` on a plain, freshly created div never fired
`cb` at all, even after 3 seconds, until a screenshot action forced a real compositor frame) — not an
application bug, since XyFlow depends on `ResizeObserver` to mark a node "measured" before revealing
it, and a real browser fires that callback promptly. Documented here rather than silently coded
around, since a workaround for a testing-tool artifact has no business shipping in application code.

**Promoting a version from the canvas is now built too, closing the graph editor checklist item
entirely.** A "Promote to"/"Promoted by" control acts on the selected version directly — promoting
and editing are unrelated operations, the same "no in-place edit, only create-and-promote" shape
`AgentController` already established. `DRAFT` is excluded from the target dropdown client-side,
since a version is already created as `DRAFT` and offering it as a promotion target would only ever
produce a rejection. A disallowed transition — an archived version, or promoting backward — surfaces
`AgentVersionPromotionException`'s own message directly in the panel; verified end to end against a
real seeded version: DRAFT → STAGING → PRODUCTION succeeded, then PRODUCTION → STAGING came back
with exactly "Cannot promote version ... from PRODUCTION to STAGING — promotion only moves forward."

Node layout is still not persisted server-side, so a loaded graph is re-laid-out left to right every
time rather than remembering where an author actually dragged each node — `FlowGraph` itself carries
no position data, a real, named gap rather than an oversight.

Full suite: 558/558, all green (no backend tests changed this slice — frontend-only).

**The ClickHouse sink is built, closing the Stage 0 item deferred since the very start of this
rebuild.** `ClickHouseOutboxRelay` (`com.holos.events`) is structurally `KafkaOutboxRelay` applied
to a second, independent destination — same disabled-by-default discipline, same
`@Scheduled`/`@Transactional`-locked-batch shape — writing into `holos_analytics.call_events` over
ClickHouse's plain HTTP interface (`HttpClickHouseSinkClient`, `java.net.http.HttpClient`, no new
Maven dependency, the same "plain HTTP client over a vendor SDK" choice already made for
`HttpTwilioOutboundCallClient`/`CoreBankingHttpGateway`).

**A genuine, independent second cursor over `outbox_events`, not a shared one.** `status`/
`publishAttempts`/`publishedAt`/`failedAt` track delivery to the Kafka audit topic specifically;
reusing them for ClickHouse sync would mean one relay marking a row delivered could make it
invisible to the other relay's own polling query. A new nullable `clickhouse_synced_at` column
(`V22__outbox_clickhouse_sync.sql`) tracks ClickHouse sync independently — `null` means unsynced,
retried indefinitely on the next poll, with no attempt-count/dead-letter bookkeeping the way Kafka's
own `markFailed` has, since an analytics row that keeps failing has a different failure tolerance
than a lost audit record.

**Only call-lifecycle event types are synced, not every outbox row — checked against the schema
before wiring blindly, the same discipline applied throughout this rebuild.** `aggregateId` only
means "call id" for call-lifecycle types; an auth session id or a billing case id landing in
`call_events.call_id` would silently corrupt `call_summary_mv`'s per-call aggregation. Today that
allowlist is exactly one type: `CallCompleted` — the only call-lifecycle event that exists. Two real
gaps this inherits from the current event vocabulary, named rather than hidden: there is no
`CallStarted` counterpart, so `call_summary_mv`'s `min`/`max` per call currently coincide (both equal
the single completion timestamp) instead of spanning a real duration — though `CallCompleted`'s own
payload already carries `durationSeconds` directly, so the sink still has real analytical value.
And `call_events` is a plain `MergeTree`, not a `ReplacingMergeTree`: inserting to ClickHouse before
marking a row synced (the same order `KafkaOutboxRelay` uses for its own destination) favors a
duplicate over a lost event if this process crashes between the two — the safer failure mode, but a
downstream query that doesn't de-duplicate by `event_id` would over-count.

**Verified against a real ClickHouse instance, not just mocks — Docker was available in this
environment, so this slice used it.** Started `clickhouse` (`docker compose --profile analytics up
-d`) and `postgres` together, ran the app against both with the relay enabled
(`CLICKHOUSE_RELAY_ENABLED=true`), and seeded a real `outbox_events` row directly in Postgres:
within one scheduled poll it appeared in `holos_analytics.call_events` with every field correctly
mapped, and `call_summary_mv`'s aggregation queried back exactly as expected (`started_at` ==
`ended_at`, matching the named gap above). A second row of a different, non-call-scoped type
(`CardBlocked`) was confirmed to stay unsynced and never reach `call_events` — the allowlist filter
proven against real rows, not just a mocked repository call.

**One real bug found only by actually enabling the relay, not by the unit tests, which never
instantiate a disabled-by-default bean at all:** `@Scheduled(fixedDelayString = "...")` resolves its
placeholder as a raw string and only accepts plain milliseconds or ISO-8601 duration format
(`PT10S`) — not Spring Boot's relaxed config-binding shorthand (`10s`) that `Duration`-typed
`@ConfigurationProperties` fields accept elsewhere in this same file. `agent.clickhouse-relay
.fixed-delay`'s default was fixed to `PT10S`. The identical bug already existed in
`agent.outbox-relay.fixed-delay` (`5s`, used by the pre-existing `KafkaOutboxRelay`) — invisible
until now because that relay has apparently never been enabled in any test or real run either;
flagged as a separate follow-up rather than fixed here, since it belongs to a different feature this
slice didn't touch.

Full suite: 558/558 → 566/566, all green, matching exactly the 8 tests added.

**The call list and cost-per-call breakdown are built too, and both needed the same premise check
before writing any code.** `CallHistoryController`
(`/api/v1/tenants/{tenantId}/calls`/`.../calls/{sessionId}`/`.../calls/{sessionId}/usage`) reads
`call_sessions` in Postgres, not ClickHouse, despite the checklist's own "reads ClickHouse
`call_summary`" wording — checked against the real materialized view first (it's actually named
`call_summary_mv`, and it only aggregates a `min`/`max(occurred_at)` and an event count per call,
none of the caller/intent/escalation/verification detail a call list needs). `call_sessions` already
has all of that, durably: `DurableCallSessionPersistence.complete` upserts every call's row to
`status=COMPLETED` with `endedAt` set, so it — not the bounded 200-row in-memory deque, and not
`DashboardService`'s own 30-row-capped ops view — is the real, complete history. Genuinely paginated,
a first for this codebase's read controllers: `call_sessions` has no retention/purge job and grows
without bound, unlike QA results or post-call analysis rows.

**"Cost-per-call breakdown" is `.../usage`, not `.../cost` — checked before naming anything, not
after.** There is no price-per-`UsageComponent` rate anywhere in this codebase: no pricing table, no
rate config class, nothing to multiply a recorded quantity by. `usage_ledger`'s own javadoc calls it
"the local source of truth for billing," but that only means quantities are captured durably, not
that a currency figure exists to report. Building a "cost" endpoint would have meant either
fabricating a plausible-looking rate table or quietly relabeling quantities as dollars — both worse
than naming the real gap and returning what's actually true: real summed quantities per component
(STT minutes, LLM tokens, and so on), grouped and totaled from `usage_ledger` rows. Verified live
against a running server (not only the test suite): started two real calls, listed them back
paginated and newest-first, read one back by id, confirmed a 404 for both an unknown call id and
another tenant's call, and confirmed the usage endpoint returns an empty breakdown for a call with
no recorded usage yet rather than erroring.

Full suite: 558/558 → 566/566, all green, matching exactly the 8 tests added.

**The transcript viewer closes the third and final piece of this checklist line.**
`.../calls/{sessionId}/transcript` reads `call_transcript_entries` back out via the exact query
`QaRunner` already relies on (`CallTranscriptEntryRepository.findBySessionIdOrderBySequenceNumberAsc`)
— no new query needed, only a controller in front of one that already existed. One real wrinkle:
`call_transcript_entries` carries no `tenantId` column of its own — it's joined to `call_sessions`
only by the shared `session_id` string, not a formal foreign key — so tenant isolation here has to
come from somewhere else. `CallHistoryService.transcriptForCall` calls `requireCall` first
specifically so a transcript can only ever be reached through a session id this tenant is confirmed
to own, the same discipline the usage endpoint already established. Verified live against a running
server: real customer/agent turns, redacted, in the correct sequence order, with real timestamps;
confirmed 404 for another tenant's call.

Full suite: 566/566 → 568/568, all green, matching exactly the 2 tests added.

**QA drill-down is built, and it needed a genuine design decision before any code, not just a
premise check.** "Portfolio score" had no prior definition anywhere in this codebase — zero hits
beyond the checklist line itself, so it had to be defined, not re-derived: an average of every
`QaResult.overallScore` a tenant has (null-score results excluded from the average, the same "null,
not zero" discipline `QaRunner.computeOverallScore` already applies to one result — there's nothing
honest to average from a row that was never scored). Combined across every rubric a tenant has
rather than broken down per rubric — every `overallScore` is already normalized to the same 0–100
scale regardless of which rubric produced it, so the average stays numerically coherent even mixing
rubrics; a per-rubric breakdown is real, deferred work, not attempted here.

**The harder question: what does "flagged calls" even mean, given `com.holos.flagging` already
uses that exact word for something else entirely?** Checked before writing anything: `CallFlagPolicy`
flags a *live* call in real time from its sentiment, and — confirmed by reading
`CallSessionRecord.apply` line by line — that state is never copied into the persisted
`call_sessions` row at all; `call_sessions` has no `flagged_for_review` column, full stop. A call
flagged by live monitoring stops being queryable the instant the call ends and the in-memory
`CallSession` is discarded. Building "individual flagged calls" against *that* mechanism would have
meant either fabricating persistence nothing asked for, or quietly admitting the drill-down could
only ever show calls flagged in the last few minutes. Neither was necessary: AI QA's own durable
`qa_result` table already supports a genuinely different, genuinely persistent "flagged" — a
completed call whose stored score fell below a threshold — with zero new persistence. `threshold`
is a plain query parameter (default `70`), not new per-tenant config; the smallest thing that makes
the drill-down real without inventing a table nothing has asked for yet. The class javadoc on
`QaController` says explicitly that these are two unrelated concepts sharing one English word, so a
future reader doesn't confuse them the way the checklist line itself invites.

Verified live against a running server: portfolio and flagged-drill-down endpoints both return
correct, honest empty-state responses (`averageScore: null`, `flaggedCount: 0`, empty list) for a
tenant with no results, with the `threshold` query parameter correctly reflected back — the
substantive aggregation/sorting/tenant-scoping behavior is covered by real repository-backed tests,
not just this smoke check.

Full suite: 558/558 → 562/562, all green, matching exactly the 4 tests added.

**Stages 6 through 9 are substantially done — summarized here at a higher level than the entries
above, since the turn-by-turn detail already lives in each checklist item's own bullet (search this
file for `[x]`) and in `production-readiness-delta.md`'s Slice log; repeating it here would only be
duplication, not new information.**

**Stage 6 (Telephony depth) — batch calling done, SIP trunking now end-to-end live-verified
(2026-08-20), real STT/TTS and real carrier trunking still not built.** Batch calling shipped end
to end: `CampaignDispatcher` (a scheduled, transactional-batch relay-shaped dialer, the same
discipline `KafkaOutboxRelay`/`ClickHouseOutboxRelay` already established), `CampaignController`,
and `CampaignConversionResolver` mapping real Twilio call-status callbacks to a
`CampaignTargetOutcome`.

SIP trunking via LiveKit was **not** "genuinely unstarted" as this section previously (and, by the
time this was checked, incorrectly) claimed — that line had gone stale against real code already in
the repo (`LiveKitWebhookController`, `holos_media/livekit_agent.py`, the `infra/docker-compose.yml`
`telephony` profile) and was corrected only after being checked against the actual codebase rather
than trusted. What that earlier work had explicitly and honestly left undone was the one real open
question: Java has no LiveKit RTC client (LiveKit's Java SDK is control-plane only — rooms, tokens,
webhooks — never an audio-capable participant), so nothing bridged a LiveKit room's real audio to
this platform's own decision-making. That bridge is what this slice built and live-verified:

- `proto/media.proto` grew two new RPCs, `JoinLiveKitRoom`/`LeaveLiveKitRoom` — media-runtime
  becomes the room participant on Java's behalf (the only process with any RTC capability at all),
  but the "what to say" decision is still made entirely by Java: `holos_media/livekit_bridge.py`'s
  `RoomBridgeSession` runs the same mock STT/turn-detection loop `MediaRuntimeServicer` already uses
  for Twilio-sourced calls, and on every finished caller turn calls back into Java's own existing
  `POST /api/v1/ai/sessions/{sessionId}/turns` — Stage 7's chat channel's endpoint, reused exactly
  as-is, not a new decision surface. `LiveKitMediaBridgeClient` (Java) and `LiveKitBridgeManager`
  (Python, one dedicated background asyncio loop per media-runtime process) wire `JoinLiveKitRoom`
  into `LiveKitWebhookController`'s existing `participant_joined` handling and `LeaveLiveKitRoom`
  into a new `participant_left`/`room_finished` handler that also now calls
  `BankingVoiceAgentService.endSession` — the earlier slice created a session on join but never
  closed one on hangup at all.
- Machine-to-machine auth for media-runtime's callback into `/turns` reuses
  `ServiceApiKeyAuthenticationFilter`'s existing `ROLE_SERVICE` mechanism (the `X-Service-Api-Key`
  header, plumbed through `JoinLiveKitRoomRequest.service_api_key`) rather than inventing a second
  auth path — the same "reuse what exists" discipline the credential-provider work earlier in this
  document already established.

  **Four real bugs found only by live-running this against real LiveKit/gRPC/Spring processes, not
  by writing or unit-testing the code** — matching this stage's own established "two real bugs found
  only by running this" precedent from the original connectivity-proof slice:
  1. `MediaRuntimeRealtimeSessionClient` and the new `LiveKitMediaBridgeClient` both had a public
     constructor Spring could never actually autowire (missing `@Autowired` on a class with more
     than one constructor) — silent because no existing test ever built either bean through a real
     Spring container; every test constructed them directly. Fixed by adding the missing annotation
     to both; `MediaRuntimeRealtimeSessionClient`'s instance of this bug predates this slice
     entirely and had never been caught.
  2. `/voice/livekit/webhook` was never added to Spring Security's public-path allowlist (only
     Twilio/Exotel's inbound/status paths were) — the route 401'd outright with security enabled,
     the actual application default, before ever reaching `LiveKitWebhookController`'s own JWT
     verification.
  3. Even once allowlisted, LiveKit's own bare-JWT `Authorization` header collided with Spring
     Security's `httpBasic()` filter, which intercepts any `Authorization` header on the main filter
     chain regardless of that path's own `permitAll` rule and fails closed before authorization is
     evaluated. Fixed with a genuinely separate `SecurityFilterChain` scoped only to this path (the
     same pattern the existing SSO chain already uses for its own reason), using
     `AntPathRequestMatcher` rather than the plain-string `securityMatcher` overload — that overload
     resolves to an MVC-aware matcher requiring a `HandlerMappingIntrospector` bean, which does not
     exist when the app boots with `WebApplicationType.NONE`
     (`ProviderCredentialsValidatorBootTest`), a second real regression this fix itself introduced
     and then corrected before being called done.
  4. `RoomBridgeSession`'s `rtc.Room()` must be constructed on the bridge's own background asyncio
     loop thread, not on whichever gRPC `ThreadPoolExecutor` thread calls `JoinLiveKitRoom` —
     `rtc.Room.__init__` binds itself to the calling thread's current event loop, and a gRPC handler
     thread has none. Fixed by moving `session_factory(...)` construction inside the scheduled
     coroutine itself.

  **Live-verified end to end against real processes** (self-hosted `livekit-server`/`livekit-sip`
  via `docker compose --profile telephony`, the real `media-runtime` gRPC server, and the real Java
  app, no mocks): sent a real signed LiveKit `participant_joined` webhook, confirmed the media
  runtime genuinely joined the real LiveKit room as `holos-livekit-agent`; joined a second,
  synthetic-caller process into the same room and streamed real WebRTC audio frames; confirmed the
  bridge's mock STT/turn-detector correctly detected a finished turn and made a real authenticated
  HTTP call to Java's `/turns` endpoint; confirmed `GET .../memory` afterward showed a genuine
  recorded transcript exchange (`"customer: mock final transcript"` /
  `"agent: I can help with balances, cards, loans, branch information, and safe escalation to a
  banker."`) proving a real `BankingVoiceAgentService` orchestration decision, not a stub, drove the
  reply; then sent a `room_finished` webhook and confirmed the session was genuinely torn down
  (`GET .../memory` now 404) and the media runtime disconnected from the room.

  **What this does not yet prove, named honestly rather than silently implied**: real STT/TTS
  providers were still the mocks as of this live verification (see the market-routed real-provider
  entry immediately below, added afterward); a real SIP carrier trunk (no carrier account exists in
  this environment — `livekit-sip` binding cleanly and resolving a real external IP via STUN,
  already proven in the original slice, remains the honest limit of what's verifiable here); and
  real per-tenant call routing for a LiveKit-originated call — unlike Twilio/Exotel's
  `InboundCallRoutingService` (dialed-number → tenant), `LiveKitWebhookController` still starts
  every session under `CallSession.DEFAULT_TENANT_ID` unconditionally, which is why the live
  verification above ran with `agent.security.enabled=false`: with security enabled,
  `TenantAccessResolver` correctly refuses a bare `ROLE_SERVICE` principal's request against the
  default tenant ("This principal is not entitled to the requested tenant") once real per-tenant
  LiveKit routing exists to resolve a real tenant for it. Genuinely deferred, real, and named here
  rather than worked around by weakening tenant entitlement for the service credential.

  **Real, market-routed STT/TTS providers (2026-08-20) — closes the "still the mocks" gap named
  just above.** Researched which vendor to use where before writing any code: Sarvam AI (Saaras
  STT/Bulbul TTS) is purpose-built for Indian languages and Indian-accented English and outperforms
  Deepgram/Gemini/GPT-4o on Indian-language benchmarks; Deepgram is fastest (200-300ms
  time-to-first-byte) and tuned for standard English STT; ElevenLabs remains the standing benchmark
  for natural English TTS, with one source noting its Hindi output sounds noticeably more robotic
  since its models are primarily English-trained. `MarketSttTtsProviderSelector` (new, shared by
  both `MediaRuntimeRealtimeSessionClient`'s `StreamAudio` path and `LiveKitMediaBridgeClient`'s
  room-bridge path) resolves `MarketProfile.INDIA` → Sarvam for both STT and TTS,
  `MarketProfile.GLOBAL` → Deepgram (STT) + ElevenLabs (TTS) — the same market-routing shape
  `MarketRoutedSmsProviderPort` already established for SMS, now extended to voice.

  Confirmed each vendor's real REST API shape directly against their own docs before writing any
  client (Sarvam STT `POST /speech-to-text` multipart, Sarvam TTS `POST /text-to-speech` JSON with a
  base64-WAV response, Deepgram `POST /v1/listen` with `Authorization: Token`, ElevenLabs
  `POST /v1/text-to-speech/{voice_id}?output_format=pcm_16000` returning raw PCM directly) rather
  than guessing at any of them. Deliberately REST (whole-utterance), not each vendor's own streaming
  WebSocket API: `SttProvider.poll_final`/`poll_partial` are non-blocking by contract, so a real
  provider accumulates fed frames and calls the real API once enough audio has built up (a
  configurable frame-count threshold, the same "fires once, resets after" shape `MockSttProvider`
  established except a real provider resets after each final rather than firing only once ever, per
  `SttProvider`'s own docstring on what a real provider "will need to" do) — a deliberate
  simplification chosen because the exact streaming-WebSocket message shape for each of the three
  vendors could not be confirmed against a live source, and no real account exists in this
  environment to verify one against; building any of them would have repeated exactly the
  fabrication risk `ExotelSmsClient`'s own javadoc already refuses to take for DLT fields. Deepgram's
  own documented shape for headerless raw-PCM upload (the exact Content-Type/query-parameter
  combination) also could not be confirmed, so both Sarvam and Deepgram STT wrap buffered PCM16 in a
  real WAV container first (`Content-Type: audio/wav`, confirmed working from Deepgram's own docs
  example) rather than guessing at the unconfirmed alternative.

  A real network-calling provider blocking the shared LiveKit-bridge event loop (used by *every*
  room being bridged at once, not just one) is a real hazard `RoomBridgeSession` did not have when
  every provider was the instant, local mock — `_on_frame`/TTS synthesis now run via
  `asyncio.to_thread` unconditionally so this never regresses if a provider gets swapped later.
  Provider credentials (API keys, default voice/speaker/model ids) are read from `media-runtime`'s
  own process environment, never passed over gRPC — the same choice already made for
  `LIVEKIT_API_KEY`/`LIVEKIT_API_SECRET`; Java only ever says *which* provider a session uses (the
  existing `ProviderBinding.provider` string, now genuinely used instead of hardcoded to `"mock"`),
  never the credential itself.

  Not live-verified against real Sarvam/Deepgram/ElevenLabs accounts in this slice (no test
  credentials available, the same honest limit already named for Plivo/Kaleyra) — proven instead the
  same way every other HTTP client in this codebase is: 33 new tests against a mocked HTTP transport
  covering the real request shape (headers, body fields, multipart field names) and response
  parsing for all four provider clients, plus the WAV-framing helper and the provider-selection
  factory. 830 Java tests / 53 Python tests pass, including the full existing suite.

**Stage 7 (Channels) — done.** Chat (`AiOrchestratorController`'s existing channel literal changed
from a placeholder to `"CHAT"`, `BankingVoiceAgentService` routes chat-channel sessions around the
realtime-voice-infra calls that make no sense for text), SMS (Exotel for India, Twilio for Global,
routed by `TenantMarketProfile`, the same market-routing shape the rest of this stage reuses), and
WhatsApp (Gupshup for India, Twilio's WhatsApp Business API for Global) all shipped as real,
disabled-by-default provider integrations with real vendor API contracts, not mocks pretending to be
adapters.

**Stage 8 (Integrations + public surface) — done, all four items.** OpenAPI spec (springdoc,
zero hand-written annotations) plus generated Node/Python SDKs; the generic Make/n8n/GoHighLevel
webhook mechanism (HMAC-signed deliveries, a new outbox-relay consumer with its own independent
sync cursor); CRM sync across all four named vendors (Zoho + LeadSquared for India, HubSpot +
Salesforce for Global), each against a real, researched vendor API contract; and self-serve signup +
API key issuance + Razorpay billing wired to the Stage 0 metering ledger — deliberately never
inventing a per-unit price to multiply usage quantities by, since no such rate exists anywhere in
this codebase and fabricating one would have been dishonest, not merely incomplete.

**Stage 9 (Enterprise) — all four items closed, three by code and one deliberately not.** SSO
(SAML2/OIDC) makes this app a real relying party against a tenant's own IdP, not just the
pre-existing OAuth2 resource-server bearer-token path. RBAC enforcement closed two real gaps this
same plan had already named honestly: no tenant-scoped role assignment store existed, and the JWT
bearer path that was supposed to carry `TENANT_ADMIN`/`AGENT_DESIGNER` claims never actually
produced a `ROLE_*` authority at all, so it could never have worked regardless of what a real IdP
asserted — both fixed for real, verified against a real signed JWT and a real JWKS endpoint. On-prem
packaging (`infra/on-prem/`) is a third, genuinely distinct deployment path — no cloud, no
Kubernetes — that found and fixed a real, previously-undiscovered production bug live: the outbox
relay's own default scheduling interval was invalid Spring syntax and would have crashed on boot the
moment anyone actually enabled it with default settings, undiscovered until this was the first time
in the whole rebuild anyone had. The fourth item, DPDP DPA + CERT-In VAPT, stays unchecked
deliberately — see `docs/dpdp-cert-in-readiness.md` for the engineering self-assessment that *is*
done, including one critical, previously-fabricated finding (`CallSessionRecord.apply()`
hardcoding consent-captured to `true` on every call) that should be fixed before either instrument
is pursued for real.

## 13. What's actually left

Everything below is a real, checked gap — not a guess — cross-referenced against every remaining
`- [ ]` line in this document as of this writing:

- **Stage 1**: routing real Exotel traffic through the shadow-run mechanism and a per-tenant live
  migration off the current in-process audio path. Both need a real, reachable deployment of
  `media-runtime/` outside this repository — not blocked on any more code existing here.
- **Stage 2**: done except the promotion REST endpoint (belongs with Stage 8's public API) and any
  UI/API to set a version's traffic percentage from outside a direct service call (2026-08-20; see
  §12's Stage 2 fourth-slice entry for the full account) — A/B routing between two `PRODUCTION`
  versions and evaluation-harness coverage of the graph-interpreter path are both built and tested now.
- **Stage 3**: every originally-scoped item is done (2026-08-20) — real OpenAI embeddings behind
  `EmbeddingPort`, diffing + scheduled re-sync, a real KB-grounded LLM-fallback answer path for
  `GENERAL_SUPPORT`, and (2026-08-20) `KnowledgeBaseController`, the REST API surface a tenant needs
  to actually reach any of this (see §12's Stage 3 entry for the full account, including why
  Sarvam/BGE-M3 were not the embedding provider after all, and the "LLM-fallback path" turning out
  not to exist at all before this).
- **Stage 4**: done in full except one dimension of AI QA sampling. The blocker named here as of
  2026-08-19 — `CallSession`/`call_sessions` recording nothing about which `AgentVersion` ran a
  call — was itself closed on 2026-08-20 by Stage 2's A/B-routing slice (`agent_version_id` is now
  persisted). What remains is that `QaRunner` still has no sampling dimension that reads it — the
  data exists now, but nothing samples by it yet.
- **Stage 6**: SIP trunking via LiveKit — the Java↔media-runtime audio bridge is now built and
  live-verified end to end (2026-08-20; see §12's Stage 6 entry for the full account), and real
  market-routed STT/TTS providers (Sarvam for India, Deepgram/ElevenLabs for Global) are wired in
  behind the same `ProviderBinding.provider` mechanism, tested against a mocked HTTP transport (no
  real vendor accounts exist in this environment to live-verify against). What remains: a real SIP
  carrier trunk (no carrier account exists in this environment), and real per-tenant call routing
  for a LiveKit-originated call (every session still starts under `CallSession.DEFAULT_TENANT_ID`,
  unlike Twilio/Exotel's `InboundCallRoutingService`).
- **Stage 9**: the DPDP DPA and CERT-In empanelled VAPT themselves — external instruments, not
  something more code in this repository can produce. `docs/dpdp-cert-in-readiness.md`'s own
  priority list is the recommended next engineering step before either is pursued, starting with the
  fabricated-consent-capture fix.
- **Local/on-prem deployment**: `SMS_PROVIDER=market-routed` is fully wired and live-verified
  (Twilio credentials configured; boot succeeds, `MarketRoutedSmsProviderPort` active), but stays on
  `mock` because `agent.voice.exotel.sms-sender-id` is blank — `ProviderCredentialsValidator`
  correctly refuses to boot with it set otherwise. This is a real external registration gap, not a
  code gap: India's DLT (Distributed Ledger Technology) regime requires, before `EXOTEL_SMS_SENDER_ID`
  / `EXOTEL_SMS_DLT_ENTITY_ID` / `EXOTEL_SMS_DLT_TEMPLATE_ID` can hold real values —
  1. Register as a Principal Entity on a DLT platform (Jio TrueConnect, Airtel IQ, Vodafone Idea
     DLT, or Tanla/Vilpower — Exotel's dashboard under Settings → DLT Registration names which one
     it partners with) using GST certificate, company PAN, a signatory's Aadhaar/PAN, and a company
     letterhead/authorization document. One-time, entity-level.
  2. Register a 6-character alphanumeric Sender ID (e.g. `HOLOSX`) under that entity → becomes
     `EXOTEL_SMS_SENDER_ID`.
  3. Register each distinct SMS template (exact static text plus `{#var#}` placeholders) for
     operator/DLT-platform approval → each approved template's id becomes
     `EXOTEL_SMS_DLT_TEMPLATE_ID`.
  4. Link the DLT platform's issued numeric PE (entity) id in Exotel's dashboard → becomes
     `EXOTEL_SMS_DLT_ENTITY_ID`.

     Once approved (days to a couple of weeks depending on the DLT operator), the three values
     appear in Exotel's dashboard under SMS → Sender IDs / DLT Templates.
- **Local/on-prem deployment**: `WHATSAPP_PROVIDER=market-routed` is unconfigured — `GUPSHUP_API_KEY`,
  `GUPSHUP_SOURCE_NUMBER`, `GUPSHUP_APP_NAME` (India, via `MarketRoutedWhatsAppProviderPort`) and
  `TWILIO_WHATSAPP_FROM_NUMBER` (Global — reuses the Twilio account creds already configured) are all
  still blank, so this stays on `mock` too. Two distinct gaps once those creds exist:
  1. **Credentials gap** (external, same shape as Exotel SMS above): Gupshup requires its own
     account signup as an official WhatsApp Business Solution Provider (BSP) onboarding, which
     issues `GUPSHUP_API_KEY`/`GUPSHUP_APP_NAME`; `GUPSHUP_SOURCE_NUMBER` is the WhatsApp Business
     number registered through that same Gupshup onboarding flow.
  2. **Code gap, real regardless of credentials**: only free-text sends are implemented today. Meta
     requires a pre-approved message template for any WhatsApp message sent outside the 24-hour
     customer-service window (the window opens only after the customer messages first); sending a
     template message is not built, so messages initiated by Holos outside that window will fail at
     the provider even once real Gupshup/Twilio credentials are configured.
- **CRM sync**: all four vendor clients (`ZohoCrmClient`, `LeadSquaredCrmClient`, `HubSpotCrmClient`,
  `SalesforceCrmClient`) are code-complete; connecting a tenant is a runtime API call
  (`PUT /api/v1/tenants/{tenantId}/crm/connection`), not env-var wiring. **LeadSquared chosen as the
  first to actually onboard** (2026-08-19 decision — Indian BFSI is Holos's near-term market, and
  LeadSquared is the dominant CRM there with lighter integration friction than HubSpot's
  phone-uniqueness prerequisite or Salesforce's custom External ID field). Needs a real LeadSquared
  access key + secret key + API domain from the tenant's own account to connect. Known real gap in
  `LeadSquaredCrmClient`: only lead upsert is implemented — activity logging is deferred because
  LeadSquared's combined "Create Lead and Activity" endpoint contract could not be confirmed against
  a live source, and fabricating a plausible-looking request shape risked silently sending malformed
  requests to a real account.
- **Tenant-level provider credentials**: closes the "every tenant currently rides on your own
  Twilio/Exotel/OpenAI keys" gap named above -- for one slice, not all three. `PUT
  /api/v1/tenants/{tenantId}/telephony-credentials/{TWILIO|EXOTEL}`
  (`TenantTelephonyCredentialController`) lets a tenant bring their own Twilio and/or Exotel
  account, encrypted at rest (`EncryptedCredentialConverter`, AES-256-GCM, fails closed if
  `PROVIDER_CREDENTIAL_ENCRYPTION_KEY` is unset -- deliberately not the same silent-plaintext-
  fallback `RedactedTextEncryptionConverter` accepts for transcripts, since a real vendor API
  secret is a materially worse thing to leak). Wired into SMS sending only (`TwilioSmsClient`,
  `ExotelSmsClient`, both via `TenantTelephonyCredentialResolver`, falling back to the platform
  default when a tenant hasn't connected their own) -- live-verified against the real database:
  a tenant's own credentials are genuinely encrypted at rest, decrypt correctly on read, and are
  never echoed back in plaintext (masked in every response, same discipline `CrmConnectionResponse`
  already established).

  Deliberately **not** wired in this slice, named honestly rather than silently left broken:
  1. **OpenAI Realtime** (live-call voice) -- architecturally different from a REST-client credential
     swap (a per-session WebSocket connection, `OpenAiRealtimeSessionClient`), not a small extension
     of this pattern.
  2. **Exotel phone-number provisioning** (`HttpExotelPhoneNumberClient`/`NumberProvisioningService`)
     -- the `ExotelPhoneNumberClient` interface itself has no `tenantId`/credential parameter today;
     wiring this in means a breaking interface change, not just a new call site.
  3. **Inbound webhook signature validation** (`VoiceCallController.validateTwilioIfConfigured`/
     `validateExotelIfConfigured`) -- runs *before* the dialed number resolves which tenant owns the
     call, so there is no tenant to look up a credential for yet at that point in the request.
  4. **Outbound demo calls, WhatsApp (`TwilioWhatsAppClient`), and campaign dispatch
     (`CampaignDispatcher`)** -- all three already carry a `tenantId` at their call site and could
     follow this exact same resolver pattern; simply not done yet.

  **Twilio Subaccounts — the "zero setup burden" alternative, added for Twilio only.**
  `POST /api/v1/tenants/{tenantId}/telephony-credentials/TWILIO/subaccount`
  (`TenantTelephonyCredentialService.provisionTwilioSubaccount`) creates a real Twilio Subaccount
  under the platform's own master account (`HttpTwilioSubaccountClient`, authenticated with the
  platform-level `agent.voice.twilio.account-sid`/`auth-token`, never a tenant's own) and connects
  it automatically -- the tenant does nothing. Persisted with
  `credentialSource=PLATFORM_MANAGED_SUBACCOUNT`, distinct from the tenant-typed-in
  `TENANT_PROVIDED` rows `connect` creates.

  **Strictly enforced pay-as-you-go, live-verified**: `TwilioSmsClient.send` unconditionally
  records a `UsageEvent` (`UsageComponent.TELEPHONY`, 1 unit, `"sms"`) via the existing
  `UsageRecorder` for every successful send against a `PLATFORM_MANAGED_SUBACCOUNT` credential --
  not optional, not behind a config flag, baked into the one send path itself. `TENANT_PROVIDED`
  and `PLATFORM_SHARED_DEFAULT` sends are never metered here (the tenant already pays Twilio
  directly for the former; the latter predates and is out of scope of this metering). A failed
  send is never metered either -- only what actually happened.

  Live-verified against the real Twilio API, not just mocks: created a genuine, active Twilio
  Subaccount under the platform's real master account, confirmed via a direct `GET` to Twilio's
  own Accounts API that it exists (`status: active`, correct `owner_account_sid`), and confirmed
  the auth token stored in Postgres (`enc:v1:...`, genuinely encrypted) decrypts to exactly the
  same value Twilio's API reports.

  **What "strictly enforce" does *not* yet mean, named honestly**: this is mandatory metering, not
  real-time balance/credit-limit enforcement -- there is no wallet or prepaid-balance concept
  anywhere in this codebase today, so nothing currently blocks a send once some spend threshold is
  reached. Building that is separate, larger billing infrastructure, not a small extension of this
  slice.

  **Also not built**: phone-number provisioning for a Twilio Subaccount (`HttpTwilioSubaccountClient`
  creates the account only; the tenant still has no number to send from until one is provisioned
  separately -- `NumberProvisioningService` today only provisions Exotel numbers), and Exotel's own
  subaccount/reseller equivalent was not investigated -- unconfirmed whether Exotel even offers a
  comparable self-serve API the way Twilio does.

  **India's real "zero burden" equivalent, since Exotel has no subaccount API.** Confirmed by
  checking `developer.exotel.com` directly: no public API exists to create a separate billable
  Exotel account the way Twilio's `POST /Accounts.json` does -- Exotel's own "Users" API only adds
  team members to one existing account. Building `HttpExotelSubaccountClient` against a
  nonexistent endpoint would have been exactly the "fabricating a plausible-looking shape" risk
  `ExotelSmsClient`'s own javadoc already refuses to take for DLT fields. More fundamentally, even
  a real subaccount API wouldn't remove the actual India burden: TRAI's DLT sender-id/template
  registration is legally tied to the *tenant's own brand*, not to which Exotel account technically
  routes the API call -- no account-provisioning trick makes a bank's OTPs legally sendable under
  "HOLOS" instead of their own name.

  So `TenantDltRegistrationService` + `TenantDltRegistrationController`
  (`/api/v1/tenants/{tenantId}/dlt-registration`) is a guided, status-tracked wizard instead --
  mirroring `AgentVersionStatus`'s own forward-only promotion discipline
  (`DltRegistrationStatus`: `ENTITY_SUBMITTED → ENTITY_APPROVED → SENDER_ID_SUBMITTED →
  SENDER_ID_APPROVED → TEMPLATE_SUBMITTED → TEMPLATE_APPROVED → ACTIVE`). Holos records the
  tenant's KYC and their real DLT platform's real approvals as the tenant reports them back
  (nothing here is submitted to a DLT platform automatically or fabricated); each response carries
  `nextStepGuidance` naming the one concrete external action to take next. Once every step is
  genuinely approved, `activate` wires the tenant's own sender id/entity/template ids into a real
  `TenantTelephonyCredential` -- against the tenant's own Exotel account if they supply one
  (`TENANT_PROVIDED`), or against the platform's shared Exotel account if they don't
  (`connectPlatformManagedExotel`, tagged `PLATFORM_MANAGED_SUBACCOUNT` -- the same enum value a
  real Twilio Subaccount gets, extended to cover this second real case: Holos pays Exotel for the
  underlying account either way, so `ExotelSmsClient.send` now meters every send against it back
  to the tenant unconditionally, exactly like the Twilio path). This is the honest "zero
  infrastructure burden, real paperwork burden" version of zero-burden onboarding for India: no
  Exotel account setup required, but the DLT registration itself is real, external, and cannot be
  skipped or faked.

  Live-verified against the real running app and real Postgres, not just mocks: ran a full
  registration through every step for a real tenant, confirmed `nextStepGuidance` text at each
  stage, confirmed `activate` produced a real `tenant_telephony_credential` row with
  `credential_source=PLATFORM_MANAGED_SUBACCOUNT`, the platform's own Exotel `account_sid`, the
  tenant's own tracked sender id/entity id/template id, and a genuinely encrypted `auth_token`.
  Did not attempt a real SMS send through it -- that would mean placing a live Exotel API call
  using fabricated-for-this-test DLT identifiers against a real account, which is a different and
  worse thing than testing the wiring; the send-path metering itself is proven by
  `ExotelSmsClientTest`'s real local-HTTP-server tests instead.

  **Plivo credentials and subaccount auto-provisioning (voice provider #2, storage-only).**
  Researched against Twilio, Exotel, and Kaleyra as India/global telephony alternatives (2026-08-20
  decision): Plivo confirmed to have a real bidirectional Audio Streaming API
  (`plivo.com/docs/voice-agents/audio-streaming/overview`, exact XML confirmed via direct fetch of
  `plivo.com/docs/voice/xml/audio-streaming`) and the *same* dynamic per-call
  `<Response>`/webhook-Answer-URL architecture Twilio and Exotel already use (confirmed via
  `plivo.com/docs/voice/quickstart/quickstart`) -- unlike Kaleyra, whose voice product is a static
  pre-built Flow Builder with no real-time audio streaming or WebSocket access (confirmed via direct
  fetch of `developers.kaleyra.io/docs/voice-api`, listed there under "Notable Absences"), and is
  therefore not architecturally compatible with `BankMediaStreamHandler`'s per-call model at all.
  Plivo is also meaningfully cheaper for Indian traffic (₹0.38/min confirmed on Plivo's own India
  pricing page vs Twilio's ₹4.1-5.8/min) and ~15-20% cheaper than Twilio for US/international voice.

  `TelephonyCredentialProvider.PLIVO` added; BYOC connect (`PUT
  /api/v1/tenants/{tenantId}/telephony-credentials/PLIVO`) works immediately since `connect` was
  already generic across providers. `POST
  /api/v1/tenants/{tenantId}/telephony-credentials/PLIVO/subaccount`
  (`TenantTelephonyCredentialService.provisionPlivoSubaccount`, `HttpPlivoSubaccountClient`) mirrors
  the Twilio Subaccount path exactly: real `POST /v1/Account/{auth_id}/Subaccount/` against Plivo's
  own confirmed API (`plivo.com/docs/account/api/subaccount/create-a-subaccount`), HTTP Basic Auth
  with the platform's own master `auth_id`/`auth_token` (`agent.voice.plivo.*`), tagged
  `PLATFORM_MANAGED_SUBACCOUNT`.

  **Deliberately not built, named honestly rather than silently left broken**: live Plivo call
  handling -- inbound webhook routing, `<Stream>` XML response, `BankMediaStreamHandler` support for
  a `VoiceProvider.PLIVO` case, and audio codec reconciliation (Plivo's confirmed default stream
  format is linear PCM16 @ 8kHz, `audio/x-l16;rate=8000`, different from this codebase's current
  `g711_ulaw` OpenAI Realtime configuration). Two of the three pieces this would need were not
  found and were not fabricated: Plivo's inbound-webhook signature validation scheme, and its
  WebSocket media-event JSON message schema. Building either from a plausible guess would repeat
  exactly the risk this codebase's own `ExotelSmsClient`/`TenantDltRegistrationService` javadoc
  already refuses to take for DLT fields and DLT platform APIs. `resolver.plivoFor()` /
  `ResolvedPlivoCredentials` were also not added in this slice for the same reason `TwilioSmsClient`
  exists before a resolver method is added for it elsewhere: there is no live Plivo call/SMS client
  yet to consume one.

  **Kaleyra added as a second India SMS/DLT provider, alongside Exotel, per explicit instruction
  ("Keep Kaleyra for SMS/DLT with exotel") -- not a replacement.** `TelephonyCredentialProvider.KALEYRA`
  added; `KaleyraSmsClient` (`com.holos.provider.sms`) mirrors `ExotelSmsClient` exactly: real
  `POST /v1/{sid}/sms/json`, header `api-key`, JSON body `{from, body, sms:[{to, body}], entity_id,
  template_id}` sent only when both DLT fields are configured -- confirmed against Kaleyra's own
  docs (`developers.kaleyra.io`). `TenantTelephonyCredentialService.connectPlatformManagedKaleyra`
  mirrors `connectPlatformManagedExotel` (platform's own shared Kaleyra account,
  `agent.voice.kaleyra.*`, tenant's own DLT-approved sender id/entity/template, tagged
  `PLATFORM_MANAGED_SUBACCOUNT`, metered identically). `TenantDltRegistrationService.activate` grew
  a provider-choice overload (`activate(tenantId, provider, ...)`, `EXOTEL` still the default when
  omitted, fully backward compatible) so the same guided DLT wizard can activate a tenant's approved
  registration against either vendor -- DLT sender-id/entity/template registration is a TRAI
  requirement tied to the tenant's brand, not to a specific vendor account, so nothing about the
  wizard itself needed to change per vendor.

  `MarketRoutedSmsProviderPort` no longer hardcodes India→Exotel: it now checks
  `TenantTelephonyCredentialResolver.hasKaleyraConnected(tenantId)` and routes to `KaleyraSmsClient`
  only when a tenant actually has one connected, falling back to `ExotelSmsClient` otherwise --
  additive, not a default change; every tenant who has never touched Kaleyra keeps going through
  Exotel exactly as before this change.

  **Field-mapping note, same "generic columns, vendor-specific meaning" pattern
  `TenantTelephonyCredential`'s own javadoc already establishes**: Kaleyra has one secret (its
  `api-key`), not Exotel's separate api-key/api-token pair, so it maps to the entity's `authToken`
  column (the encrypted secret slot), leaving `apiKey` unused for Kaleyra rows.

  Not live-verified against a real Plivo or Kaleyra account in this slice (no test credentials
  available) -- proven instead the same way the rest of this codebase's HTTP clients are. Every new
  wire-contract claim (Plivo Subaccount request/response shape, Kaleyra SMS request shape, DLT field
  names) is tested against a real local `com.sun.net.httpserver.HttpServer`, not a mock of Java's
  own `HttpClient`, so the tests exercise real HTTP serialization/parsing rather than a
  reimplementation of the assertion. 850/850 tests pass, including the full existing suite.

Everything else this document originally scoped — Stage 0 in full, Stage 4 (minus the one named
exception), and all of Stages 5 through 9's own checklist items (minus the DPA/VAPT instruments
themselves) — is done, verified live where a live verification was possible, and merged or in an
open PR.

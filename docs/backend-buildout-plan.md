# Backend Buildout Plan — Concrete Execution

The execution companion to [holos-rebuild-plan.md](holos-rebuild-plan.md) (strategy, capability
inventory, stage overview — confirmed). This document is the concrete version: repo layout, domain
schemas, the gRPC contract between the two runtimes, the India/Global provider matrix, and a
task-level checklist per stage.

Nothing here has been built yet. This is still a plan, not a diff — but every item below is meant to
convert directly into a ticket.

---

## 1. Repo layout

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
│   └── media.proto             (NEW — the Java↔Python contract, §3)
├── web/                        (existing frontend assets — becomes the console, Stage 5)
└── docs/
```

**One cheap cleanup, not blocking anything:** the root Java package is `com.bankvoiceagent`, a name
from before the platform generalised past banking. Worth a mechanical rename to `com.holos` early in
Stage 0 while the codebase is still small enough for an IDE refactor to be a same-day task — it only
gets more expensive later. Not required; flagging it because Stage 0 is the cheapest possible time to
do it.

---

## 2. The India/Global provider matrix

This is the concrete answer to "best tech for both markets": every external capability sits behind a
port (already the house pattern — see `UtilityCustomerClient`'s three adapters). A new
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

## 3. Stage 1 boundary: what crosses the Java↔Python line, and what never does

This is the single most important design decision in the split, so it is stated as a rule, not left
implicit: **Python converts audio to text and text to audio. It never decides anything.** The LLM
call, the tool-authorization gate, and the workflow phase transition all stay in Java, exactly where
they are today. Python does not call an LLM and does not invoke a tool.

This matters because it is what keeps the rewrite from quietly weakening the one property the whole
platform is built around — that a model can propose but never authorise. If conversation logic lived
in the media runtime, that guarantee would depend on Python code instead of the `ToolAuthorizationService`
gate, and the rewrite would have spent its safety margin on a language migration. Keeping the
boundary at audio↔text keeps the guarantee exactly where it is.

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

## 4. Stage 2 domain model — agent as data

The load-bearing schema. Everything from Stage 5's builder UI to A/B testing reads and writes this.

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
convention" philosophy as `ToolAuthorizationService`, applied to graph loading instead of tool
calls. A malformed graph fails to save, not fails at call time.

Existing `LifecycleWorkflow` implementations (`MeterReadingSubmissionWorkflow`, `BillEnquiryWorkflow`,
etc.) become the **built-in node types** a tenant's graph can reference — they do not get rewritten,
they get registered as options in the node palette.

---

## 5. Public API — surface sketch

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

## 6. Stage-by-stage task checklist

### Stage 0 — Foundations (4–5 wk)

- [ ] `com.bankvoiceagent` → `com.holos` package rename (mechanical, do it now or never cheaply)
- [ ] `UsageEvent` domain: tenant, call, component enum (`VOICE_INFRA`, `TELEPHONY`, `STT`, `TTS`,
      `LLM`, `KNOWLEDGE_BASE`, `ADDON`), quantity, unit, timestamp — append-only ledger table
- [ ] `MeteringPort` interface + `OpenMeterClient` adapter + mock, wired to emit from the existing
      conversation-event outbox rather than a new hook
- [ ] ClickHouse stood up; `call_events` sink from the outbox; `call_summary` materialized view
      (duration, cost breakdown, outcome) — this is what the Stage 5 console reads
- [ ] `TenantMarketProfile` domain (§2) — extends the `TenantPolicyProvider` field-fallback pattern
- [ ] Provider port interfaces for everything in §2's table, each `@ConditionalOnProperty`
      disabled-by-default with a mock: `SttProviderPort`, `TtsProviderPort`, `SmsProviderPort`,
      `WhatsAppProviderPort`, `PaymentPort`
- [ ] `TenantPolicyValidator`-style startup validation extended to the new ports: a
      `MarketProfile` naming a provider with no registered adapter fails startup, not a live call

### Stage 1 — Media runtime split (8–10 wk)

- [ ] `proto/media.proto` finalised (§3) and codegen wired into both the Maven and Python builds
- [ ] `media-runtime/` Python service: LiveKit Agents session lifecycle, Sarvam STT/TTS adapters,
      Silero VAD + semantic turn detection
- [ ] Java-side gRPC client replacing the current in-process audio path, behind a per-tenant flag
- [ ] `TurnCoordinator` updated to consume `TurnBoundary`/`BargeIn` events from the gRPC stream
      instead of the current heuristic — same class, new event source
- [ ] Shadow-run: route a subset of real Exotel calls through the new path with the old path as
      fallback; compare latency and transcript quality before any tenant is fully cut over
- [ ] Per-tenant migration, one at a time, old path stays live as rollback until proven

### Stage 2 — Agent-as-data + versioning (8–10 wk)

- [ ] Schema from §4 migrated in (Flyway)
- [ ] Graph load-time validator: phase-tag enforcement, rejects out-of-order edges at save, not at
      call time (§4's invariant)
- [ ] `WorkflowExecutor` extended to interpret `agent_version.graph` in addition to its existing
      compiled `LifecycleWorkflow` beans — both paths run through the same phase-ordering core
- [ ] Existing `LifecycleWorkflow` implementations registered as built-in node types (no rewrite)
- [ ] Draft → Staging → Production promotion endpoint; production versions immutable once promoted
- [ ] A/B: route a configurable percentage of a tenant's calls to a second `PRODUCTION`-tagged
      version, outcomes tagged for comparison in the Stage 4 analysis pipeline
- [ ] Full evaluation-harness scenario suite re-run against the interpreter path — must pass
      unchanged before Stage 1's old path is retired for any tenant

### Stage 3 — Knowledge base + tools (6–8 wk)

- [ ] `knowledge_base` / `knowledge_base_chunk` tables (§4); pgvector HNSW index
- [ ] Ingest pipeline: URL fetch, site crawl (bounded depth/page count, respects robots.txt),
      PDF/DOCX/TXT parse, chunker, BGE-M3 embedding
- [ ] Scheduled re-sync with diffing (don't re-embed unchanged chunks)
- [ ] Retrieval wired into the LLM-fallback path only — deterministic workflows do not gain a KB
      dependency they don't need
- [ ] Custom webhook tool type: tenant declares a JSON schema + endpoint, calls flow through the
      existing `ToolAuthorizationService` gate unchanged
- [ ] Preset tools: DTMF injection, SMS send, warm transfer, end-call

### Stage 4 — Post-call intelligence (6–7 wk)

- [ ] Post-call analysis: tenant-defined extraction schema (boolean/text/number/selector fields),
      evaluated against the final transcript, delivered via webhook + stored for API/dashboard read
- [ ] AI QA: configurable sampling (by agent, date range, duration), weighted rubric scoring,
      evidence linked to transcript offsets
- [ ] Live call monitoring: streaming read model over the existing conversation event stream —
      transcript, sentiment, and a configurable auto-action trigger (e.g. flag for review)

### Stage 5 — Builder UI + console (10–14 wk)

- [ ] React Flow graph editor reading/writing `agent_version.graph` directly (§4's schema is the
      wire format, not just storage)
- [ ] Call list, transcript viewer, cost-per-call breakdown (reads ClickHouse `call_summary`)
- [ ] QA drill-down from portfolio score to individual flagged calls
- [ ] Existing `web/` assets integrated as the marketing/demo shell around the console

### Stage 6 — Telephony depth (6–8 wk)

- [ ] SIP trunking via LiveKit Agents (native) or Jambonz
- [ ] Batch calling: campaign entity, queue, concurrency management, conversion tracking
- [ ] Warm transfer with live context handoff — extends `HumanHandoffService` from "speak and end"
      to "speak, then bridge audio with state attached"
- [ ] `1600`/`140` series number provisioning support

### Stage 7 — Channels (6–8 wk)

- [ ] Chat: same orchestration core, text transport in place of the media-runtime audio path
- [ ] SMS via Exotel/Gupshup (India) and Twilio (Global) behind `SmsProviderPort`
- [ ] **WhatsApp** via Gupshup official BSP (India) and Twilio WhatsApp Business API (Global) behind
      `WhatsAppProviderPort` — no Retell equivalent; added because it outranks SMS in India

### Stage 8 — Integrations + public surface (5–6 wk)

- [ ] OpenAPI spec generated from the §5 surface; Node + Python SDKs generated from it
- [ ] Zoho + LeadSquared sync first (India), HubSpot + Salesforce second (Global)
- [ ] Make/n8n webhook-shaped integration
- [ ] Self-serve signup, API key issuance, Razorpay billing wired to the Stage 0 metering ledger

### Stage 9 — Enterprise (parallel, ongoing)

- [ ] SSO (SAML/OIDC) via Spring Security
- [ ] Finish `TENANT_ADMIN`/`AGENT_DESIGNER` RBAC enforcement (currently declared, not enforced)
- [ ] On-prem packaging
- [ ] DPDP DPA + CERT-In VAPT process — organisational work, tracked here for visibility, not code

---

## 7. Immediate next action

Stage 0 has no dependency on anything else and no risk of disrupting a live call path — it is
additive (new tables, new disabled-by-default ports, a mechanical rename). It is the correct place to
start.

**First concrete ticket, if you say go:** `UsageEvent` entity + `MeteringPort`/mock + wiring to the
existing outbox. Everything else in Stage 0 can proceed in parallel or immediately after.

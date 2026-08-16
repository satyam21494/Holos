# Holos Rebuild Plan — Full Capability Parity With Retell

A backend rebuild plan to match Retell's complete product surface — every feature, not a subset —
built fresh where the current code cannot carry the weight, on India-first infrastructure, keeping
the parts of Holos that are already ahead of Retell.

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

If "exact copy" was meant to include that last point — importing their LLM-per-turn, US-hosted
design — say so and I will re-plan around it, but I want that to be a decision you make knowingly,
not one that arrives by default because "exact copy" sounded complete.

---

## 1. Full capability inventory

Every item on retellai.com, mapped to what gets built. **Keep** = current Holos code carries forward.
**Rewrite** = current code exists but does not match Retell's capability, gets replaced. **New** =
nothing exists yet.

### Core voice engine

| Retell capability | Verdict | Notes |
|---|---|---|
| Real-time STT→LLM→TTS pipeline | **Rewrite** | Current path works but is not provider-agnostic or India-tuned. Rebuild on a clean streaming pipeline interface |
| ~600ms latency | **Rewrite** | Requires the full pipeline rework in §3 |
| Turn-taking / barge-in | **Keep, extend** | `TurnCoordinator` is the right design; add semantic (model-based) endpointing on top |
| Ultra-realistic voice | **New** | Wire Sarvam Bulbul v3 / Piper behind a `TtsProvider` port |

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
| Sub-100ms retrieval | **New** | pgvector + BGE-M3, see technology-stack.md §8 |

### Telephony

| Retell capability | Verdict | Notes |
|---|---|---|
| Twilio / Vonage | **Keep** | Already adapted; secondary priority in India |
| Exotel | **Keep** | Already adapted; primary |
| SIP trunking (bring your own carrier) | **New** | LiveKit Agents or Jambonz, see technology-stack.md §2 |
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
| SMS | **New** | Via CPaaS (Exotel/Gupshup) |
| **WhatsApp** | **New, add** | Not on Retell's list; bigger than SMS in India — add it here even though it has no Retell equivalent |
| Public API | **New** | REST surface over the domain, versioned |
| Node + Python SDKs | **New** | Generated from the OpenAPI spec once the API exists |
| MCP server | **New** | Thin wrapper once the API exists |
| HubSpot / Salesforce two-way sync | **New** | Zoho + LeadSquared first for India, per retell-replication-spec.md |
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
  see §1, Conversation Flow Agent)
- The evaluation/scenario harness, extended to cover new capabilities as they land
- `agent.utilities.tenants.*` per-tenant policy pattern — becomes the template for per-tenant config
  on every new capability

Everything else in the inventory above is genuinely new or a genuine rewrite.

---

## 3. Target architecture

### 3.1 Split the runtime, keep the control plane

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

Per technology-stack.md §9: the control plane is the moat and stays Java. The media runtime is where
the ML ecosystem lives and Python is the only realistic choice — LiveKit Agents, streaming STT/TTS
providers, and Sarvam/AI4Bharat SDKs are Python-first. Doing the whole rebuild in Java means
hand-rolling what these libraries give for free; doing it in Python means rewriting the governance
core that already works. Split it at the gRPC boundary and each side does what it is good at.

### 3.2 Agent definition becomes data, not code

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
disappear — they become the built-in node types (`meter_reading_submission`,
`billing_inquiry`) a tenant can drop into their own graph alongside custom nodes.

### 3.3 Provider ports, all disabled-by-default with a mock

Every external capability behind a port, per the existing house rule:

```
SttProvider        → Sarvam · AI4Bharat (self-hosted, past crossover) · mock
TtsProvider         → Sarvam Bulbul v3 · Piper (CPU, fixed prompts) · mock
TelephonyProvider   → Exotel (primary) · Twilio (secondary) · SIP via LiveKit · mock
LlmProvider          → existing IntentInferenceGateway pattern, extended with routing
KnowledgeBasePort   → pgvector + BGE-M3 · mock
CrmSyncPort          → Zoho · LeadSquared · HubSpot · Salesforce · mock
PaymentPort          → Razorpay · BBPS · mock
```

---

## 4. Technology per component (India-first, from technology-stack.md)

| Component | Choice |
|---|---|
| Control plane | Java 21 / Spring Boot (kept) |
| Media runtime | Python + LiveKit Agents |
| STT | Sarvam Saarika API → self-hosted AI4Bharat IndicConformer past crossover |
| TTS | Sarvam Bulbul v3 (dynamic) + Piper CPU (fixed prompts) |
| Turn detection | Silero VAD + semantic (model-based) endpointing |
| LLM fallback | Small hosted model, routed; SGLang self-hosted past crossover |
| Vector store | pgvector (already have Postgres) |
| Embeddings | BGE-M3 |
| Analytics store | ClickHouse |
| Recordings | Cloudflare R2, per-tenant swappable for India-residency tenants |
| Events | Postgres outbox (kept) → NATS JetStream if volume demands |
| Telephony | Exotel primary, Twilio secondary, LiveKit/Jambonz for SIP |
| Metering | OpenMeter or Lago |
| Payments | Razorpay + BBPS |
| Console frontend | Next.js + shadcn/ui + React Flow (existing UI assets extended) |
| Observability | OpenTelemetry (kept) → SigNoz |
| Compute | E2E Networks (MeitY empanelled) / AWS ap-south-1 |

Full reasoning and cost math for each of these is in
[technology-stack.md](technology-stack.md) — this table is the summary for planning, not the
justification.

---

## 5. Build order

Sequenced so the riskiest architectural change — the agent-graph data model — happens early, since
everything else in the builder/versioning/A-B-testing chain depends on it, and so the media-runtime
split (the largest infrastructure change) happens before capabilities pile up on top of the old path.

### Stage 0 — Foundations (4–5 wk)
Metering domain (OpenMeter/Lago wired in) · ClickHouse for call analytics · ports for every new
provider listed in §3.3, each shipping with a mock. Nothing user-facing yet; this is what every later
stage bills and observes through.

### Stage 1 — Media runtime split (8–10 wk)
Stand up the Python/LiveKit runtime behind gRPC. Move STT/TTS/telephony media handling there.
Wire Sarvam + Exotel as the first real providers. This is the highest-risk stage — it is the one
place the plan asks you to replace a working system rather than extend one, so it is sequenced first
while the surface area is smallest.

### Stage 2 — Agent-as-data + versioning (8–10 wk)
`AgentDefinition`/`AgentVersion` domain. `WorkflowExecutor` becomes a graph interpreter.
Existing `LifecycleWorkflow` implementations become built-in node types. Draft/staging/production
promotion. This is the load-bearing stage for everything in §5.3 onward — the builder UI, A/B
testing, and even Single Prompt Agent all sit on top of this data model.

### Stage 3 — Knowledge base + tools (6–8 wk)
Ingest pipeline, pgvector + BGE-M3, auto-sync. Custom webhook tool type through the existing
authorization gate. Preset tools: DTMF, SMS, transfer, end-call.

### Stage 4 — Post-call intelligence (6–7 wk)
Post-call analysis (typed extraction schema), AI QA (sampled rubrics), live call monitoring.
All three are read-side work over the conversation event stream that already exists.

### Stage 5 — Builder UI + console (10–14 wk)
React Flow graph editor over the Stage 2 data model. Call list, transcript viewer, cost-per-call
dashboard, QA drill-down. This is where the existing frontend assets get used.

### Stage 6 — Telephony depth (6–8 wk)
SIP trunking via LiveKit/Jambonz. Batch calling with campaign tracking. Warm transfer with live
context handoff. `1600`/`140` series support.

### Stage 7 — Channels (6–8 wk)
Chat, SMS, WhatsApp over the same orchestration core with a text transport instead of audio.

### Stage 8 — Integrations + public surface (5–6 wk)
Public REST API (OpenAPI-first), Node + Python SDKs generated from it, Zoho/LeadSquared/HubSpot
sync, Make/n8n webhooks, self-serve signup with Razorpay billing.

### Stage 9 — Enterprise (parallel, ongoing)
SSO, finish RBAC enforcement, on-prem packaging, DPDP DPA + CERT-In VAPT process (not code).

**Total: roughly 60–80 person-weeks**, sequenced so Stages 0–2 alone (~20–25 weeks) already produce
a rebuilt, India-priced, versioned-agent voice platform — sellable before the builder UI or the
remaining channels exist.

---

## 6. Risk register

| Risk | Mitigation |
|---|---|
| Media runtime split breaks live-call reliability during cutover | Run Python runtime alongside the existing Java path behind a per-tenant flag; migrate tenants one at a time, keep the Java path as rollback until Stage 1 is proven in production |
| Graph interpreter (Stage 2) regresses the safety guarantees of hand-coded `LifecycleWorkflow` | The interpreter must enforce the same phase-ordering `WorkflowExecutor` already guarantees — this is a port of an invariant, not a redesign of it. Every existing scenario in the evaluation harness must still pass unchanged |
| Solo-founder bandwidth against 60–80 weeks of work | Sequence (§5) is designed so Stages 0–2 alone are independently sellable; the plan does not require finishing before revenue |
| STT/TTS quality on real 8kHz Indian telephony audio is unproven at this scope | Benchmark Sarvam and AI4Bharat against real call recordings before Stage 1 commits to a provider, per technology-stack.md §5's WER warning |

---

## 7. What this plan deliberately does not include

- Retell's literal UI, copy, or visual design
- Retell's LLM-per-turn architecture (replaced with deterministic-first, per §0)
- Telemarketing/auto-dialer as unrestricted outbound (DND/TCCCPR-compliant scoping only, per
  retell-replication-spec.md §7)
- SOC2/HIPAA (replaced with DPDP + CERT-In, per data-access-compliance.md)
- Branded Call ID as a literal feature (replaced with `1600`/`140` series support)

---

This is the plan only. No code changes yet. Confirm the scope — particularly §0's architecture
decision and whether to start at Stage 0 — before I begin building.

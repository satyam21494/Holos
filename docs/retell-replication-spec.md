# Retell AI — Product Teardown and Replication Spec

A page-by-page analysis of retellai.com (August 2026) decomposed into buildable layers, mapped
against what Holos already has.

Scope note: this maps **capability and architecture**, which is normal competitive engineering.
Feature sets and business models are not protectable. Their marketing copy, visual design, brand and
code are — none of that is reproduced here, and none of it should be.

---

## 1. Site map

Everything the public site exposes, grouped:

| Group | Pages | Purpose |
|---|---|---|
| **Product features** | `/features/*` — knowledge-base, post-call-analysis, ai-qa, batch-call, book-appointments, call-transfer, branded-call-id, navigate-ivr, verified-phone-numbers | 9 named features, one page each |
| **Use cases** | `/use-cases/*` — receptionists, lead-qualification, ai-auto-dialer, dispatch-service | Job-to-be-done framing |
| **Job-title SEO** | `/ai-answering-service`, `/ai-appointment-setter`, `/ai-customer-service`, `/ai-ivr`, `/ai-telemarketing` | Pure search capture |
| **Industries** | `/industry/*` — healthcare, financial-services, insurance, logistics, retail, travel-hospitality, home-services, debt-collection, + overview | 8 verticals |
| **Integrations** | `/integrations/*` — twilio, vonage, hubspot, go-high-level, make, n8n | 6 named |
| **Comparisons** | `/comparisons/*` — vs vapi, bland, sierra, synthflow, thoughtly, decagon, + overview | Competitor capture |
| **Proof** | `/customers`, `/case-study/*`, `/logos`, `/newsroom`, `/events` | Social proof |
| **Commercial** | `/pricing`, `/enterprise-plan`, `/partners`, `/partners-program`, `/app-partner`, affiliate portal | Monetisation + channel |
| **Developer** | `docs.retellai.com`, `community.retellai.com`, `status.retellai.com`, `/changelog` | Developer surface |
| **Company** | `/about-us`, `/careers`, `/blogs`, `/legal/*` | Standard |

**The shape of the site is itself the strategy.** Roughly 60% of pages are SEO surface — one page per
job title, per industry, per competitor name. That is not decoration; it is the customer acquisition
engine for a self-serve product. Replicating the *product* without replicating this is replicating
the half that does not bring customers.

---

## 2. The product, decomposed

Eight layers. This is what actually has to be built.

### Layer 1 — Real-time voice orchestration *(the hard core)*

STT → LLM → TTS in a loop, under ~600ms round trip, with a turn-taking model deciding when to speak,
stop, and listen. They claim this as proprietary and it is their central technical claim.

Sub-components: streaming ASR, endpointing / VAD, barge-in handling, interruption recovery, backchannel
("mm-hm"), filler injection while the LLM thinks, jitter buffering, denoising.

### Layer 2 — Agent definition

Two authoring models, deliberately:
- **Single Prompt Agent** — one system prompt. Fast to start, hard to control.
- **Conversation Flow Agent** — node-based drag-and-drop graph. Structured, high-stakes paths.

Plus: agent versioning with staging/production environment tags, parallel drafts, version history,
one-click promotion, and A/B testing between variants.

### Layer 3 — Tools / function calling

Real-time function calling mid-call. Two flavours:
- **Preset functions** — book appointment, transfer call, press DTMF, end call, send SMS
- **Custom functions** — your webhook, called live during the conversation

### Layer 4 — Knowledge base (RAG)

Ingest from URL (single page or full-site crawl), PDF/DOCX/TXT upload, or pasted text. Auto-sync with
source website. Claimed sub-100ms retrieval. Attached to an agent by selection.

### Layer 5 — Telephony

- Native **SIP trunking** — bring any carrier, keep existing numbers
- Number provisioning (their numbers, $2/mo)
- **Branded Call ID** — your business name on the recipient's handset
- **Verified numbers** — anti-spam-labelling attestation (STIR/SHAKEN territory)
- **Batch calling** with no concurrency cap, campaign conversion tracking
- Warm transfer to a human with context
- IVR navigation *outbound* — the agent can navigate someone else's phone tree via DTMF

### Layer 6 — Post-call intelligence

- **Post-call analysis**: user-defined extraction schema with four types — boolean, text, number,
  selector. Delivered via dashboard, webhook, or API within seconds.
- **AI QA**: scored rubrics across audio quality (naturalness, interruptions), language accuracy
  (hallucination rate, KB recall, WER), and operations (resolution rate, tool-call accuracy,
  transfer success, latency). Configurable **sampling**, not 100% — explicitly so cost does not
  scale with volume.
- **Live call monitoring**: real-time transcript, sentiment, auto-action on problem calls.

### Layer 7 — Integrations and channels

Channels: voice, chat (web/in-app), SMS, API. Integrations: Twilio, Vonage, HubSpot, Salesforce
(two-way real-time CRM sync), Cal.com, GoHighLevel, Make, n8n. SDKs in Node and Python. An MCP server.
A ChatGPT app for building agents.

### Layer 8 — Enterprise and platform

SOC 2 Type I & II, HIPAA + BAA, GDPR. SSO. Role-based access control with module-level permissions.
PII redaction as a paid toggle. On-prem / dedicated infrastructure. Status page. 24/7 support.

---

## 3. The business model — the most replicable part

Their pricing is the clearest thing on the site and the easiest thing to copy, because it is a
**decision**, not an asset.

**Unbundled pass-through, thin own-margin:**

| Component | Price |
|---|---|
| Retell voice infrastructure *(their actual product)* | **$0.055/min** |
| Telephony (US via Twilio) | $0.015/min |
| TTS — Retell/Minimax/Fish/Cartesia/OpenAI | $0.015/min |
| TTS — ElevenLabs | $0.040/min |
| LLM — GPT 5.5 | $0.16/min |
| LLM — GPT 5.4 / Claude 4.6 & 4.5 Sonnet | $0.08/min |
| LLM — GPT 4.1 | $0.045/min |
| LLM — budget tier | from $0.003/min |

Headline: **"$0.07–$0.31/min"**. The spread is entirely model choice.

**Add-ons, individually metered:**

| Add-on | Price |
|---|---|
| Knowledge base | $0.005/min, or $8/mo per base (first 10 free) |
| Branded calls | $0.10 per outbound call |
| Advanced denoising | $0.005/min |
| PII removal | $0.01/min |
| AI QA | $0.10/min (first 100 min free) |
| Concurrency beyond 20 | $8/mo per extra concurrent call |
| Verified number | $10/mo |
| Retell number | $2/mo |

Free tier: $10 credit, 20 concurrent calls, no card. Enterprise: custom, no concurrency cap,
dedicated infra, RBAC, SSO, BAA.

**Three things this design does:**

1. **The headline number is small.** $0.07/min is the floor, reachable only on a budget model. The
   real blended rate lands two to four times higher. This is not dishonest — every component is
   published — but the number that gets quoted is the floor.
2. **Their own margin is legible and defensible.** $0.055/min is stated plainly as *their* layer.
   That makes the pass-through components feel like cost, not markup.
3. **It weaponises the comparison.** They attack Vapi specifically on *"platform fees + per-minute
   usage"* versus their *"flat, no platform fee"*. Unbundling is a competitive move, not an
   accounting one.

**Implication for you: metering is a first-class product requirement, not billing plumbing.** Per-minute,
per-component, per-tenant, in real time, accurate enough to invoice. Holos has none of this today and
it is on the critical path — you cannot sell this pricing model without it.

---

## 4. Positioning

**"Voice AI shouldn't require a voice AI team."** Everything follows from that one line.

Against Vapi they claim: drag-and-drop vs code-required, native SIP + warm transfer vs limited
telephony, built-in analytics vs limited, compliance in *every* plan vs limited coverage, preset
functions and branded calls that Vapi lacks. Latency they concede as equal.

The strategic read: **Vapi sells to developers, Retell sells to operations.** The buyer is a contact
centre manager, not an engineer. Every product decision — the visual builder, preset functions,
built-in dashboards, compliance-by-default — serves a buyer who cannot write code and cannot wait for
an engineering sprint.

---

## 5. Gap analysis against Holos

### Already built ✅

| Retell layer | Holos equivalent |
|---|---|
| Turn-taking, barge-in | `TurnCoordinator`, `ProviderBargeInTest`, audio gating |
| Telephony adapters | Twilio + Exotel + OpenAI Realtime, webhook signature validation |
| Tool/function calling | `ToolRegistry` + `ToolAuthorizationService` — **stronger than theirs**; deterministic gate, model cannot authorise |
| Structured call flow | `LifecycleWorkflow` + `WorkflowExecutor` — executor-enforced phase ordering |
| PII redaction | `TranscriptRedactor` — built in, not a $0.01/min add-on |
| Testing before ship | Scenario/evaluation framework driving the real agent |
| Multi-tenancy | Entitlement-based, isolated on every read/write/cache/event/metric |
| Audit | Transactional outbox, tamper-evident hash |
| Per-tenant configuration | `agent.utilities.tenants.*` (Slice 18) |

### Missing ❌ — ranked by how much they block a sale

| Gap | Effort | Blocking? |
|---|---|---|
| **Metering & billing** | 3–4 wk | **Yes** — cannot charge without it |
| **Dashboard / console** | 8–12 wk | **Yes** — the product *is* the console for this buyer |
| **Self-serve signup + payment** | 2–3 wk | **Yes** for PLG motion |
| **Post-call analysis** (4 typed fields, webhook delivery) | 2–3 wk | **Yes** — table stakes |
| **Knowledge base / RAG** | 4–6 wk | **Yes** — every buyer asks |
| **Agent builder UI** (visual flow graph) | 10–16 wk | **Yes** for their positioning |
| **Agent versioning** (draft/staging/prod, promotion, A/B) | 3–4 wk | High |
| **SIP trunking** | 4–6 wk | High for enterprise |
| **Batch calling / outbound campaigns** | 3–4 wk | High for outbound use cases |
| **CRM sync** (HubSpot/Salesforce two-way) | 4–6 wk | Medium-high |
| **AI QA** (sampled scoring rubrics) | 4–5 wk | Medium |
| **Live call monitoring** | 3–4 wk | Medium |
| **Chat + SMS channels** | 4–6 wk | Medium |
| **Branded caller ID / verified numbers** | carrier-dependent | Medium |
| **SOC 2 / HIPAA** | 6–12 mo, ₹15L+ | Medium (India: see below) |
| **SDKs, MCP server, public API** | 3–4 wk | Medium |
| **SEO page engine** (~60% of their site) | ongoing | High for self-serve |

**Naive total: roughly 70–110 person-weeks of engineering, plus compliance, plus content.**

---

## 6. What is genuinely hard to replicate

Not the feature list. These four:

1. **~600ms end-to-end latency.** This is systems work, not a library choice: streaming everything,
   colocating with model providers, speculative TTS start, warm connection pools, aggressive
   endpointing. Months of tuning, and it is the number everyone benchmarks.
2. **The turn-taking model.** Knowing when a caller has *finished* versus *paused* is the single
   biggest determinant of whether an agent feels human. They call it proprietary and trained. Holos
   has turn-taking as runtime state, which is the right architecture, but not a trained model.
3. **Voice quality.** Largely bought from ElevenLabs/Cartesia — so mostly *not* a moat, which is why
   they attack Vapi as "TTS-first, conversation second."
4. **Compliance certifications.** SOC 2 Type II and HIPAA BAA cannot be sprinted. 6–12 months and
   real money, and enterprise deals stall without them.

Everything else on the site is ordinary engineering at ordinary difficulty. Just a lot of it.

---

## 7. Build order

Sequenced so each stage is sellable, rather than by architectural neatness.

### Stage 1 — Make what exists chargeable *(6–8 wk)*
Metering, post-call analysis, a read-only dashboard (call list, transcript, outcome, cost). No new
agent capability. Turns a working agent into a product with an invoice.

### Stage 2 — Make it self-serve *(8–10 wk)*
Signup, payment, API keys, public REST API, Node + Python SDKs, docs site. Removes you from the
critical path of every deal.

### Stage 3 — Knowledge base + agent versioning *(7–10 wk)*
The two most-asked-for features, and both already flagged as not-started in
[production-readiness-delta.md](production-readiness-delta.md).

### Stage 4 — Agent builder UI *(10–16 wk)*
The visual flow graph. Largest single item and the one that defines their positioning. Holos already
has the right backend for this — `LifecycleWorkflow` is a typed graph with executor-enforced phase
ordering, which is exactly what a visual builder compiles *to*. **The backend is done; this is a
frontend and a compiler.**

### Stage 5 — Telephony depth *(8–12 wk)*
SIP trunking, batch campaigns, warm transfer, branded ID.

### Stage 6 — Enterprise *(parallel, months)*
SSO, RBAC, compliance, on-prem.

---

## 8. The honest read

**Full replication is 18–24 months for a small team.** For one person in nine months it is not
reachable, and pretending otherwise would set the plan up to fail. Retell is several years in and
funded.

Two things change the arithmetic:

**You have the hard half already.** The governance core — deterministic tool authorization, typed
workflow lifecycle, tenant isolation, redaction, audit, evaluation harness — is what takes longest to
retrofit and is where most competitors are weakest. Retell sells PII redaction as a $0.01/min add-on;
yours is architectural. What is missing is overwhelmingly *surface*: console, builder, metering,
self-serve. That is a lot of work but it is well-understood work with no research risk.

**The Indian market is not the American one.** SOC 2 and HIPAA are the wrong certifications here —
[data-access-compliance.md](data-access-compliance.md) covers what actually gates an Indian
enterprise sale (DPA under DPDP, CERT-In empanelled VAPT). Retell's compliance moat does not
transfer. Neither does their telephony stack: Indian telephony is TRAI-regulated with DLT
registration, and Exotel/Knowlarity/Ozonetel occupy the position Twilio holds in the US. **This is
the one place where replication is actively the wrong instruction** — a US-shaped telephony layer
does not work here.

If the goal is Retell's *product*, Stages 1–4 (~30–45 weeks solo) get to a credible competitor
missing telephony depth and enterprise compliance. If the goal is Retell's *business*, the SEO
surface and self-serve funnel matter as much as the product, and neither is engineering.

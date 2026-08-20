# Retell AI teardown → what Holos is missing, and the exact flow after sign-in

**Source:** a 20:16 screen recording (2026-08-20) of a real signup and first session on
`dashboard.retellai.com`, analysed frame-by-frame (244 frames at 5s intervals, 195 distinct
screens across 30 routes).

**Method.** Frames were extracted with AVFoundation and read individually — every screen below was
actually observed, not inferred from marketing. Where a label was too small to read, it is marked
unclear rather than guessed. The Holos column is verified against the code in this repo, not from
memory: absent means "searched for and not found".

---

## 1. What the video actually shows, in order

### 1.1 Signup → workspace (0:00–0:50)

The very first screen is **not** a dashboard. It is a three-question wizard:

| Question | Options |
|---|---|
| Workspace name | free text — with **company-name autocomplete** (typed "K" → "EPAM Systems", "Vahak", "Jio Platforms") |
| What best describes you? | Business (*Answer our phones*) · Agency (*Building for clients*) · Developer (*Embedding Retell*) · Other |
| How many call minutes do you handle each month? | Under 1,000 · 1,000–5,000 · 5,000–20,000 · 20,000–100,000 · 100,000–1,000,000 · 1,000,000+ |

Then a skippable attribution step — *"How did you hear about us?"* — with chips including
**"Competitor's Website"** and **"AI"** listed first.

Three things worth noting: the right-hand pane renders a **live preview** of the product chrome
that echoes the workspace name as you type it; `Continue` stays disabled until the name is
non-empty; and the volume question bands all the way to 1,000,000+ minutes, which is plan-routing
and sales qualification, not curiosity.

### 1.2 Conductor builds the first agent (0:50–3:00)

Instead of dropping the user into an empty editor, Retell opens **Conductor**, an AI copilot:

> "Provide your website and we'll generate a ready-to-deploy voice agent."

It interviews the user with structured in-chat cards (radio options + free-text + Skip), shows its
own reasoning (`Thought for 5s`, `Finished 2 sub tasks`), and **builds the agent live in the
right-hand pane** — Voice & Language gets a checkmark while Global Prompt still shows a spinner.

When the user gave a non-answer ("Hello how are you"), it degraded gracefully:

> "Since I don't have specific business details yet, I'll build a general-purpose customer support
> / FAQ voice agent as a starting template — you can tell me your business name and details
> afterward and I'll customize it right away."

Then: *"Start exploring while we set things up — we'll notify you the moment it's ready"* →
**Go to dashboard**. The user is never blocked on the build.

Conductor is metered: a badge in the composer counts down (30 → 29 → 28 → …), 30 free messages per
user per day, with an opt-in pay-as-you-go toggle in Settings.

### 1.3 Home = copilot + checklist (`/home`)

The logged-in home is **not** a metrics dashboard. It is two things:

1. **Conductor**, with persistent searchable chat history ("Onboarding", "Recreate single-prompt
   agent"), `+ New chat`, file attachment, and a time-of-day greeting (*"Good evening, satyam"*).
2. **A 7-step Getting started checklist** that persists across reloads and mirrors into the sidebar
   as `Getting started 2/7`:

   - ~~Build your first agent~~ ✓
   - **Run a test call** ← current, with an inline `Test Audio / Test LLM → Run Test` preview
   - ~~View transcript and analysis~~ ✓
   - Add a phone number
   - 🔒 Make your first real call *(locked until prerequisites are met)*
   - Invite a teammate
   - Try advanced functions ▾ → Use simulation testing · Run AI quality assurance

### 1.4 The navigation

```
BUILD     Agents · Knowledge Base
DEPLOY    Phone Numbers · Batch Call
DATA      Call History · Chat History · Contacts
MONITOR   Analytics · Live Monitoring · AI Quality Assurance · Alerting
SYSTEM    Integrations · Billing · Settings
          ─────────────────────────────────────
          Getting started 2/7 · Free trial · account · Help · Updates●
```

### 1.5 The agent editor

Top bar: `Create | Simulation` tabs · **Auto saved at 20:51** · Feedback · **V0** (version history)
· **Test** · **Conductor** · **Publish**.

A metrics strip, each with a tooltip breakdown: **Cost $0.115/min · Latency 970–1450ms · Tokens
160–1.4k**.

Config row: **GPT 4.1** (model picker) · voice **Cimo** (with avatar) · **English (US)** ·
Agent Handbook.

Right panel accordions: Functions · Knowledge Base · Speech Settings · Realtime Transcription
Settings · Call Settings · Post-Call Data Extraction · Security & Fallback Settings · Webhook
Settings · MCPs.

Notable specifics observed inside those:

- **Voice library** — Platform Voices vs **Custom Providers** (OpenAI, MiniMax…), filters for
  gender/accent/type, "Retell Presets", per-voice **Expressive mode**.
- **Model picker** grouped by tier ("Versatile and highly intelligent" → cheap models →
  **Speech-to-speech**), with "Suggested" badges and per-model capability tooltips.
- **Welcome Message** — who speaks first, *Dynamic message* (LLM-generated greeting),
  **Pause Before Speaking: 0s**.
- **Call Settings** — Voicemail Detection, iOS/Android Call Screen Handling, **IVR Hangup**.
- **Transcription** — Optimize for speed/accuracy, Vocabulary Specialization (General/**Medical**),
  **Boosted Keywords**.
- **Security** — Data Storage: Everything / Everything except PII / Basic Attributes Only,
  **Retention: Keep forever**, **PII redaction**.
- **Webhooks** — agent-level URL with a **Test** button, timeout slider, per-event subscription.
- Prompts support **dynamic variables** via `{{ }}`.

**The test panel is inside the editor**: `Test Audio` (in-browser WebRTC call) · `Test LLM`
(Manual Chat, and **AI Simulated Chat** where a prompt like *"You are a customer who wants to
return a package"* drives a synthetic caller) · `{ }` for raw variables. Priced at $0.015/msg.

### 1.6 The Conversation Flow canvas

Node palette (13 types): **Conversation · Subagent · Function · Call Transfer · Press Digit ·
Logic Split · Agent Transfer · In-Call SMS · Extract Variable · Code · MCP · Ending · Note**.

Global Settings vs Node Settings tabs. Globals include **Interruption Sensitivity**, **Reminder
Message Frequency** (every 10s, 1 time), **Pronunciation** (IPA), **Transition Flexibility**
(Rigid ↔ Flex mode).

The standout: **Conductor edits the graph and presents a reviewable diff.**

```
Review changes                    2/4 confirmed
GLOBAL (2)
  Agent Name            Conversation Flow Agent → Customer Support Agent   ✕ ✓
  Interruption Sensitivity   1 change    [View]                            ✕ ✓
NODES (2)
  Main Conversation     Node updated                            ✕ Rejected ↻
  end-call-node-…       Node deleted                            ✕ Rejected ↻
  [✕ Reject remaining]  [✓ Accept remaining]
```

Changed nodes are highlighted **on the canvas** with strikethrough on removed prompt text. You
cannot prompt Conductor again until you resolve the diff.

### 1.7 Monitoring, and the rest

- **Analytics** — user-created dashboards, drag/resize charts, a chart builder with metrics
  (call counts, p50 latency, duration, success rate, pickup rate, transfer rate, voicemail rate,
  combined cost), Hour/Day/Week/Month buckets, previous-period comparison, and filters across four
  namespaces: base call fields, post-call-analysis fields, **metadata**, and **dynamic variables**.
- **AI Quality Assurance** — samples calls (68 of 240) and scores hallucination, knowledge-base
  accuracy, latency, sentiment, tool usage, WER, overlapping speech, each with transcript evidence.
  Average Score 87 · Resolution Rate 75% · Transfer Success 70%. First 100 minutes free.
- **Alerting** — threshold *or* period-over-period rules over call volume, API error codes,
  concurrency, sentiment, function response time; "check every N for the last N"; email + webhook
  (with a Test button); an alert history log.
- **Live Monitoring** — in-flight calls with live duration.
- **Settings** — General / Users / **Roles** (Admin, Developer, Member; RBAC matrix over
  Build/Monitor/Deploy/System; "scrubbed history" PII-tied permission; custom roles gated to
  enterprise), **API Keys** (secret + public keys, domain allowlisting, abuse/fraud protection),
  **Webhooks**, **Limits** (concurrency 20, reserve inbound capacity, paid burst to 3×/$0.10 per
  min, LLM token limit 32768, per-provider CPS for Telnyx/Twilio/custom SIP), **Reliability** (a
  version-lagged "stable" cluster as a $0.02/min add-on).
- **Billing** — prepaid **Credits Balance $10.00**, Buy credits, **Auto recharge**, Billing History
  / Usage tabs, payment methods delegated to a **Stripe-hosted portal**.
- **Updates** — in-app changelog with unread badge, embedded video, per-entry feedback.

---

## 2. Holos vs Retell — verified

### 2.1 Where Holos already matches or leads

This is worth stating plainly, because the gap list below is long and would otherwise mislead.

| Capability | Holos evidence |
|---|---|
| Same agent taxonomy — `SINGLE_PROMPT` / `CONVERSATION_FLOW` | [AgentType.java](../src/main/java/com/holos/agent/AgentType.java) |
| Versioning with an explicit promotion ladder `DRAFT → STAGING → PRODUCTION` | [AgentVersionStatus.java](../src/main/java/com/holos/agent/AgentVersionStatus.java) |
| **A/B traffic splitting** — `trafficPercentage` on a version | [AgentVersion.java](../src/main/java/com/holos/agent/AgentVersion.java) |
| Branching flow graph, validated (phase-forward, acyclic, one root) | [FlowGraphValidator.java](../src/main/java/com/holos/agent/FlowGraphValidator.java) |
| Knowledge base with text + URL ingest, search, sync schedule | [KnowledgeBaseController.java](../src/main/java/com/holos/knowledgebase/KnowledgeBaseController.java) |
| Outbound campaigns (≈ Batch Call) | [CampaignController.java](../src/main/java/com/holos/campaign/CampaignController.java) |
| Call history + transcript + per-call usage | [CallHistoryController.java](../src/main/java/com/holos/sessions/CallHistoryController.java) |
| QA rubrics, results, portfolio, flagged | [QaController.java](../src/main/java/com/holos/qa/QaController.java) |
| Live call monitoring | [LiveCallController.java](../src/main/java/com/holos/monitoring/LiveCallController.java) |
| Webhooks · API keys · CRM · custom tools | `webhook/` · `apikey/` · `provider/crm/` · `tools/custom/` |
| Tenant RBAC | [TenantUserRoleController.java](../src/main/java/com/holos/security/rbac/TenantUserRoleController.java) |
| **India DLT / SMS compliance** | [TenantDltRegistrationController.java](../src/main/java/com/holos/provider/telephony/TenantDltRegistrationController.java) — **verified**: Retell has no equivalent |

> **Correction (2026-08-21).** An earlier version of this document claimed A/B traffic splitting
> was something "Retell does not have", on the grounds that it never appeared in the recording.
> That was wrong, and absence from a 20-minute video was never sufficient evidence for it.
> Retell's docs carry [A/B Testing](https://docs.retellai.com/deploy/ab-testing.md) — *"splitting
> inbound and outbound voice and chat traffic between agents to compare prompts, voices, and
> flows in production"* — plus **side-by-side version comparison** and **environment tags**. Their
> phone-number API moved from single-agent fields to *weighted* inbound/outbound/SMS agent lists,
> so the split is per-number. Holos's `trafficPercentage` is parity here, not an advantage.

**DLT stands, and it is verified.** A search of Retell's full documentation index returns no DLT,
no TRAI, no sender-ID registration — their compliance gate is [KYC
verification](https://docs.retellai.com/accounts/kyc.md) (Persona-based, US-centric) to unlock
outbound calling, number purchase and SMS. India appears only as a telephony destination. For an
India-first BFSI product this remains a real moat.

**A second, sharper advantage shows up in their pricing page.** At Retell, **PII redaction,
custom data retention, role-based access control and SSO are Enterprise-plan only**. Holos ships
RBAC ([TenantUserRoleController](../src/main/java/com/holos/security/rbac/TenantUserRoleController.java))
and per-tenant OIDC/SAML SSO in the base product. Holos's three-stage promotion ladder is also
stricter than Retell's single *Publish*.

### 2.2 The gaps, ranked by how much they cost you

**Tier 0 — the activation cliff.** A new Holos customer signs in and faces an empty console. These
are the difference between "signed up" and "made a call".

| # | Missing | Status in Holos |
|---|---|---|
| 1 | **AI copilot that builds the agent for you** (Conductor) | Nothing comparable |
| 2 | **Website URL → generated agent** | Absent |
| 3 | **Getting-started checklist with persisted progress** | Absent — `/console` shows a static 4-step call-path with no progress, no completion, no locking |
| 4 | **In-product agent testing** — web test call, Test LLM, manual chat | Absent. No test surface anywhere |
| 5 | **Onboarding segmentation** (persona + volume) | Absent — signup collects tenantId, displayName, industry, ownerEmail only |

**Tier 1 — the agent is not actually configurable.** This is the most serious *product* gap, and it
surprised me: `AgentVersion` has `promptText`, `graphJson`, `toolBindingsJson`,
`knowledgeBaseRefsJson` — and **no voice, no language, no LLM model**.

| # | Missing | Status in Holos |
|---|---|---|
| 6 | **Voice selection + voice library** | No voice field on the agent at all |
| 7 | **LLM model selection** | No model field |
| 8 | **Language selection** | No language field |
| 9 | Welcome message / who speaks first / pause before speaking | Absent |
| 10 | Dynamic variables (`{{ }}`) in prompts | Absent |
| 11 | Speech, transcription, interruption, reminder, pronunciation settings | Absent |
| 12 | Voicemail detection · IVR hangup · call-screen handling | Absent |
| 13 | **PII redaction + data retention policy** | Absent — a compliance liability for BFSI |
| 14 | Live cost / latency / token estimates | Absent |
| 15 | Autosave | Absent — the graph editor saves explicitly |

**Tier 2 — operate and improve.**

| # | Missing | Status in Holos |
|---|---|---|
| 16 | **Analytics dashboards + chart builder** | No tenant analytics endpoint at all |
| 17 | **Alerting** | Completely absent — zero files match |
| 18 | **Simulation testing** — test cases, success criteria, batch runs, history | Absent |
| 19 | QA rubric *configuration* | Read-only (`@GetMapping` only) |
| 20 | Post-call extraction *configuration* | Read-only |
| 21 | **Contacts** as a first-class store (DNC flag, external ID, related conversations) | Only `CrmContact` for integration sync |
| 22 | **Chat channel** + Chat History | Absent — voice only |
| 23 | Agent folders · search · import/export · duplicate · share | Absent |
| 24 | Agent templates | Absent |

**Tier 3 — commercial and team.**

| # | Missing | Status in Holos |
|---|---|---|
| 25 | **Teammate invitations** | Roles exist; no invite flow (`Invite` matches 0 files) |
| 26 | Prepaid credits · auto-recharge · Stripe portal | Billing is invoice-based |
| 27 | Self-serve concurrency / CPS limits | Absent |
| 28 | In-app changelog / Updates | Absent |
| 29 | In-product Help + docs | Absent |
| 30 | Environments (dev/prod config sets) | Absent |

**Node-type gap.** Retell ships 13 node types. The Holos canvas resolves nodes against
`LifecycleWorkflowRegistry` phases. Missing as first-class nodes: Press Digit (DTMF), In-Call SMS,
Logic Split, Code, MCP, Agent Transfer, Call Transfer, Subagent, Note.

---

## 3. The exact flow for a Holos customer after sign-in

This is the recommendation. It deliberately reuses what Holos already has rather than cloning
Retell screen-for-screen — and it puts the two things Holos owns that Retell lacks (**DLT
compliance** and **A/B promotion**) where they earn their keep.

### 3.0 Signup — add two questions

Keep `tenantId`, `displayName`, `industry`, `ownerEmail`. Add:

- **What best describes you?** → Business · Agency · Developer · Other
- **Expected monthly call minutes** → banded, up to 1,000,000+

Both feed template selection and plan routing. Cost: two fields on `SignupRequest`.

### 3.1 The moment after sign-in → `/console` becomes Home

Replace today's static call-path with:

```
Good evening, Satyam.                          [Workspace: acme-bank ▾]

┌─ Build your first agent ───────────────────────────────────────┐
│  Paste your website and we'll draft an agent from it.          │
│  [ https://                                    ] [ Draft it ]  │
│  or  [Start from a template ▾]   [Start from blank]            │
└────────────────────────────────────────────────────────────────┘

Getting started                                            1/7
  ✓ Create your workspace
  ▸ Draft your first agent
    Hear it — run a test call in your browser
    Review the transcript
    Connect a carrier (Twilio / Exotel)
    🔒 Register for DLT           (India · required before live SMS)
    🔒 Put the agent on a number and make a real call
```

Two deliberate differences from Retell:

- **DLT is a checklist step, gated.** For an India-first BFSI product, a customer who reaches "make
  a real call" without DLT approval hits a legal wall. Retell has no concept of this. Holos already
  has the whole pipeline — surface it in the path rather than hiding it under `/sms-registration`.
- **The locked steps state *why* they're locked**, not just that they are.

The checklist needs a `tenant_onboarding_step` table and a `GET/PUT /api/v1/tenants/{id}/onboarding`
endpoint. Steps derive from real state where possible (an agent exists → step 2 done) so it can
never disagree with reality.

### 3.2 Then, in order

| Step | Surface | Uses what exists | Needs building |
|---|---|---|---|
| 1. Draft the agent | Home | `AgentController`, `AgentType` | URL scrape → prompt; template library |
| 2. **Hear it** | Agent editor test panel | — | Web test call + Test LLM. **Highest-leverage single item on this list** |
| 3. Review transcript | `/operations` | `CallHistoryController` transcript | Link it from the checklist |
| 4. Tune voice & words | Agent editor | — | **Voice + language + model fields on `AgentVersion`** |
| 5. Connect carrier | `/console` | `TenantTelephonyCredentialController` | Already done |
| 6. DLT | `/sms-registration` | `TenantDltRegistrationController` | Already done — just link it |
| 7. Go live | `/console` | `NumberProvisioningController` + promote to `PRODUCTION` | Already done |
| 8. Improve | `/operations` | QA + post-call + A/B `trafficPercentage` | Analytics charts; alerting |

### 3.3 Navigation to match

Holos's unified product nav is currently a flat nine. Regroup it the way the work actually splits:

```
BUILD     Agents (Setup) · Knowledge · Agent builder
DEPLOY    Phone numbers · Campaigns · SMS / DLT
DATA      Calls · Contacts
MONITOR   Operations · Quality · Analytics
SYSTEM    Integrations · Settings · Billing
```

### 3.4 What I would build first

If only three things get built, build these — they are the ones that convert a signup into a call:

1. **The in-editor test call.** Today a Holos customer cannot hear their agent without provisioning
   a number and a carrier. That is the single biggest drop-off in the funnel, and it is the one
   Retell removes at minute two.
2. **Voice, language and model on `AgentVersion`.** Without these the agent is not configurable in
   the way any buyer will expect, and no amount of UI polish compensates.
3. **The onboarding checklist**, with DLT in it. Cheap to build, and it converts an empty console
   into a path.

The AI copilot is the most impressive thing in the video and the most expensive to copy. It is
worth doing — but after the three above, not before, because it mostly accelerates a path that has
to exist first.

---

## 4. The open questions, now answered

Resolved on 2026-08-21 from Retell's public pricing page, their documentation index
(`docs.retellai.com/llms.txt`, 58k chars), and their logged-out auth screens. The Chrome extension
was not connected, so the signed-in dashboard was not reachable — but every one of these four was
answerable without it, and the auth question is actually better answered logged out.

### 4.1 Pricing — answered in full

The on-screen `$0.115/min` decomposes exactly as their calculator does, which validates the
frame reading: **LLM $0.045 (GPT 4.1) + Retell Voice Infra $0.055 + TTS $0.015 = $0.115**.

| | |
|---|---|
| Headline | **$0.07–$0.31/min** voice · **$0.002+/msg** chat · $0 platform fee |
| Free tier | $10 credit · 20 concurrent calls · first 10 knowledge bases · first 100 QA minutes |
| Voice infra | $0.055/min (always) |
| TTS | Retell / MiniMax / Fish / Cartesia / OpenAI $0.015 · **ElevenLabs $0.040** |
| LLM (standard → fast) | GPT 5.5 $0.16→$0.32 · GPT 5.4 $0.08→$0.16 · GPT 4.1 $0.045→$0.0675 · Claude 5 Sonnet $0.08 · GPT 5 nano $0.003→$0.006 · Gemini 2.5 Flash Lite $0.006 |
| Telephony | $0.015/min incl. **India (Twilio)** and **India (Telnyx)** · **free on custom SIP** |
| Add-ons | Knowledge Base +$0.005/min · Batch Call +$0.005/dial · **Branded Call +$0.10/call** · Denoising +$0.005 · Guardrails +$0.005 · **PII removal +$0.01/min** · AI QA $0.10/min · SMS $0.01/msg |
| Subscriptions | Number $2/mo · SMS $20/mo · **Concurrency $8/concurrency/mo** past 20 · KB $8/mo past 10 · Verified number $10/mo |

Billing is per-second with no per-call rounding; the agent fee stops on transfer while telephony
continues; silence and hold **are** billed because STT stays active.

**What this means for Holos.** Retell's per-minute price is almost entirely pass-through
(LLM + TTS + telephony) over a fixed **$0.055/min platform margin**. That is the number to price
against, and it is knowable.

### 4.2 Agent Handbook — neither docs nor a per-agent artifact

It is a library of **toggleable prompt presets**, each with a published token cost, in three
groups:

- **Personality & Tone** — Default Tone (Professional, ~480 tok, *on by default*), Natural Filler
  Words (~100), High Empathy (~70)
- **Accuracy & Format** *(voice only)* — Echo Verification (~190), NATO Phonetic Alphabet (~190),
  Speech Normalization (~910), Smart Matching (~110)
- **Trust & Safety** — AI Disclosure When Asked (~30, *on by default*), Scope Boundaries (~60)

This is the cheapest high-value idea in the whole teardown for Holos to copy: encoded prompt
best-practice as a toggle, with the token cost shown on hover so the user sees what it costs.
"AI Disclosure When Asked" being **on by default** is also a compliance posture worth adopting.

### 4.3 The thin pages, filled in

- **Phone Numbers** — buy Retell-managed US/CA numbers, or bring your own over SIP from Twilio,
  Telnyx, Vonage, **Avaya Aura, Genesys Cloud and Five9** (contact-centre integrations Holos has
  no equivalent for). Custom inbound/outbound SIP headers. Pickup-rate products: business profile
  → **verified phone number** → **branded calling**, with a rejection-handling flow.
- **Contacts** — records keyed by phone number, custom contact fields, post-call analysis mapped
  onto contact fields, two-way CRM sync, and **persistent contact memory** so the agent recalls
  preferences and past issues across calls.
- **Knowledge Base** — URLs, documents and custom text, plus **query-rewrite instructions** to
  tune retrieval. Holos has ingest and search but no retrieval tuning.
- **Live Monitoring** — follow the live transcript, **listen in silently**, **take over from the
  agent mid-call**, or end it. Holos's `LiveCallController` exposes read-only state; barge-in by a
  human supervisor does not exist.
- **Integrations** — Salesforce (OAuth client credentials) and HubSpot (private app), two-way
  contact sync, call logging, **outbound calls triggered from HubSpot workflows**, and Cal.com
  booking as an in-call tool.

Also found, and absent from Holos: a **website widget** (chat / voice / callback in one script
tag), **SMS send and receive**, a **CLI**, an **MCP server**, TTS fallback on provider outage, and
custom LLM over WebSocket.

### 4.4 Auth — Auth0 universal login

`dashboard.retellai.com` redirects to `auth.retellai.com/u/login/identifier`. Confirmed by loading
it logged out:

- **Identifier-first**: "Work Email address" only, password on a later step
- **Work email** wording — consumer domains are discouraged, and it pairs with the firmographic
  autocomplete seen at 0:10
- **reCAPTCHA** on both login and signup
- **Continue with Google**
- Signup is the same screen retitled *"Create Your Account"*

So the recording opens at the workspace step because Auth0 handled identity before the app loaded.
There is no bespoke Retell login page at all.

**For Holos:** the sign-in built in this branch is a bespoke form against Spring Security. Retell
outsources identity entirely. Worth noting that Holos's per-tenant SSO already exceeds what Retell
gives non-enterprise customers.

---

## 5. What changed in this document

| Date | Change |
|---|---|
| 2026-08-20 | First version, from the recording alone. |
| 2026-08-21 | **Corrected**: Retell does have A/B testing, version comparison and environment tags — the earlier "Retell does not have" claim was drawn from absence in the video and was wrong. Verified DLT gap stands. Added §4 answers, and the finding that PII redaction / retention / RBAC / SSO are Enterprise-only at Retell. |

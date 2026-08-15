# Retell AI Teardown → India-First Build Spec

A page-by-page analysis of retellai.com (August 2026), decomposed into buildable layers, then
re-derived for an **India-first** product with global expansion later.

Scope note: this maps **capability, architecture and business model**, which is normal competitive
engineering. Their marketing copy, visual design, brand and code are theirs — none of that is
reproduced here.

FX used throughout: **₹88 = $1**. Cost figures marked *(est.)* are reasoned estimates, not quotes.

---

## Part I — What Retell Is

### 1. Site map

| Group | Pages |
|---|---|
| **Features** | `/features/*` — knowledge-base, post-call-analysis, ai-qa, batch-call, book-appointments, call-transfer, branded-call-id, navigate-ivr, verified-phone-numbers |
| **Use cases** | receptionists, lead-qualification, ai-auto-dialer, dispatch-service |
| **Job-title SEO** | ai-answering-service, ai-appointment-setter, ai-customer-service, ai-ivr, ai-telemarketing |
| **Industries** | healthcare, financial-services, insurance, logistics, retail, travel-hospitality, home-services, debt-collection |
| **Integrations** | twilio, vonage, hubspot, go-high-level, make, n8n |
| **Comparisons** | vs vapi, bland, sierra, synthflow, thoughtly, decagon |
| **Proof / commercial / dev / company** | customers, case studies, pricing, enterprise-plan, partners, affiliate, docs, community, status, changelog |

**~60% of the site is SEO surface** — one page per job title, per industry, per competitor name. The
site shape *is* the acquisition engine for a self-serve product.

### 2. The product, in eight layers

1. **Real-time voice orchestration** — STT→LLM→TTS, ~600ms, proprietary turn-taking model
2. **Agent definition** — single-prompt *or* node-based visual flow; versioning with staging/prod
   tags, parallel drafts, one-click promotion, A/B testing
3. **Function calling** — preset (book, transfer, DTMF, SMS, end) + custom webhooks, live mid-call
4. **Knowledge base (RAG)** — URL / full-site crawl / PDF / DOCX / text, auto-sync, sub-100ms claim
5. **Telephony** — SIP trunking, branded call ID, verified numbers, uncapped batch calling, warm
   transfer, outbound IVR navigation via DTMF
6. **Post-call intelligence** — typed extraction (boolean / text / number / selector), AI QA on
   **sampled** calls with weighted rubrics, live monitoring with sentiment
7. **Channels & integrations** — voice, chat, SMS, API; HubSpot + Salesforce two-way sync; Node and
   Python SDKs; MCP server; ChatGPT app
8. **Enterprise** — SOC 2 I & II, HIPAA + BAA, GDPR, SSO, RBAC, PII redaction, on-prem

### 3. Their pricing — unbundled pass-through

Their own layer is stated plainly at **$0.055/min**; everything else is components at near cost.

| Component | Price | ₹/min |
|---|---|---|
| Retell voice infrastructure | $0.055/min | ₹4.8 |
| Telephony (US, Twilio) | $0.015/min | ₹1.3 |
| TTS (Retell/Minimax/Fish/Cartesia/OpenAI) | $0.015/min | ₹1.3 |
| TTS (ElevenLabs) | $0.040/min | ₹3.5 |
| LLM — GPT 5.5 | $0.16/min | ₹14.1 |
| LLM — GPT 5.4 / Claude 4.6 & 4.5 Sonnet | $0.08/min | ₹7.0 |
| LLM — GPT 4.1 | $0.045/min | ₹4.0 |
| LLM — budget tier | from $0.003/min | ₹0.3 |

Add-ons: KB $0.005/min or $8/mo per base · branded calls $0.10/call · denoising $0.005/min · **PII
removal $0.01/min** · **AI QA $0.10/min** · concurrency $8/mo each beyond 20 · verified number
$10/mo. Free tier $10 credit, 20 concurrent.

Headline **"$0.07–$0.31/min"** — the floor is reachable only on a budget model; realistic blended
lands **$0.12–0.20/min = ₹10–18/min**.

---

## Part II — The India Reality Check

### 4. The number that reframes everything

**A fully-loaded domestic Indian voice agent costs roughly ₹4–7/min *(est.)*.**

Working it: ₹18,000–30,000/month salary, ×1.5–2 fully loaded (supervision, facilities, attrition,
telephony) → ₹30,000–50,000/month. At 22 days × 8h with ~65% talk-time utilisation ≈ 6,500–7,000
productive minutes/month. That lands **₹4.5–7/min**.

**Retell's blended price is ₹10–18/min. That is two to three times the cost of the human being it
replaces.**

In the US the comparison runs the other way — a US agent costs $25–35/hour ≈ $0.55/min, so Retell at
$0.15/min is a 70% saving and sells itself. **In India the identical product is a cost increase.**

This single fact invalidates a straight price transplant, and it cascades into architecture:

> To beat an Indian human agent you need to land at **₹2–4/min all-in**, which is **$0.023–0.045/min
> — below Retell's advertised floor**, not near it.

### 5. Why your existing architecture is the answer to that

Retell runs **an LLM on every turn**. That is the single largest line in their cost stack — ₹4–14/min
of a ₹10–18 total.

Holos does not. The architecture already built is:

- `IntentClassifier` — deterministic keyword matching, ₹0/min
- `LifecycleWorkflow` — typed, coded conversation paths, ₹0/min
- `IntentInferenceGateway` — LLM as **fallback**, with `CARD_BLOCK`, `BILL_PAYMENT` and
  `FRAUD_REPORT` excluded from its vocabulary entirely
- `ToolAuthorizationService` — deterministic gate; the model proposes, never authorises

This was built as a **safety** property. In the Indian market it is also an **economic** one. A call
that resolves through `BillEnquiryWorkflow` — the highest-volume utility call there is — invokes no
LLM at all. Its marginal cost is STT + TTS + telephony.

**Estimated Indian cost stack** *(est., needs benchmarking)*:

| Component | Choice | ₹/min |
|---|---|---|
| Telephony | Exotel / Ozonetel / Airtel IQ domestic | ₹0.40–0.80 |
| STT | AI4Bharat IndicASR self-hosted, or Sarvam | ₹0.30–0.80 |
| TTS | Sarvam Bulbul v3, or IndicTTS self-hosted | ₹0.40–1.00 |
| LLM | **₹0 on deterministic paths**, small model on fallback | ₹0–2.00 |
| Your infrastructure | | ₹0.50–1.00 |
| **Total** | | **₹1.60–5.60/min** |

Deterministic-heavy traffic lands near the bottom of that band — **under the human cost line**. That
is the whole business case, and it is a direct consequence of an architectural decision already made.

**Do not replicate Retell's LLM-per-turn architecture.** It is the one part of their design that is
actively wrong for this market.

### 6. Your competitors are not Retell and Vapi

India-first means a different competitive set entirely:

| Company | Position | Relevance |
|---|---|---|
| **[Gnani.ai](https://gnani.ai)** | Bangalore, enterprise-only, custom pricing. ~30M conversations/day. 40+ languages, 12+ Indian, mid-sentence code-switching. HDFC Bank, Airtel, Tata Motors | **The real incumbent.** Regulated-industry depth is exactly your target |
| **[Yellow.ai](https://yellow.ai)** | Voice + chat + email + WhatsApp, large enterprise, multi-region | Broadest surface, weaker voice depth |
| **[Skit.ai](https://skit.ai)** | Formerly Vernacular.ai; now collections-focused, US-leaning | Vacated some of the Indian market |
| **Haptik** (Jio) | Conversational AI, chat-first heritage | Distribution via Jio |
| **Ozonetel / Exotel / MyOperator** | CPaaS moving *up* into voice AI | **Both channel and threat** — they own the telephony you need |

Retell and Vapi are barely present in Indian enterprise. Your `/comparisons/*` pages should target
Gnani and Yellow.ai, not Vapi.

**Where the incumbents are weak, and you are not:**

- **They are enterprise-only with custom pricing.** Gnani explicitly does not serve self-serve or
  SMB. There is no Indian equivalent of Vapi's self-serve motion. That gap is real.
- **None of them lead with deterministic safety.** Your tool-authorization gate, typed workflows and
  never-persist-OTP redaction are a stronger regulated-industry story than "we have an LLM."
- **DPDP is nine months from deadline** and everyone is retrofitting. You would be compliance-native.

### 7. Telephony — where "replicate Retell" is actively wrong

Their telephony layer does not transfer. India's is a different regulated system:

**Providers.** Exotel, Ozonetel, Knowlarity (Gupshup), MyOperator, Servetel/Acefone, Airtel IQ, Tata
Communications, Jio. Twilio is a minor player. Your existing **Exotel adapter is the correct choice**
and Twilio is the secondary.

**Number series — a hard legal constraint.** Under TRAI/DoT rules:
- **`1600xx`** — reserved for *service and transactional* calls by RBI / SEBI / IRDAI / PFRDA
  regulated entities and government-to-citizen communication. Introduced May 2025. **Cannot be
  tagged, blocked or filtered by caller-ID apps.**
- **`140xx`** — reserved for *promotional* calls. Blockable via DND.

This is materially better than Retell's "Branded Call ID" — a `1600` number is a **regulator-backed
trust signal that cannot be spam-labelled**. You do not need to build branded calling; you need to
support the number series and help customers get onto it.

**DND / TCCCPR is a hard stop on the outbound catalogue.** Retell sells `/ai-telemarketing` and
`/use-cases/ai-auto-dialer`. In India unsolicited promotional calling into DND-registered numbers is
illegal, and telemarketers must be registered. **Do not replicate the telemarketing and auto-dialer
pages.** The compliant outbound surface is: transactional/service calls to existing customers on
`1600`, collections, and consented campaigns.

**DLT registration** (headers and templates on the blockchain-based registry) governs commercial
messaging and must be handled for any SMS channel.

### 8. Language is the wedge

India is not English-first, and this is where a straight Retell clone fails hardest and where the
opportunity is largest.

- **Code-switching is the default**, not an edge case. "Mera bill kitna aaya hai?" mid-English is
  normal speech, and a monolingual pipeline breaks on it.
- **Telephony audio is worse.** [AI4Bharat](https://ai4bharat.org) IndicASR reports Hindi WER
  ~12–18% clean but **22–30% on telephony audio** — and 8kHz phone audio is your entire product.
- **The model layer exists and is Indian.** [Sarvam AI](https://www.sarvam.ai) trained Bulbul v3 from
  scratch on Indian speech across 11 languages with native Hinglish code-switching and 35+ speakers.
  AI4Bharat covers 22 languages open-source. **Bhashini** (government) is a further option.

Two consequences:

1. **This is a moat, not a feature.** Retell and Vapi cannot easily follow you here; Gnani already
   has. Language depth is the price of entry against the real incumbent.
2. **Your `SpokenNumbers` work already anticipated it.** Handling "four double eight zero" is exactly
   the class of problem that multiplies across languages — Hindi digit words, mixed-script numerals,
   regional counting. That utility becomes a per-language component.

**High WER on telephony audio also argues for your architecture.** Deterministic intent matching over
a noisy transcript degrades more gracefully than an LLM confidently acting on a mistranscription — and
your confirmation gate catches what neither does.

### 9. Compliance and payments

**Compliance** — the [data-access-compliance.md](data-access-compliance.md) stack, not Retell's:

| Retell | India equivalent |
|---|---|
| HIPAA + BAA | ABDM / DISHA for health; **not** HIPAA |
| SOC 2 Type II | **CERT-In empanelled VAPT**, 6-monthly (mandatory for power sector) |
| GDPR | **DPDP Act 2023 + Rules 2025**, full compliance 13 May 2027 |
| — | Sector: RBI (BFSI), IRDAI (insurance), TRAI (telecom), CEA (power) |

Retell's compliance moat **does not transfer** — which is good for you.

**Payments** — cards are not the rail. **UPI** dominates consumer payment and **BBPS** is the
utility-bill rail, which is directly on the path you are already building. Note RBI payment-data
localisation. Your `MockBillerClient` should target BBPS, not a card processor.

---

## Part III — Build Plan

### 10. What transfers, what does not

| Retell layer | India-first verdict |
|---|---|
| Voice orchestration, turn-taking | ✅ **Copy the goal** — but tune on 8kHz Indian telephony audio |
| Agent builder (visual flow) | ✅ **Copy** — your `LifecycleWorkflow` is already what it compiles to |
| Post-call analysis | ✅ **Copy directly** — typed extraction is right anywhere |
| Knowledge base / RAG | ✅ **Copy**, but multilingual retrieval |
| Agent versioning | ✅ **Copy directly** |
| Component pricing model | ⚠️ **Copy the structure, not the numbers** — must land ₹2–4/min |
| LLM-per-turn architecture | ❌ **Reject** — kills the unit economics. Deterministic-first |
| Twilio/Vonage telephony | ❌ **Replace** — Exotel/Ozonetel/Airtel IQ |
| Branded Call ID | ❌ **Replace** — `1600` series is stronger and regulator-backed |
| Telemarketing / auto-dialer | ❌ **Drop** — DND/TCCCPR makes it non-compliant |
| SOC 2 / HIPAA | ❌ **Replace** — DPDP + CERT-In VAPT |
| PII redaction as paid add-on | ❌ **Reject** — yours is architectural; make it a differentiator, free |
| English-only pipeline | ❌ **Replace** — multilingual + code-switching is the wedge |
| SEO page engine | ✅ **Copy the tactic**, Indian keywords and competitors |

### 11. Gap analysis against Holos, India-weighted

**Already built ✅** — turn-taking/barge-in · Exotel + Twilio + OpenAI Realtime adapters ·
deterministic tool-authorization gate (*stronger than Retell*) · typed workflow lifecycle ·
transcript redaction (*free vs their $0.01/min*) · evaluation/scenario harness · multi-tenancy ·
tamper-evident audit outbox · per-tenant policy layer.

**Missing ❌**, ranked for an India-first sale:

| Gap | Effort | Why it ranks here |
|---|---|---|
| **Metering & billing** | 3–4 wk | Cannot charge without it; margins are thin so accuracy matters more here than in the US |
| **Multilingual + code-switching** | 8–12 wk | **The wedge.** Table stakes against Gnani |
| **Dashboard / console** | 8–12 wk | The product *is* the console for an ops buyer |
| **Post-call analysis** | 2–3 wk | Table stakes, cheap to build |
| **Knowledge base / RAG** | 4–6 wk | Every buyer asks; must be multilingual |
| **Agent builder UI** | 10–16 wk | Backend exists; frontend + compiler |
| **Agent versioning** | 3–4 wk | Already flagged not-started in the delta doc |
| **`1600`/`140` series support** | 2–3 wk + carrier | Regulatory unlock for BFSI/government |
| **DPDP + CERT-In VAPT** | 6–10 wk, ₹2–5L | Gates the enterprise sale |
| **BBPS integration** | 4–6 wk | Real payments on the utilities path |
| **Batch/outbound campaigns** | 3–4 wk | Consent-scoped only |
| **CRM sync** | 4–6 wk | Zoho and LeadSquared before HubSpot/Salesforce |
| **AI QA** | 4–5 wk | Sampled, as they do |
| **WhatsApp channel** | 3–4 wk | **Bigger than SMS in India** — not on Retell's list at all |
| **Self-serve signup + payment** | 3–4 wk | UPI/Razorpay, not Stripe cards |
| **SEO engine** | ongoing | Indian keywords, Gnani/Yellow comparisons |

### 12. Build order

**Stage 1 — Chargeable (6–8 wk).** Metering (per-minute, per-component, per-tenant), post-call
analysis, read-only console: call list, transcript, outcome, cost. Turns a working agent into a
product with an invoice.

**Stage 2 — Indian-language depth (8–12 wk).** Sarvam or AI4Bharat STT/TTS behind your existing port
pattern, disabled-by-default with a mock. Hindi + English + code-switching first, then Tamil/Telugu/
Marathi/Bengali by customer pull. Extend `SpokenNumbers` per language. **This is the wedge — do it
before the builder UI.**

**Stage 3 — Compliance + telephony unlock (6–10 wk, parallel).** DPDP DPA, CERT-In VAPT, `1600`
series support. Unblocks BFSI and government.

**Stage 4 — Self-serve (6–8 wk).** Signup, Razorpay/UPI billing, API keys, public REST API, docs.
Attacks the gap the Indian incumbents leave open — none of them serve SMB self-serve.

**Stage 5 — Knowledge base + versioning (7–10 wk).**

**Stage 6 — Agent builder UI (10–16 wk).**

**Stage 7 — Global (later).** Only after Indian revenue. Global means: swap telephony to Twilio, add
SOC 2 + HIPAA, English-first defaults. The architecture already supports it — the ports exist. **The
sequencing matters: India-first buys you an architecture that is cheap and multilingual, which then
travels. US-first would have bought an architecture that is expensive and monolingual, which does
not.**

### 13. The honest read

**Full replication of Retell is 18–24 months for a team.** Solo in nine months it is not reachable,
and a plan that assumes otherwise fails.

But India-first changes what "enough" means:

- **You do not need most of it.** Telemarketing, auto-dialer, branded calling, SOC 2, HIPAA, Twilio,
  ElevenLabs — all either non-compliant, superseded, or irrelevant here. That is a meaningful
  fraction of their surface you can simply not build.
- **You have the expensive half.** The governance core is what takes longest to retrofit and is where
  Retell is weakest relative to what Indian regulated buyers ask for.
- **Your architecture is an economic moat here, not just a safety one.** Deterministic-first is the
  only way to land under the ₹4–7/min human cost line. Retell literally cannot follow you down
  without rebuilding.
- **Your vertical choice is already right.** Discoms are Indian, high-volume, regulated, and
  underserved.

**Realistic nine-month target: Stages 1–3 (~20–30 weeks) plus one paying discom.** That is a
metered, multilingual, DPDP-compliant voice agent live on Indian telephony in a regulated vertical —
narrower than Retell, and defensible in a market Retell does not serve.

The risk to name plainly: **Gnani.ai already occupies this position** with 30M conversations/day and
HDFC/Airtel logos. The opening is not "better voice AI for Indian enterprise" — it is the SMB and
mid-market self-serve tier that every Indian incumbent has left empty because they all sell
enterprise-only with custom pricing.

---

Sources: [MyOperator — Voice AI agents India 2026](https://myoperator.com/blog/top-10-voice-ai-agents-india-2026) ·
[SCC Online — TRAI 1600/140 clarification](https://www.scconline.com/blog/post/2026/07/18/trai-clarifies-1600-and-140-series-number-framework/) ·
[Medianama — designated number series](https://www.medianama.com/2026/07/223-trai-releases-clarification-designated-promotional-transactional-number-series/) ·
[Sarvam AI TTS](https://www.sarvam.ai/text-to-speech) ·
[Caller Digital — open-source Indian voice AI](https://caller.digital/blog/open-source-voice-ai-india-sarvam-ai4bharat-bhasini-2026) ·
[SquadStack — AI voice agent companies India](https://www.squadstack.ai/voicebot/top-ai-agent-companies-in-india)

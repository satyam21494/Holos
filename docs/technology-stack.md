# Technology Stack — Cost, Latency, Experience

Every layer of a Retell-class voice platform, chosen for **India-first economics**: target ₹2–4/min
all-in, sub-700ms perceived response, and conversation quality that survives 8kHz telephony audio and
code-switching.

FX: ₹88 = $1. Figures marked *(est.)* are reasoned estimates needing benchmarking, not quotes.

Companion docs: [retell-replication-spec.md](retell-replication-spec.md) (what to build) ·
[data-access-compliance.md](data-access-compliance.md) (what gates a sale).

---

## 0. The three decisions that dominate everything else

Before any vendor choice. These four levers move cost and latency by multiples; vendor selection
moves them by percentages.

| Decision | Impact | Verdict |
|---|---|---|
| **Cascaded vs speech-to-speech** | 3–10× cost | **Cascaded** (STT→LLM→TTS). Speech-to-speech (OpenAI Realtime) is expensive, opaque, and unlocalisable to Indian languages |
| **LLM per turn vs deterministic-first** | 2–5× cost | **Deterministic-first** — already built. This is the moat |
| **Host in India vs US** | ~200ms RTT | **India.** Mumbai↔Virginia round trip is ~200ms; you cannot hit 600ms total with a US model call. *Latency requirement, not just compliance* |
| **Self-host vs API** | 5–10× at scale | **API until ~150k min/month, then self-host.** Math in §4 |

**The single most important number in this document:** Mumbai↔us-east-1 RTT is ~200ms. Any
architecture that crosses that boundary mid-turn has already spent a third of its latency budget on
geography.

---

## 1. Where the 600ms actually goes

You cannot optimise what you have not attributed. A cascaded turn, measured from *caller stops
speaking* to *first audio out*:

| Stage | Typical | Achievable | Notes |
|---|---|---|---|
| **Endpointing / turn detection** | 200–700ms | **50–300ms** | **Usually the largest single chunk, and it is a tuning decision, not a vendor one** |
| Final STT flush | 50–200ms | 30–80ms | Near-zero if genuinely streaming |
| LLM time-to-first-token | 150–600ms | **0ms on deterministic paths** | Your architecture's advantage |
| TTS time-to-first-byte | 40–200ms | 40–90ms | Cartesia/Kokoro class |
| Network + jitter buffer | 50–150ms | 40–80ms | Colocation dependent |
| **Total** | 500–1800ms | **~400–600ms** | |

### The five optimisations that matter

1. **Semantic turn detection.** Do not wait a fixed 500ms of silence. A small model predicting
   "has this person finished their thought?" saves 200–400ms on every turn. Both Pipecat and LiveKit
   Agents ship this. **Biggest single latency win available.**
2. **Speculative LLM start.** Begin generating on the partial transcript; discard if they keep
   talking. Trades tokens for latency — cheap when most turns are deterministic anyway.
3. **Sentence-chunked streaming TTS.** Emit audio for sentence one while generating sentence two.
   Turns TTS latency into TTS *first-sentence* latency.
4. **Prefix caching.** A voice agent's system prompt is byte-identical every turn. SGLang's
   RadixAttention (self-hosted) or provider prompt caching cuts both cost and TTFT substantially.
5. **Colocation.** Everything in Mumbai — ideally the same DC. See §0.

### Experience levers (separate from latency)

Perceived quality is not the same as measured latency:
- **Backchannels** — "haan", "hmm", "ji" while listening. Cheap, disproportionate effect.
- **Thinking fillers** — "let me check that for you" covers a slow tool call. Your workflows already
  have natural points for this.
- **Graceful barge-in** — already built (`TurnCoordinator`).
- **Interruption recovery** — resume mid-sentence rather than restarting the utterance.

---

## 2. Media transport and orchestration

| Option | Verdict |
|---|---|
| **[LiveKit Agents](https://github.com/livekit/agents)** | **Strongest production choice.** Built on the LiveKit WebRTC media server, so session state, reconnection, barge-in and transport come from the RTC layer rather than being retrofitted. **Native SIP.** Self-hostable. Python/Node |
| **[Pipecat](https://github.com/pipecat-ai/pipecat)** (Daily) | Python-first STT→LLM→TTS pipeline, LLM-based turn detection, ultra-low-latency frame handling. Slightly larger community (~13.4k vs ~11.4k stars, Jul 2026). Lighter to start, less infrastructure |
| **[Jambonz](https://jambonz.org)** | Open-source CPaaS, explicitly a self-hostable Twilio alternative. Strong if you want to own SIP termination |
| **FreeSWITCH / Asterisk** | Battle-tested SIP. FreeSWITCH more programmable. Heavy operational burden |
| **Your current Java WebSocket path** | **Works. Do not throw it away.** |

**Recommendation:** keep the Java media path for now. Adopt **LiveKit Agents** when you need native
SIP trunking (Stage 3 in the build plan) — it gives you SIP, WebRTC, reconnection and semantic turn
detection for free, which is 8–12 weeks of work you do not do.

**Do not rewrite in Rust or Go.** Your latency budget is dominated by model inference, not runtime.
Java 21 with generational ZGC has sub-millisecond GC pauses and you already have virtual threads
enabled. The JVM is not your bottleneck and a rewrite is nine months you do not have.

---

## 3. Telephony (India)

| Layer | Choice |
|---|---|
| **Primary CPaaS** | **Exotel** (adapter already built) · Ozonetel · Knowlarity/Gupshup · Airtel IQ · Tata Communications |
| **Secondary** | Twilio — minor in India, keep for global later |
| **Number series** | **`1600xx`** for BFSI/government transactional (cannot be spam-tagged) · `140xx` promotional, DND-blockable |
| **Self-hosted SIP** | Jambonz or FreeSWITCH + raw SIP trunks from a licensed Indian carrier — materially cheaper per minute at volume, but adds regulatory and ops burden |

**Cost:** Indian domestic termination runs roughly **₹0.30–0.80/min** *(est.)* via CPaaS, versus
Twilio US at $0.015 (₹1.3). Raw SIP trunking at volume goes lower still.

**Codec note:** Indian PSTN is 8kHz G.711/G.729. Every model you pick must be evaluated on **8kHz
narrowband telephony audio**, not 16kHz studio samples. Benchmarks on clean audio will mislead you by
a wide margin — see §5.

---

## 4. The self-host crossover — do the math before buying GPUs

Indian GPU cloud, on-demand *(Aug 2026)*:

| GPU | ₹/hour | Provider |
|---|---|---|
| L4 | ₹50–80 | E2E, Cyfuture, getInfra |
| A100 40GB | ₹180–250 (E2E from ₹249, Cyfuture ₹219) | E2E, Yotta |
| H100 | ₹350–500 on-demand; E2E lists from $1.80/hr (~₹158) on committed terms | E2E, Yotta Shakti |

Spot and reserved capacity discount 30–70%. **[E2E Networks](https://www.e2enetworks.com) is
MeitY GI Cloud (Meghraj) empanelled** — the one that matters for government and PSU discom deals.
**Yotta Shakti** runs Tier IV in Navi Mumbai.

### The crossover calculation

One L4 at ₹65/hr serving ~30 concurrent streaming-ASR sessions:

```
1 GPU-hour = 30 concurrent × 60 min = 1,800 call-minutes
₹65 ÷ 1,800 = ₹0.036 per call-minute   (at full utilisation)
```

Against a hosted STT API at roughly ₹0.30/min, self-hosting is **~8× cheaper at full utilisation** —
and *more expensive* below ~12% utilisation.

```
Breakeven ≈ ₹47,000/month (1 L4, 24×7) ÷ ₹0.30/min ≈ 156,000 call-minutes/month
```

> **Decision rule: use APIs below ~150,000 minutes/month. Self-host above it.**
> At 150k min/month you are already a real business. Buying GPUs before that is a classic
> pre-revenue money sink — and it converts a variable cost into a fixed one exactly when you can
> least afford fixed costs.

---

## 5. Speech-to-text

| Option | Type | India fit | Notes |
|---|---|---|---|
| **[Sarvam](https://www.sarvam.ai/speech-to-text) Saarika** | API | ★★★★★ | Indian languages, code-switching native |
| **[AI4Bharat](https://ai4bharat.org) IndicConformer / IndicWhisper** | Open | ★★★★★ | 22 languages, self-hostable, free weights |
| **Bhashini** | Gov API | ★★★★ | Government-backed, good for PSU deals |
| **Deepgram** | API | ★★ | Excellent streaming and latency, weak Indian language coverage |
| **faster-whisper** (CTranslate2) | Open | ★★★ | 4× faster than vanilla Whisper; not natively streaming — needs VAD chunking |
| **NVIDIA Parakeet / Canary** | Open | ★★ | Very fast, English-strong |

**The number that should govern this choice:** AI4Bharat reports Hindi WER **~12–18% clean but
22–30% on telephony audio**. Your entire product is telephony audio. **Assume roughly one word in
four is wrong** and design for it.

This is a second argument for deterministic-first: keyword intent matching over a noisy transcript
degrades far more gracefully than an LLM confidently acting on a mistranscription — and your
confirmation gate catches what neither does. A `SpokenNumbers`-style bounded extractor beats
free-text interpretation on a bad transcript every time.

**Recommendation:** Sarvam API to start (no infra, good Indian coverage). Move to self-hosted
IndicConformer past the §4 crossover.

---

## 6. Text-to-speech

| Option | ₹/min *(est.)* | Latency | India fit |
|---|---|---|---|
| **Sarvam Bulbul v3** | low | good | ★★★★★ — 11 languages, native Hinglish, 35+ speakers, emotion control |
| **AI4Bharat IndicTTS** | ~free self-hosted | medium | ★★★★★ |
| **Cartesia Sonic** | ~₹1.3 | **~40ms TTFB** | ★★ — best-in-class latency, weak Indic |
| **Kokoro** | ~free | fast | ★★ — tiny, excellent quality-per-parameter |
| **Piper** | **~free, CPU-only** | fast | ★★★ — runs without a GPU |
| **ElevenLabs** | ~₹3.5 | good | ★★ — best quality, worst cost. Retell's own premium tier |

**Recommendation:** **Sarvam Bulbul v3** for Indian languages. **Piper on CPU** for fixed prompts
("please hold", IVR menus, confirmations) — these are a large share of utterances and cost nothing to
synthesise on a CPU you are already paying for. Split your TTS by whether the text is dynamic.

---

## 7. LLM

Your architecture means this is a *fallback* cost, not a per-turn cost. That reframes the choice.

| Option | Use |
|---|---|
| **Nothing** | Deterministic path. ₹0. **Target the majority of turns here** |
| **Self-hosted small model** (Qwen 3, Llama 3.x 8B, Gemma) on **[vLLM](https://github.com/vllm-project/vllm)** or **[SGLang](https://github.com/sgl-project/sglang)** | Past the crossover. **SGLang's RadixAttention is the better fit** — voice agents repeat an identical system prompt every turn, which is exactly what it caches |
| **Sarvam-M** | Indian-language reasoning |
| **Groq / Cerebras** | When you need an LLM *and* sub-100ms TTFT. Genuinely differentiated on latency |
| **Together / Fireworks** | Cheap hosted open models, no infra |
| **Claude / GPT frontier** | Complex reasoning only. Price accordingly — see the Retell LLM table |

**Techniques that cut LLM cost hardest:** prefix caching (identical system prompt), constrained
decoding to a tiny schema rather than free text, and routing — small model first, escalate only on
low confidence.

---

## 8. Knowledge base / RAG

| Layer | Choice |
|---|---|
| **Vector store** | **pgvector.** You already run Postgres — do not add infrastructure for this. Qdrant later if filtering or scale demands it |
| **Embeddings** | **BGE-M3** — multilingual, strong on Indian languages, self-hostable. Or `jina-embeddings-v3` |
| **Chunking** | Semantic, with the source URL retained for citation |
| **Reranking** | `bge-reranker-v2-m3`, only if precision demands it |

**Latency:** Retell claims sub-100ms retrieval. pgvector with HNSW hits that comfortably at your
scale. **Retrieval is not your bottleneck; do not over-engineer it.**

---

## 9. Control plane — keep Java

**Do not rewrite.** Your Spring Boot control plane holds the actual moat: `ToolAuthorizationService`,
`LifecycleWorkflow`, tenant isolation, redaction, the audit outbox, the evaluation harness. That is
the expensive-to-retrofit half and it is done.

**The polyglot question.** The ML ecosystem is Python. Three options:

| Approach | Verdict |
|---|---|
| **A. All Java, models over HTTP** | **Do this now.** Zero new language burden, works today, locks you to API pricing |
| **B. Java control plane + Python media workers** (gRPC) | **Do this at the §4 crossover.** Unlocks self-hosting and the full Indian-language ecosystem |
| **C. Rewrite in Python** | **No.** Throws away the governance core |

Plan for B, but do not pay for it before volume justifies it.

---

## 10. Data stores

| Need | Choice | Why |
|---|---|---|
| Transactional | **PostgreSQL** | Already there. Correct |
| Session state | **Redis** | Already there |
| **Call analytics / QA** | **ClickHouse** | Postgres will not hold up for call-level analytics at volume. ClickHouse is 10–100× cheaper for this workload. Add at Stage 1 alongside metering |
| **Recordings** | **Cloudflare R2** | **Zero egress fees.** Recordings are large and egress is what kills voice-platform margins. Backblaze B2 second |
| Events | **Postgres outbox** (built) → **NATS JetStream** or Redpanda if needed | Kafka is heavy for a solo founder. You already have a working outbox |

⚠️ **R2 caveat:** DPDP permits cross-border transfer on a negative-list basis, so R2 is likely lawful
— but enterprise and PSU buyers will contractually demand India residency. Design the recording store
behind a port so the bucket is swappable per tenant.

---

## 11. Frontend

| Layer | Choice |
|---|---|
| Framework | **Next.js + React + TypeScript** |
| UI kit | **Tailwind + shadcn/ui** — fastest path to a console that does not look prototypal |
| **Agent builder** | **[React Flow](https://reactflow.dev)** |
| Data | TanStack Query + TanStack Table |
| Charts | Recharts, or visx for custom |
| Audio | wavesurfer.js for transcript-synced playback |

**React Flow is the highest-leverage single library on this list.** Retell's drag-and-drop flow
builder is a node graph editor; React Flow is that, production-grade and free. It plausibly turns the
16-week builder estimate into **6–8 weeks** — and your `LifecycleWorkflow` is already the typed graph
it compiles to.

---

## 12. Metering, billing, payments

**This is Stage 1 and it is on the critical path.** Thin margins mean metering accuracy matters more
here than it does for Retell.

| Layer | Choice |
|---|---|
| Usage metering | **[OpenMeter](https://openmeter.io)** or **[Lago](https://www.getlago.com)** — both open-source and purpose-built for usage-based billing. Do not hand-roll |
| Payments | **Razorpay** — UPI, cards, netbanking, subscriptions. Cashfree or PayU as alternates. **Not Stripe** |
| Bill payment rail | **BBPS** for the utilities path — not a card processor |

Meter **per-minute, per-component, per-tenant**, in the same shape as your cost stack, so gross
margin is computable per call rather than per month.

---

## 13. Observability and infrastructure

| Layer | Choice |
|---|---|
| Tracing/metrics | **OpenTelemetry** (already wired) |
| Backend | **[SigNoz](https://signoz.io)** — Indian, OTel-native, ClickHouse-backed, self-hostable. Or Grafana + Prometheus + Loki + Tempo |
| **Voice-specific** | Track per-turn: endpoint delay, STT latency + confidence, LLM TTFT, TTS TTFB, barge-in count, **and cost**. Generic APM will not surface these |
| Compute | **E2E Networks** (MeitY empanelled) · Yotta Shakti (Mumbai Tier IV) · AWS ap-south-1 / Azure Central India for the control plane |
| Orchestration | **Docker Compose → single-node k3s.** Not full Kubernetes. You are one person |
| CI/CD | GitHub Actions (already there) |

---

## 14. The recommended stack, concretely

**Now — Stages 1–3, no new infrastructure:**

```
Control plane    Java 21 / Spring Boot            (keep — the moat)
Telephony        Exotel primary, Twilio secondary (built)
STT              Sarvam Saarika API
TTS              Sarvam Bulbul v3 + Piper (CPU) for fixed prompts
LLM              none on deterministic paths; small hosted model on fallback
VAD/turn         Silero VAD + semantic turn detection
RAG              pgvector + BGE-M3
Analytics        ClickHouse
Recordings       Cloudflare R2 (per-tenant swappable)
Metering         OpenMeter
Payments         Razorpay
Console          Next.js + shadcn/ui + React Flow
Observability    OpenTelemetry → SigNoz
Hosting          AWS ap-south-1 or E2E (Mumbai)
```

**Estimated: ₹1.60–4.00/min** *(est.)*, under the ₹4–7/min human cost line.

**Later — past ~150k min/month:**

```
+ Python media workers (LiveKit Agents) over gRPC
+ Self-hosted IndicConformer STT + IndicTTS on E2E L4/A100
+ SGLang for the LLM fallback path with prefix caching
+ Native SIP via LiveKit or Jambonz
```

**Estimated: ₹0.80–2.00/min** *(est.)*.

---

## 15. What not to do

- **Do not rewrite the control plane** in Rust, Go or Python. Model inference is your bottleneck.
- **Do not buy GPUs before ~150k min/month.** Fixed costs before revenue.
- **Do not use speech-to-speech models** as the primary path — expensive, opaque, and they cannot be
  localised to Indian languages.
- **Do not host models outside India.** ~200ms RTT is a third of your budget, before compliance.
- **Do not benchmark on clean 16kHz audio.** Your product is 8kHz narrowband. Every model
  comparison must run on real telephony recordings or the numbers are fiction.
- **Do not adopt Kubernetes, Kafka, or a microservice split** yet. You are one person.
- **Do not hand-roll metering.** It is a solved problem and getting it wrong means wrong invoices.

---

Sources: [LiveKit Agents vs Pipecat comparison](https://www.evalgent.com/blog/pipecat-vs-livekit) ·
[Voice AI frameworks in production 2026](https://www.reactify-solutions.com/articles/voice-ai-agents-production-2026) ·
[GPU cloud pricing India 2026](https://www.spheron.network/blog/gpu-cloud-india-2026/) ·
[E2E Networks H100 pricing](https://www.e2enetworks.com/cloud-terms/gpu/h100-pricing-india) ·
[getInfra GPU pricing in INR](https://getinfra.cloud/cloud-gpus) ·
[Sarvam speech-to-text](https://www.sarvam.ai/speech-to-text) ·
[Open-source Indian voice AI](https://caller.digital/blog/open-source-voice-ai-india-sarvam-ai4bharat-bhasini-2026)

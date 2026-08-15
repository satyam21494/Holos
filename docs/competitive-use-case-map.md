# Holos Use-Case Map and Competitive Position

Voice use cases derived from what real consumer apps in each vertical actually do, and an honest
comparison against PolyAI, Vapi, and Retell.

Written August 2026. Competitor capabilities are from their public material on that date; treat them
as a snapshot, not a durable fact.

---

## The filter: what belongs on voice

Most of what these apps do is *screen* work. Browsing hotels by price band, comparing 40 telecom
plans, or picking from 2,000 lab tests is worse by voice than by app, and building it would be
building a slower app.

The voice-suitable slice is narrow and consistent across every vertical:

> **status · change · cancel · pay · report · book-a-known-thing · escalate**

Everything below is filtered through that.

---

## Use cases by vertical

Derived from the referenced app's own service catalogue. Marked ✅ where Holos has a real
implementation today.

### Hotels / travel — reference: MakeMyTrip, Booking.com

| Use case | Why voice |
| --- | --- |
| Booking lookup ("is my room confirmed?") | Caller has no app open, often mid-travel |
| Modify dates / room type / guest details | Structured change against a known booking |
| Cancel + refund status | The single highest-frequency travel support call |
| Late checkout, early check-in request | Simple, high-volume, resolvable without a human |
| Denied check-in / stranded guest | Deadline-driven, emotional, needs immediate human routing |
| In-stay requests (housekeeping, amenities) | Guest is in the room, phone in hand |
| Post-stay folio dispute | Needs verification and a case reference |

### Healthcare — reference: Practo, MediBuddy

| Use case | Why voice |
| --- | --- |
| Appointment book / reschedule / cancel | Highest-volume clinic call by a wide margin |
| Prescription refill request ✅ | Repetitive, rule-bound, high volume |
| Lab test booking + home collection slot | Slot-shaped, same pattern as appointments |
| Report availability / "are my results back?" | Read-only status, no clinical interpretation |
| **Cashless pre-authorisation (≥48h before admission)** | Deadline-driven with real financial consequence if missed |
| Network hospital / in-network provider check | Simple lookup, frequently asked |
| Symptom description → routing | Must route, never diagnose |

### Telecom — reference: MyJio, Airtel Thanks

| Use case | Why voice |
| --- | --- |
| Bill enquiry and payment | Recurring, high volume |
| Plan change / add-on / roaming pack | Structured change against a known account |
| Data balance and usage | Read-only, instant |
| Fault report with area-outage check ✅ | Mass-outage call spikes are the classic voice surge |
| SIM swap, port-in status, eSIM | Identity-sensitive; needs step-up |
| Installation / engineer visit booking | Slot-shaped |
| AutoPay setup and amount change | Recurring money instruction |

### Insurance — reference: Acko

| Use case | Why voice |
| --- | --- |
| First notice of loss ✅ | Caller is often shaken and at the scene |
| Claim status ✅ | Read-only; the most repeated post-claim call |
| Policy renewal | Deadline-driven, one-tap equivalent |
| Proof of insurance / policy document request | Trivial, high volume |
| Cashless vs reimbursement guidance | Rule-bound explanation |
| Roadside assistance dispatch | Urgent, location-driven |
| Network hospital / garage lookup | Simple lookup |

### Utilities — reference: Tata Power, Adani Electricity

| Use case | Why voice |
| --- | --- |
| Outage report ✅ | The definitive voice surge event |
| Outage status + restoration ETA ✅ | Callers arrive faster than any app can absorb |
| Meter reading submission ✅ | See channel note below |
| Bill enquiry, payment, payment plan | Recurring |
| New connection / solar / EV charger application | Intake, then handoff |
| Move-in / move-out / transfer | Structured lifecycle change |
| Safety hazard (gas, downed line) ✅ | Never a workflow — short-circuits to a human |

**Channel note.** Adani's meter submission is *"submit reading with photo."* Voice has no photo, so a
spoken reading cannot be verified the same way. That makes plausibility validation load-bearing, and
argues for flagging voice-submitted readings for spot-check rather than trusting them equally.

### Retail — reference: Amazon, Flipkart, Myntra

| Use case | Why voice |
| --- | --- |
| Order status / tracking ✅ | Highest-volume retail call |
| Cancel before dispatch | Time-boxed — Flipkart blocks once out for delivery |
| Return / exchange initiation ✅ | Policy-heavy, rule-bound |
| Refund status | Follows every cancel and return |
| Damaged / wrong item report | Needs a case reference and evidence path |
| Delivery reschedule | Slot-shaped |

**Policy is the real complexity, not mechanics.** Return windows differ 7–30 days *by platform*,
smartphones are replacement-only on Amazon, and cancel is blocked after dispatch. This belongs in
tenant configuration, not code.

### Restaurants — reference: Zomato, Swiggy, Dineout

| Use case | Why voice |
| --- | --- |
| Table reservation / waitlist | The classic small-venue phone call |
| Order status / delivery ETA | High volume during peak |
| Missing or wrong item | Needs refund path |
| Allergen and menu questions | Safety-adjacent; must be accurate or escalate |
| Large party / catering enquiry | Intake, then human |

### Consumer services — reference: Urban Company

| Use case | Why voice |
| --- | --- |
| Book a service + slot | Core transaction |
| Reschedule / cancel | Highest-frequency change |
| Professional ETA / "where is my technician?" | Live status, caller is waiting |
| Job status and completion | Read-only |
| Warranty claim (30-day) | Rule-bound eligibility check |
| Quote request and approval | Intake, then approval |
| Service quality complaint | Needs case reference and escalation |

### Financial services — reference: PhonePe, CRED, retail banks

Already the deepest vertical in Holos: card block ✅, balance ✅, loan/EMI ✅, bill payment ✅,
step-up verification ✅, fraud → human ✅.

Remaining: dispute/chargeback status, standing instructions, cheque services, statement request.

---

## Cross-cutting patterns

Three patterns appear in six or more verticals and should be built **once**, the way
`AppointmentBookingWorkflow` already is:

1. **Cancel + refund status** — travel, retail, restaurants, consumer services
2. **Reschedule** — healthcare, hotels, consumer services, utilities field work, telecom install
3. **Complaint registration returning a reference** — utilities, telecom, retail, restaurants

---

## Competitive position

### What the others are

- **PolyAI** — enterprise, managed, voice-first. Proprietary dialog models, Agent Studio (no-code)
  plus an ADK, industry-tuned for banking/hospitality/insurance/retail/telecom/utilities.
  SOC 2, HIPAA, GDPR, PCI DSS. Real named deployments.
- **Vapi** — developer platform. Assistants and Squads for multi-agent handoff, Flow Studio visual
  builder, function calling, bring-your-own LLM/voice/telephony, sub-500ms latency claim,
  SOC 2 / HIPAA / PCI.
- **Retell** — agent platform aimed at call centres. Drag-and-drop builder, knowledge base with
  auto-sync, **post-call analysis on every call** (summary, sentiment, action items), **call
  simulation**, batch calling without concurrency caps, HIPAA/SOC 2/GDPR on every plan, automatic PII
  redaction, RBAC.

### Where Holos is genuinely different

These are architectural properties, implemented and tested, not roadmap:

| Property | Holos | The others |
| --- | --- | --- |
| **A model cannot authorize an action** | Tool registry declares auth level, idempotency, confirmation; a deterministic gate decides. Privileged intents (card block, payment, fraud) are excluded from the model's vocabulary entirely | Guardrails are generally prompt- or model-level; the model still selects the tool |
| **Phase ordering is structural** | `WorkflowExecutor` owns the sequence — identity before lookup, validation before any external call, confirmation before act. An author cannot write it wrong | Ordering is per-flow convention in a visual builder |
| **Safety short-circuit ahead of intent** | Hazard report wins over an in-flight workflow, before classification runs | Not a standard primitive |
| **Consent is deterministic** | Keyword-based; ambiguous replies escalate rather than being interpreted as consent | Typically model-interpreted |
| **Tenant isolation enforced end to end** | Entitlement checked on every route and session; tamper-evident audit includes tenant in the hash | Mostly single-tenant-per-customer deployments, so less relevant to them |

The honest summary: **Holos is built for conversations where being wrong is expensive.** That is a
narrow but real wedge — regulated verticals, money movement, safety-adjacent reporting.

### Where Holos is behind — plainly

| Gap | Who has it |
| --- | --- |
| Knowledge base + retrieval | Retell (auto-sync), PolyAI |
| Post-call analysis (summary, sentiment, action items) | Retell, PolyAI |
| Visual / no-code agent builder | Vapi (Flow Studio), Retell, PolyAI (Agent Studio) |
| Outbound / batch campaigns | Retell |
| Multi-agent handoff primitives | Vapi (Squads) |
| Proven low latency on real calls | Vapi (sub-500ms), all of them |
| **Compliance certifications** | All three. Holos has **none** |
| **Production deployments** | All three. Holos has **none** |
| Real provider integrations | All three. Holos's billers, CIS/OMS, pharmacy, claims are all mocks |

Holos does have **call simulation and regression scenarios**, which is otherwise Retell's
differentiator — see the evaluation framework.

### Who this is actually for

Not a Vapi or Retell replacement — those serve teams who want to ship a voice agent quickly, and
Holos is slower to stand up by design.

The realistic buyer is one who has already concluded that a model choosing when to move money or
block a card is unacceptable, and who needs to *show a regulator or a risk committee* why it cannot
happen. That is the same buyer PolyAI serves, and PolyAI serves them today with certifications and
references Holos does not have.

**So the honest position is: strong architecture, no proof.** Closing that means one real integration
and one real deployment, not more verticals.

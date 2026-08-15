# Phase 0 — Commitment

**Status: DRAFT — awaiting ratification**

This document is the output of Phase 0 of [The Utilities Wedge](./competitive-use-case-map.md).
It produces no code. Its purpose is to make one decision explicit enough that the next six months
can be measured against it, and to make the corresponding refusals binding.

**Answers recorded:** market is **India**; **solo founder**; **no warm routes** into any target; runway
**9 months**. These change the scope below — read section 6 before anything else.

---

## 1. Positioning

The single sentence everyone should be able to repeat from memory:

> **Holos is the voice agent for utilities contact centres, built so the agent provably cannot act
> without a verified customer and an explicit confirmation.**

Test for whether this has landed: ask anyone on the team to say it without looking. If they
paraphrase it as "an AI voice agent for customer service," the positioning has not landed and the
rest of this plan will drift.

### The longer form, for a first conversation

> Most voice agents let the model decide which action to take. Ours cannot — blocking a card, moving
> money, or filing a claim are excluded from the model's vocabulary entirely, and a deterministic
> policy layer decides. That means for any call, we can show your risk committee exactly why every
> action was permitted. It is slower to deploy than the alternatives. That is the trade.

---

## 2. What we are turning away

These are binding until the Phase 2 gate. Each exists because it is a plausible, tempting request
that would quietly undo the decision above.

| We say no to | Why it is tempting | Why we refuse |
| --- | --- | --- |
| **Self-serve signups / developer tier** | Fastest path to logo count | We have no builder, no docs, no free tier. That buyer churns immediately and teaches us nothing about the enterprise sale |
| **Non-utilities pilots** | A warm intro in another vertical will appear | Every vertical splits engineering attention and dilutes the reference story we are building |
| **Vertical number two** | The lifecycle makes it look cheap | It is cheap in code and expensive in focus. Telecom waits for Phase 3 |
| **A visual agent builder** | Every competitor has one | It serves the buyer we are not selling to. Revisit when a utilities customer actually asks |
| **Custom one-off integrations outside the pilot** | Revenue now | Consulting revenue disguised as product revenue is how platforms stall |
| **Promoting more workflow keys to "supported"** | Nine industries looks better than one | It is the exact overclaim this plan exists to correct |

**If any of these enters the roadmap before the Phase 2 gate, treat it as a signal that focus has
slipped, not as an opportunity.**

---

## 3. Target buyer

### Who we sell to

| Attribute | Specification |
| --- | --- |
| **Organisation** | A power, gas, or water distribution company, or the BPO operating its inbound contact centre |
| **Size** | Mid-size. Large enough to have call volume worth automating, small enough that procurement completes inside a quarter |
| **Deliberately excluded** | National-scale utilities. Their procurement will outlast our runway |
| **Economic buyer** | Head of Customer Service / Contact Centre Operations |
| **Technical gatekeeper** | CIS or IT integration lead — can block, cannot buy |
| **Risk gatekeeper** | Compliance, safety, or regulatory affairs — the person our differentiator is actually for |

### The pain we are selling against

1. **Outage call surges.** Volume that no human centre can absorb, arriving exactly when the
   customer is most upset.
2. **Repetitive low-value calls.** Meter readings, bill balances, outage status — high volume, low
   complexity, expensive to staff.
3. **Regulatory exposure.** Consumer-grievance obligations with defined response windows, and a
   safety-critical path where getting it wrong is not a refund, it is an incident.

### Qualifying questions for a first call

- What proportion of your inbound volume is meter readings, outage status, and bill balances?
- What happens to your queue during a major outage?
- Who signs off on a system that talks to customers unsupervised — and what would they need to see?
- Which CIS do you run, and does it have an API layer today?

**The third question is the qualifier.** If nobody in the organisation has to sign off, the
governance differentiator is worth nothing to them and they should buy Retell instead.

---

## 4. Target list

Real organisations, publicly known. **The "route in" column is the part only you can fill, and it is
the column that decides the order.**

### Private distribution companies

| Organisation | Region | Notes | Route in |
| --- | --- | --- | --- |
| Torrent Power | Ahmedabad, Surat, Bhiwandi, Agra | Multi-city private discom; mid-size profile fits best | *to fill* |
| CESC | Kolkata | Long-established private distribution | *to fill* |
| Tata Power Delhi Distribution (TPDDL) | North/North-West Delhi | Digitally mature — good pilot, slower procurement | *to fill* |
| BSES Rajdhani (BRPL) | South/West Delhi | Large volume | *to fill* |
| BSES Yamuna (BYPL) | Central/East Delhi | Smaller than BRPL | *to fill* |
| Adani Electricity Mumbai | Mumbai | Strong existing app; may already have automation | *to fill* |
| India Power | West Bengal | Genuinely mid-size | *to fill* |

### Gas and water

| Organisation | Region | Notes | Route in |
| --- | --- | --- | --- |
| Adani Total Gas | Multiple city gas networks | Gas adds a real safety-critical path | *to fill* |
| Gujarat Gas | Gujarat | Large CGD network | *to fill* |
| IRM Energy / Think Gas | Multiple CGD licences | Smaller, faster to move | *to fill* |
| Municipal water utilities | City-level | Lower budgets; useful for volume, weak on payment | *to fill* |

### Contact-centre BPOs serving utilities

Often the better first partner: they carry the call volume, feel the cost pain directly, and have
materially less procurement friction than a regulated discom.

| Type | Why | Route in |
| --- | --- | --- |
| Mid-size domestic BPOs with utility accounts | Sell to the operator, not the regulated entity | *to fill* |
| In-house captive centres | Shorter path to an operations sponsor | *to fill* |

### Target: twenty named organisations with a route in, before Phase 1 outreach begins.

Seven private discoms plus gas is roughly half. The remainder should come from BPOs and from your
own network — introductions convert at a different order of magnitude to cold outreach at this stage.

---

## 5. What "signed" means

A design partner is signed when all four are true. Anything less is a conversation, not a partner.

- [ ] A named **operations sponsor**, not only an IT contact
- [ ] Written agreement to provide **CIS/OMS access** for one integration
- [ ] Agreement to route **real inbound call volume**, however small the share
- [ ] Agreement to act as a **reference** if the pilot succeeds

Pilot offered free or near-free. The asset being bought is the reference and the integration, not
the pilot fee.

---

## 6. Gate 0 → 1

Engineering on Phase 1 does not start until:

- [ ] Positioning sentence agreed and written down
- [ ] Exclusion list agreed and binding
- [ ] Buyer specification agreed
- [ ] Twenty named organisations with routes identified

---

## 7. Scope, given 9 months and one person

**Nine months solo buys Phase 1 only.** Phase 2 and Phase 3 do not happen, and pretending otherwise
is how the runway gets spent on the wrong things. The original twelve-month plan implicitly assumed
team capacity — Phase 2 alone runs decision-trace tooling, post-call analysis, agent-assist,
dashboards, outbound campaigns and SOC 2 in parallel.

**What 9 months buys: one live utilities deployment and a reference.** That is enough, because it
converts "strong architecture, no proof" into proof, which is what unlocks the next raise or
extension.

### Sequencing change: sales starts week one

The original plan sequenced build then sell. With no warm routes that is backwards — cold enterprise
outreach in India has a long lead time and must run from day one, alongside engineering. Solo, expect
roughly half your hours on each.

| When | Focus |
| --- | --- |
| Weeks 1–4 | Voice wiring, then outage and meter reading polished end to end. Output is **a recorded call you can play in a meeting** — not slides. Outreach begins week 1, before the demo exists |
| Months 1–5 | Sell. **Lead with BPOs, not discoms** — they carry the volume, feel the cost directly, decide faster, and carry none of the regulated-entity procurement. Target 40–60 qualified attempts, 8–12 discovery calls |
| Months 5–8 | Real CIS/OMS adapter against the partner's system, safety script reviewed, limited live pilot with human fallback always available |
| Month 9 | Evidence in hand: reference, metrics, decision trace. Decide whether to raise or extend |

### Cut from the original plan

SOC 2, post-call analysis, agent-assist, supervisor dashboards, outbound campaigns, decision-trace
tooling, the second vertical, and the self-serve tier. A pilot does not need SOC 2; be ready to
answer a security questionnaire by hand instead.

### Kill criteria

- **Month 3** — no discovery calls at all: the positioning or the channel is wrong, not the product.
- **Month 5** — no design partner signed: stop building and reconsider. Nine months is not enough to
  recover from starting the integration in month seven.

---

**Ratified by:** ______________________  **Date:** ______________

Once ratified, change the status line at the top to **COMMITTED** and record the date. Revisit only
at the Phase 2 gate.

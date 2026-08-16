# Getting Real Consumer Data From a Discom

What legally authorises a distribution company to share consumer data with us, and what they will
demand before they do it.

This is the stage after [sample-data-request.md](sample-data-request.md). That document asks for
anonymised rows to confirm field shapes. This one is about the real thing: live consumer records, so
the assistant can answer *"what is my bill"* for an actual customer.

> Not legal advice. The DPA in particular must be papered by Indian counsel — this document is to
> make that conversation short and to stop us building things that cannot be approved.

---

## The short answer

**There is no certificate that unlocks this.** People expect one because "ISO 27001 certified" sounds
like a key. It is not. The thing that legally authorises the sharing is a **contract** — a Data
Processing Agreement under the DPDP Act. Certifications are what get you *allowed to sign it*.

So there are two separate questions, and they are usually conflated:

| | Instrument | Who decides |
|---|---|---|
| What makes the sharing lawful | **DPA** under DPDP Act s.8(2) | Their legal / DPO |
| What lets us past the door to sign one | CERT-In empanelled VAPT, ISO 27001, security questionnaire | Their CISO / IT security |

Fail the second and you never reach the first.

---

## 1. Who we are, legally

Under the [DPDP Act 2023](https://en.wikipedia.org/wiki/Digital_Personal_Data_Protection_Act,_2023):

- **The discom is the Data Fiduciary.** They hold the consumer relationship and decide the purpose.
- **We are the Data Processor.** We process on their behalf, on their instruction, for their purpose.

Two consequences that shape everything:

**We do not need consumer consent — they do.** The consumer's consent runs to the discom. We inherit
the right to process through the DPA. This is good news: we are not building a consent flow, we are
inheriting one. But it means our processing cannot exceed what their notice told the consumer.

**They stay liable for what we do.** DPDP puts compliance responsibility on the Fiduciary even where
a Processor does the processing. That single fact explains every hard question in their security
review. They are not being obstructive — a breach at our end is legally *their* breach.

The DPDP Rules 2025 were notified on 13 November 2025, with full compliance required by
**13 May 2027**. That is roughly nine months from now, and it cuts both ways for us (see §7).

---

## 2. Gate one — the DPA

The instrument. Under s.8(2) a Fiduciary may involve a Processor **only under a valid contract**, and
the Rules require security provisions in that contract specifically.

What it will contain, all of which we should be able to say yes to today:

- **Purpose limitation** — we process only to answer the consumer's call, for nothing else
- **No secondary use** — explicitly including *no model training on their consumer data*
- **Sub-processor disclosure** — every downstream service, named. This is where our LLM and telephony
  vendors get listed, and where a US-hosted model provider becomes a live question
- **Security safeguards** — encryption at rest and in transit, access control, logging
- **Breach notification to them**, on a clock tighter than their own regulatory clock
- **Deletion and return on termination**, with certification
- **Audit rights** — they can audit us, or require our auditor's report
- **Retention limits** — how long we hold transcripts and recordings

**The clause to pre-empt: no training on their data.** Every Indian enterprise legal team asks this
about an AI vendor now, and a fumbled answer kills the deal. Ours should be unambiguous and
architectural, not a promise.

---

## 3. Gate two — the security bar

This is the "certificate" part of the question, and in the power sector it has a specific India name.

### CERT-In empanelled auditor VAPT — the hard gate

The [CEA (Cyber Security in Power Sector) Guidelines, 2021](https://cea.nic.in/wp-content/uploads/notification/2021/10/Guidelines_on_Cyber_Security_in_Power_Sector_2021-2.pdf)
extend explicitly to **Service Providers** engaged in the Indian power supply system, and require IT
systems to be audited **once every six months by a CERT-In empanelled auditor**.

This is the one that is non-negotiable and India-specific, and the one most foreign-influenced
compliance checklists miss entirely. A discom's CISO will ask for the VAPT report by name. It is
recurring, not one-off — budget for it twice a year, forever.

### ISO/IEC 27001 — commercial table stakes

Not legally required. Universally asked for. Its real function is to shortcut the security
questionnaire: without it you answer 200 questions individually, with it you attach a certificate.

**ISO/IEC 27701** (privacy extension) is increasingly asked alongside it and is much cheaper as an
add-on than standalone.

### CERT-In Directions (April 2022)

Applies to us directly, not via the discom:
- Security logs retained **within India** for 180 days
- Incident reporting to CERT-In within **6 hours** of noticing
- Clock synchronisation to NTP

### SOC 2 Type II

Asked by private discoms with international parents or investors. Rarely by state ones. Expensive.
**Do not start here** — it is the wrong first certification for the Indian power market.

### Hosting and localisation

Expect a requirement to host in India. For state-owned discoms, expect **MeitY-empanelled** cloud
specifically. This is an architecture decision worth making early, because moving later is painful —
and it interacts badly with a US-hosted realtime model provider.

---

## 4. The ladder that actually works

We cannot get ISO 27001 + a VAPT report before the first conversation. So the sequence matters more
than the certificate list.

### Stage 0 — synthetic *(where we are)*

`MockUtilityAccountClient`. No agreement of any kind. Proves the workflow, proves nothing about their
data.

### Stage 1 — anonymised extract *(NDA only)*

**This is the unlock, and it is widely misunderstood.**

If a dataset is genuinely anonymised — identification is impossible, irreversibly — the DPDP Act does
not apply to it. No DPA, no consent, no VAPT. An NDA and a willing engineer.

⚠️ **Pseudonymised is not anonymised.** Replacing the name but keeping the account number, the meter
ID, the phone, or the address is *pseudonymisation*, and pseudonymised data is still personal data
under DPDP. This is the trap. "We masked it" is the sentence that turns a casual favour into a
procurement item, and if we accept a pseudonymised file under an NDA alone, we have taken on personal
data with no lawful basis.

The ask must be specific:

- Account numbers → **random surrogate keys** generated for the export, with the mapping never
  leaving them
- Meter IDs → same
- **No** name, phone, email, address, or geocode
- Consumption figures and bill amounts → keep real, or jitter them. These carry the value and carry
  no identity
- Dates → keep real; billing cycles are what we need to reason about

What this gets us: real consumption distributions, real rollover behaviour, real estimated-bill
frequency, real field names. That is enough to validate every threshold in
`agent.utilities.tenants.*` against the specific discom before anyone signs anything.

### Stage 2 — scoped live pilot *(DPA + VAPT)*

Real consumers, deliberately narrow:

- **One workflow.** `billing_inquiry` — read-only, highest volume, lowest blast radius. Nothing that
  writes to their CIS
- **Opt-in consumers only**, or one division / one circle
- **Their staff first.** Employees of the discom as the first callers is the single easiest pilot to
  get approved, because the data subjects are people who report to the approver
- Fixed end date, defined success metric, agreed deletion at the end

This is where the DPA, the VAPT report, and a DPIA are needed. Not before.

### Stage 3 — production

Full stack: ISO 27001, six-monthly VAPT, India hosting, incident runbook, the lot.

---

## 5. What we can already answer

Worth knowing, because a lot of this was built for other reasons and answers a security review
directly:

| Their question | Our answer today |
|---|---|
| Do you store OTPs, PINs, card numbers? | Never persisted, never logged, never in prompts or tool arguments — enforced in the redactor |
| Can one client's data reach another? | Tenant isolation on every read, write, cache key, event, and metric label, with no cross-tenant fallback |
| Can the model take an action on its own? | No. `ToolAuthorizationService` is a deterministic gate; high-risk intents are excluded from the model's vocabulary entirely |
| Is there an audit trail? | Transactional outbox with a tamper-evident hash |
| Can a misconfiguration leak data? | Provider integrations are disabled by default; policy bounds are validated at startup |
| Will you train on our data? | Architecturally no — but this needs to be a written commitment, not an implementation detail |

**The file-based adapter is a compliance asset we built by accident.** A nightly export that the
discom *pushes* to us is dramatically easier to approve than API access *into* their CIS. It needs no
inbound firewall change, no credentials into their core system, and no network path from a vendor to
production. When their security team says no to an API, that adapter is the fallback that keeps the
deal alive — and it can carry Stage 1 anonymised data on exactly the same code path.

---

## 6. Cost and time

Ballpark only — get quotes, these move:

| Item | Rough cost | Elapsed | When needed |
|---|---|---|---|
| NDA | ~nil | days | Stage 1 |
| DPA (counsel-drafted, reusable) | ₹50k–1.5L | 2–4 weeks | Stage 2 |
| CERT-In empanelled VAPT | ₹1–3L per round | 3–6 weeks | Stage 2, then 6-monthly |
| ISO 27001 | ₹3–8L | 3–6 months | Stage 2–3 |
| ISO 27701 add-on | incremental | +4–6 weeks | Stage 3 |
| SOC 2 Type II | ₹15L+ | 6–12 months | Only if asked |

**With nine months of runway, Stage 1 costs nothing and Stage 2 needs roughly ₹2–5L.** The DPA is
reusable across every discom, so it is a one-time cost amortised over the whole target list. ISO
27001 should not be started until a pilot is signed — it is the classic pre-revenue money sink.

---

## 7. Timing — the May 2027 deadline is a wedge

Every discom in India is doing DPDP remediation right now, against a 13 May 2027 deadline.

**In our favour:** arriving with a DPA-ready processor posture, a written no-training commitment, and
a DPIA makes us the *easy* vendor at exactly the moment they are auditing every existing one. Most
incumbent vendors are scrambling. Being compliance-native is a genuine differentiator for a new
entrant, and it is cheaper for us to build in than for them to retrofit.

**Against us:** their legal teams are overloaded and maximally risk-averse this year. A novel AI
vendor asking for consumer data is precisely the request that gets deferred. This is another argument
for Stage 1 — an anonymised extract needs no legal review at all.

---

## 8. Who to approach first

Ownership structure predicts procurement speed more than anything else:

**Private / JV — commercial procurement, a named decision-maker, weeks not quarters:**
Tata Power-DDL, BSES Rajdhani, BSES Yamuna, Adani Electricity Mumbai, Torrent Power, CESC

**State-owned — GeM portal, tender process, empanelment, quarters not weeks:**
most others

For a solo founder with nine months, the private list is the only realistic one. A state discom
tender cycle is longer than the runway.

Gas distributors (Adani Total Gas, Gujarat Gas, IRM/Think Gas) sit under **PNGRB** rather than a
state electricity regulator, so the sector-specific layer differs — but DPDP and CERT-In apply
identically, and those are the binding constraints.

---

## 9. Next actions

1. **Write the no-training commitment down** — as a paragraph we can paste into an email, before
   anyone asks. It is the first question every legal team will have.
2. **Rewrite the Stage 1 ask** to specify *anonymised with surrogate keys*, not "masked". Our current
   [sample-data-request.md](sample-data-request.md) says anonymised, which is right — but it should
   say explicitly why pseudonymised is not acceptable to us, since a helpful engineer will otherwise
   send exactly that.
3. **Get the DPA drafted once**, reusable across the target list. Roughly ₹1L and the highest-leverage
   legal spend available.
4. **Do not buy ISO 27001 yet.** Not until a pilot is signed.
5. **Decide hosting region now**, before it is expensive to change — and resolve what it means for a
   US-hosted realtime model provider, which is the one genuinely unresolved architectural question in
   this document.

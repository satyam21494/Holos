# Holos → Plivo Multi-Tenant Onboarding Path

The complete route for making Holos a multi-tenant, white-label telephony platform on Plivo:
Holos as the Plivo parent/reseller account, each paying Holos workspace getting a dedicated Plivo
subaccount. Track A of `docs/production-launch-roadmap.md` (A12) is the action-item summary; this
document is the detail behind it, and the successor to `docs/plivo-telephony.md`'s own "what
remains provider-side" section for the multi-tenant question specifically.

**Read this alongside `docs/plivo-telephony.md` first** — a meaningful part of the plan below
already exists in code, not just as a decision to make. Each step says explicitly what's real
today versus what's still an operational or engineering gap, verified against the actual classes
(not assumed from an earlier draft of this plan).

---

## 1. The operating model — already decided and partially built, not just a proposal

```text
Holos Plivo parent account
  -> Holos tenant: Acme Bank
     -> Plivo subaccount: SA...
     -> Indian number(s), SIP route, call/message logs
  -> Holos tenant: Bright Finance
     -> Plivo subaccount: SA...
     -> Indian number(s), SIP route, call/message logs
```

Plivo charges the Holos parent balance; Holos meters each tenant's usage and bills that tenant
through Holos/Razorpay. Subaccounts isolate credentials, phone numbers, logs, and webhooks. See
[Plivo subaccounts](https://docs.plivo.com/docs/account/concepts/subaccounts).

**Already real**: `PlivoSubaccountClient` (`HttpPlivoSubaccountClient`) creates a genuine Plivo
Subaccount under the platform's own master account, authenticated with the platform's own
`agent.voice.plivo.auth-id`/`auth-token` — never a tenant's credentials — exactly matching this
model. `TenantTelephonyCredentialService.provisionPlivoSubaccount`
(`POST /api/v1/tenants/{tenantId}/telephony-credentials/PLIVO/subaccount`) wires it to a tenant and
stores the result tagged `TelephonyCredentialSource.PLATFORM_MANAGED_SUBACCOUNT` — the same
metering-obligation tag Twilio subaccounts and the platform-managed Exotel/Kaleyra/Holos Gateway
SMS paths already use, so "Holos pays the vendor, usage must be billed forward" is one enforced
rule across every platform-managed credential, not a Plivo-specific one-off.

**Still a real gap**: subaccount provisioning today is credential storage only. It is not gated on
tenant compliance approval (no disabled-then-enabled step — see §5 and §7), and it is not yet
wired into live call handling — `TelephonyCredentialProvider`'s own javadoc states this boundary
explicitly: "Plivo currently supports credential storage and subaccount auto-provisioning only, not
live call handling." Closing that gap is most of what's left in this document.

## 2. Create the Holos parent Plivo organization

Pure business/operational work, not something engineering can do from a dev session:

1. Create a Plivo organization using a verified Holos company work email and phone.
2. Choose the India data region for Indian numbers and domestic Indian calling.
3. Add an India-issued payment method and billing contact.
4. Complete Holos company KYC: GST certificate, Certificate of Incorporation or Udyam
   registration, authorized signatory, and company seal where required.
5. Apply as a **Reseller**, not a Direct Brand.
6. Contact Plivo sales/support to confirm Holos will programmatically create customer
   subaccounts, provision numbers, and route AI voice traffic — this is not the default assumption
   for a new organization and should be confirmed explicitly before building against it.
7. Fund the parent balance and establish spend alerts and a hard emergency cutoff.

The data region cannot be changed later. An India-region organization is for Indian numbers and
domestic calling only; a separate US-region organization is needed later for global inventory or
international traffic. See
[Plivo account setup](https://www.plivo.com/docs/faq/account/account-management) and
[India KYC](https://docs.plivo.com/docs/numbers/rent-india-numbers).

## 3. Platform credentials and security

Holos stores only the parent Plivo credentials in a secrets manager (OCI Vault, per C2 in
`docs/production-launch-roadmap.md`) — no Plivo secret in browser code, database plaintext, logs,
exports, or support tools; separate sandbox/staging/production Plivo parent organizations; signed
webhook endpoints for call state, recording state, message delivery, and compliance events; request
signature verification, idempotency keys, dead-letter retry, and audit events; tenant-scoped access
throughout the API.

**Partially real today**: `agent.voice.plivo.auth-id`/`auth-token` already flow through the
existing config/secrets path (`docs/plivo-telephony.md`'s Configuration section), and tenant-scoped
authorization already gates every `/plivo/*` endpoint (`TenantAdminAuthorization`). **Still a gap**:
there is no Plivo-specific signed-webhook validation yet — the codebase's other provider webhooks
(WhatsApp, SMS, billing) use a generic shared-secret or provider-specific signature scheme; confirm
which pattern Plivo's own webhook signing uses and whether it's wired before relying on any
Plivo-sourced webhook for a security-relevant decision.

## 4. Tenant activation state machine

```text
TELEPHONY_NOT_STARTED
-> COMPLIANCE_COLLECTING
-> COMPLIANCE_SUBMITTED
-> COMPLIANCE_APPROVED
-> PLIVO_SUBACCOUNT_CREATED
-> NUMBER_PENDING
-> NUMBER_ACTIVE
-> ROUTE_TESTING
-> LIVE
```

Plus `REJECTED`, `SUSPENDED`, `PAYMENT_HOLD`, `RELEASE_PENDING`, and `CLOSED`. The state belongs in
Holos — Plivo is the carrier/system of execution, Holos remains the customer-facing system of
record, the same division of responsibility `TenantDltRegistrationService`'s own state machine
already follows for SMS DLT registration.

**Not built today**: no equivalent tenant-telephony-activation state machine exists for Plivo. This
is genuinely new engineering work, not a wiring gap — `provisionPlivoSubaccount` today creates and
enables a subaccount in one step, with nothing between "not started" and "subaccount live." Model
this the same way `TenantDltRegistrationService` models DLT status, as a first-class persisted
state on the tenant's telephony record, not a derived/computed value.

## 5. Onboard each Holos customer

1. Customer signs up for Holos.
2. Holos creates the workspace, billing customer, usage limits, audit record, and telephony
   profile.
3. Customer chooses country and number type; voice, SMS, WhatsApp, or all channels; intended
   business use; agent and fallback/transfer team.
4. Customer submits compliance evidence.
5. Holos validates plan entitlement, consent, allowed geography, fraud rules, and spending
   capacity.
6. Holos creates a Plivo subaccount, **initially disabled**.
7. Holos encrypts the subaccount Auth ID/token and never exposes them to the tenant.
8. After compliance approval, Holos enables the subaccount and the number-provisioning path.

For Indian reseller use, Plivo's current guidance is that a reseller needs a **separate compliance
application per customer** — Holos must model compliance separately for every tenant, not rely
only on Holos's own company KYC. See
[India KYC requirements](https://docs.plivo.com/docs/numbers/rent-india-numbers).

**Already real**: workspace creation, billing customer, usage limits, and audit records (self-serve
signup, `docs/production-readiness-delta.md`). **Not built**: the disabled-then-enabled subaccount
gate (step 6/8 above — today's `provisionPlivoSubaccount` has no disabled state at all), and any
per-tenant Plivo compliance-application tracking distinct from the existing SMS DLT registration
model.

## 6. Provision a number

1. Holos calls Plivo number search using the tenant's permitted geography and capabilities.
2. Holos displays actual rental price, availability, and compliance status.
3. Customer selects a number; Holos creates an idempotent purchase request.
4. Holos purchases the number directly into that tenant's Plivo subaccount.
5. Holos saves a routing record:

```text
tenant_id
plivo_subaccount_auth_id
plivo_number
number_capabilities
compliance_application_id
routing_profile_id
published_agent_version_id
status
```

6. Holos updates the console in real time with provisioning status, errors, and the next
   required action.

Numbers should never be bought directly into the parent account and "shared" informally across
tenants — a Plivo number belongs to one account at a time. See
[Plivo subaccount behavior](https://docs.plivo.com/docs/account/concepts/subaccounts).

**Already real**: number search, purchase, and release exist end-to-end (`PlivoNumberService`,
`PlivoPhoneNumberClient`, `GET/POST/DELETE /api/v1/tenants/{tenantId}/plivo/numbers`), each tenant's
own durable owned-number record, and port-in order tracking — see `docs/plivo-telephony.md`'s
Capabilities and API surface sections. Purchases and releases are disabled by default
(`PLIVO_ALLOW_PURCHASES`/`PLIVO_ALLOW_RELEASES=false`) until an operator approves the account and
spend controls, which already covers this plan's own "don't provision before compliance is real"
intent. **Not yet confirmed**: whether a number purchased through the existing tenant credential
resolution path (`docs/plivo-telephony.md`: "the tenant's PLIVO credential is preferred when
present") actually lands inside that tenant's own Plivo *subaccount* specifically, versus the
platform account using tenant-supplied API keys against a shared number pool — verify this against
a real Plivo subaccount before assuming it, since the whole isolation argument in §1 depends on it.

## 7. Attach the number to a live Holos agent

Before a customer can receive a live call, require: a published agent version; prompt and tool
validation; a configured voice, language, interruption policy, and handoff path; an approved number
and compliance state; an enabled tenant with a valid billing state; a SIP route and media route;
test-call approval.

Recommended call path:

```text
Caller
-> Plivo number
-> Plivo SIP trunk
-> LiveKit India region / Holos media runtime
-> STT
-> Holos agent + tools + knowledge
-> TTS
-> LiveKit / SIP
-> Plivo
-> Caller
```

For India, Plivo requires the India account region, a KYC-approved number, and India-compatible
platform routing. See
[Plivo India calling checklist](https://www.plivo.com/docs/voice-agents/sip-trunking/deploy/calling-in-india).

**Already real**: Plivo is a confirmed real-time bidirectional audio streaming voice provider in
this codebase (`TelephonyCredentialProvider`'s own javadoc; `docs/holos-rebuild-plan.md` #13), SIP
trunk/IP-ACL/credential/origination-URI management exists (`PlivoSipService` and friends), and the
routing-admission layer (geo policy, caller-identity/STIR verification, route health) is
provider-neutral and already covers Plivo. **The actual gap**: whether that live-call path resolves
and dials out through a *tenant's own* auto-provisioned Plivo subaccount, or still only through the
platform's single shared `PLIVO_AUTH_ID`/`PLIVO_AUTH_TOKEN` — per §1's "not built" callout, the
credential-provisioning and live-call-handling code paths are not yet connected for Plivo. This is
the single most important thing to verify and, if needed, build before promising per-tenant
isolation on live calls specifically (as distinct from number/SIP *management*, which already is
tenant-credential-aware).

## 8. Test before launch

Automate: inbound test call; outbound test call where applicable; audio media and latency check;
transcript and recording policy check; tool call and authentication check; escalation and
human-transfer test; webhook signature and event-replay test; usage/cost event verification;
billing limit test. Only then set the number route to `LIVE`.

**Partially real**: individual pieces exist (agent test-call flow in the console, transcript/QA
pipeline, tool-call auditing, billing limits via `BillingLimitService`), but there is no single
automated pre-launch gate that runs all of them and flips a route to `LIVE` only on a full pass —
this is new orchestration work, not a wiring gap.

## 9. Run live traffic and billing

For every interaction, persist tenant, number, Plivo subaccount, carrier call ID, Holos session ID,
agent version, routing profile, transcript/recording references, tool events, usage by component,
carrier cost, customer billable cost, and QA/outcome. Holos receives carrier events, updates the
live operations UI, applies fraud and spend controls, and invoices the tenant through Razorpay.
Plivo's parent balance remains the upstream carrier payment source.

**Already real**: usage metering by component, the outbox/event pipeline, fraud/spend controls
(`FraudShield`, `BillingLimitService`), and Razorpay invoicing (`BillingInvoiceService`,
`docs/production-launch-roadmap.md` G1/G2) all exist and are provider-neutral. What's missing is
specifically the Plivo-subaccount-to-billing linkage described in §7 — usage can only be metered
accurately per tenant once calls are confirmed to actually run through that tenant's own
subaccount.

## 10. Suspension, release, and porting

- Failed payment: pause new outbound traffic, optionally keep inbound routing to a payment notice
  or human queue.
- Compliance failure: suspend number routing immediately.
- Customer cancellation: detach agent, settle billing, retain records per policy, then release or
  port out.
- Subaccount closure: reconcile numbers first — Plivo documents that deleting a subaccount can
  move numbers back to the main account unless deletion is cascaded. See
  [Plivo subaccount lifecycle](https://docs.plivo.com/docs/account/concepts/subaccounts).

**Not built**: none of this lifecycle exists for Plivo specifically today. `BillingDunningService`
(`docs/production-launch-roadmap.md` G3) already models the generic
degraded/read-only/suspended reliability ladder that "failed payment" above should hook into rather
than inventing a separate Plivo-specific suspension mechanism.

---

## What Holos needs to do next

1. Open the India-region Plivo parent organization as a reseller (§2 — business/ops, not
   engineering).
2. Complete Holos KYC and confirm the reseller model with Plivo (§2).
3. Configure production credentials, balance alerts, and signed webhook endpoints (§3).
4. Finish tenant-by-tenant KYC and approval workflows, including the disabled-then-enabled
   subaccount gate and the activation state machine (§4-§5 — real engineering work, not yet built).
5. **Prove the one gap that actually matters most**: confirm (or build) that a live call for a
   tenant with an auto-provisioned Plivo subaccount actually dials through that subaccount, not the
   platform's shared credentials — then prove one internal tenant end-to-end: subaccount → approved
   number → SIP/LiveKit route → Holos agent → test call → usage → Razorpay invoice.
6. Enable self-service number ordering only after that full path succeeds.

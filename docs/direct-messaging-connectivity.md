# Direct Messaging Connectivity — WhatsApp (Meta) and SMS (Carrier/TSP)

This document covers the two "go direct, skip the middleman" paths for messaging: WhatsApp
straight to Meta's own Cloud API instead of through a BSP (Gupshup/Twilio), and SMS straight to a
telecom carrier/TSP instead of through an aggregator. Both are strategic options, not committed
work — they trade a per-message BSP/aggregator markup and someone else's onboarding lift for
Holos taking on that onboarding, compliance, and support burden itself. Track A of
`docs/production-launch-roadmap.md` (A10, A11) is the action-item summary; this document is the
detail behind those two items.

Neither path is required for Phase 1 (see the roadmap's Part 2) — both are Phase 2+ decisions,
justified only once the current BSP/aggregator-routed volume and cost make the tradeoff worth it
for a specific market or partner.

---

## Part A — Direct WhatsApp via Meta's Cloud API

**What Holos can and can't do:** Holos can integrate directly with Meta's WhatsApp Cloud API, but
it cannot operate an independent WhatsApp network — Meta owns that. "Building our own Gupshup"
would mean becoming a multi-tenant Meta Tech Provider/ISV, a materially larger product and
onboarding commitment than either of the two models below.

### Two direct models

1. **Holos-owned WhatsApp Business Account** — one Holos business identity and sender number.
   Fastest to stand up; correct for a first pilot. Every tenant's messages come from Holos's
   number, not the tenant's own.
2. **Customer-owned WhatsApp Business Accounts** — each customer connects their own WABA and
   sender number. The correct long-term SaaS model, but it requires Meta Embedded Signup,
   tenant-scoped tokens, WABA/phone-number mapping, credential lifecycle management, and tenant
   isolation — real, multi-tenant infrastructure that doesn't exist yet.

### What already exists in Holos

`MetaWhatsAppCloudApiClient` (`agent.provider.whatsapp=meta-direct`) already talks to Meta's
Cloud API directly — `POST /{apiVersion}/{phoneNumberId}/messages` on `graph.facebook.com`, no BSP
in between — for text, media, approved templates, buttons, and lists (see
`docs/whatsapp-and-multichannel-otp.md` for the current provider-neutral message API). It is
platform-level: one WABA for every tenant, matching model 1 above, not model 2. Enablement is:

```bash
WHATSAPP_PROVIDER=meta-direct
META_WHATSAPP_ACCESS_TOKEN=...
META_WHATSAPP_PHONE_NUMBER_ID=...
META_WHATSAPP_BUSINESS_ACCOUNT_ID=...
META_WHATSAPP_API_VERSION=v20.0   # optional, defaults set in application.yml
```

### What Holos needs from Meta before this can carry real traffic

- A Meta Business Portfolio and a verified legal business.
- A WhatsApp Business Account and a dedicated, verified sender number.
- A Meta developer app connected to that WABA.
- A System User with a long-lived token and WhatsApp messaging permissions.
- An app secret and a webhook verification token.
- A public HTTPS callback endpoint (for both the verification handshake and delivery/inbound
  webhooks — see the gap below).
- Customer opt-in evidence, and approved Utility, Marketing, and Authentication templates as
  relevant to the message types actually sent.

### What Holos still needs to build for a complete direct channel

The outbound send path exists; everything below does not:

- **A Meta-native inbound webhook endpoint** — the `hub.challenge` verification handshake, signed
  (`X-Hub-Signature-256`) callback validation, idempotency, and parsing of inbound messages, button
  replies, list replies, and delivery-status callbacks. Today's `WhatsAppController.deliveryWebhook`
  only validates a generic `X-Webhook-Secret` shared secret (`WhatsAppWebhookProperties`) meant to
  cover whichever market-routed BSP posted to it — it is not Meta's own signature scheme, and it
  has no inbound-message handling at all, only delivery-status.
- **Routing inbound WhatsApp messages into a real Holos conversation/session**, then persisting
  responses, handoffs, and unified history — there is no code path today that turns an inbound
  WhatsApp message into a live agent conversation turn.
- **Template lifecycle sync with Meta**, not just local state — `WhatsAppTemplate` today tracks
  `draft`/`approved`/`paused` locally (see `docs/whatsapp-and-multichannel-otp.md`); nothing calls
  Meta's own template-management API to submit, poll, or reconcile approval status.
- **Recording the real Meta message ID** on every outbound send and reconciling
  sent/delivered/read/failed states against it — the delivery ledger today stores a content hash,
  provider ID, and status, but confirm the provider ID captured for `meta-direct` sends is Meta's
  own `wamid`, not a locally-generated identifier, before relying on it for reconciliation.
- **Meta's provider-specific signed webhook validation**, replacing the current generic shared
  secret for this provider specifically (the shared secret can stay as the fallback for
  Gupshup/Twilio).
- **Vault-backed token storage** (OCI Vault, per C2 in the roadmap) plus token-expiry, renewal, and
  health-diagnostic checks — System User tokens are long-lived but not permanent, and there is no
  code today that checks or alerts on an about-to-expire or already-invalid token.
- **Embedded Signup and per-tenant WABA credentials**, for the SaaS (model 2) end state — the
  current adapter is platform-level, one WABA for every tenant, and has no per-tenant credential
  model at all.

### Recommendation — two milestones

1. **Direct outbound pilot**: Holos-owned WABA, approved templates, delivery receipts, opt-in
   enforcement, and a small internal test group. This is close to buildable today — it mainly
   needs Meta-side setup (the "what Holos needs from Meta" list above) plus the signed-webhook and
   message-ID-reconciliation gaps closed.
2. **Full SaaS channel**: inbound AI chat, handoff, unified history, and customer-owned WABA via
   Embedded Signup. This is the larger build — the multi-tenant credential/token-lifecycle
   infrastructure listed above doesn't exist yet for any provider, not just Meta.

Going direct avoids BSP markup and gives Holos control of the product, but it also makes Holos
responsible for Meta onboarding, template quality, policy compliance, webhook security, and
first-line support for this channel — costs a BSP currently absorbs.

---

## Part B — Direct Carrier/TSP Connectivity (SMS)

This is the SMS equivalent of Part A's "go direct" question, but the ceiling is higher: going
direct here means Holos itself becomes a registered telecom aggregator/messaging intermediary in
India, not just a client of one (Gupshup, the in-house gateway, Exotel, Kaleyra — see the current
SMS provider list in `docs/production-launch-roadmap.md`'s Phase 1 section). This is a Phase 3+
consideration — it requires standing up the legal, regulatory, and commercial relationships listed
below before any of it is a Holos engineering task.

### Steps

1. **Establish the Holos legal entity** — GST/PAN, banking, a privacy policy, an acceptable-use
   policy, and a named telecom compliance owner.
2. **Engage telecom-regulatory counsel** to confirm the required role and registration path for
   Holos as a messaging aggregator/telemarketer, rather than an access-network operator — these are
   different regulatory categories under TRAI's framework with different obligations.
3. **Prepare a carrier onboarding pack**: company KYC, ownership details, security architecture,
   anti-spam policy, projected monthly volume, message categories, support contacts, and an
   escalation process.
4. **Approach Airtel, Jio, Vi, BSNL, and carrier-approved messaging hubs** for direct
   enterprise/aggregator connectivity; request each one's commercial, DLT, technical, and security
   onboarding requirements — these differ per carrier and are not standardized.
5. **Negotiate delivery routes and commercial terms**: per-segment pricing, minimum commitment,
   throughput, DLR (delivery receipt) latency, uptime/SLA, settlement, fraud liability, and
   termination rights.
6. **Complete carrier/DLT registration with Holos as the aggregator**, and support tenant
   Principal Entity (PE) onboarding, header/template approval, consent capture, DND scrubbing, and
   traceability. (`TenantDltRegistrationService` already exists for tenant-side DLT registration
   under the current aggregator-routed model — see D10 in the roadmap; this step is about Holos's
   *own* registration as the aggregator, a different, higher-level registration.)
7. **Build the interconnect**: authenticated HTTPS or SMPP, static-egress/IP allowlisting or a VPN
   where required, mTLS/signature verification, DLR callbacks, inbound MO (mobile-originated)
   handling, and failure/retry contracts.
8. **Build the operations layer in Holos**: route health, throughput limits, provider fallback,
   delivery reconciliation, a credit wallet, a billing ledger, abuse controls, and tenant
   suspension — none of this exists today because Holos has never needed to operate a route itself,
   only to call one.
9. **Run carrier certification/UAT** using approved templates and test recipients; validate
   delivery receipts, sender IDs, consent enforcement, DLT rejections, and invoice reconciliation.
10. **Launch only with small verified tenants**, then add a second direct route once delivery and
    support performance are measurably proven on the first.

### Regulatory grounding

TRAI's framework requires registration, template/header controls, consent handling, and traceable
delivery for commercial messaging:

- [TRAI advice to senders](https://trai.gov.in/advice-to-senders)
- [TRAI advice to telemarketers](https://trai.gov.in/advice-telemarketers)

Re-verify both against TRAI's current published guidance before acting — like every compliance
claim in this codebase's docs, regulatory requirements can move and the published source, not this
document, is authoritative.

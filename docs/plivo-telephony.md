# Plivo telephony integration

Holos now has a provider-specific Plivo control plane while the existing Exotel provisioning flow remains unchanged.

For the multi-tenant, white-label operating model (Holos as Plivo parent/reseller, one subaccount
per tenant) — what already exists (`PlivoSubaccountClient`, tenant-scoped number/SIP management),
what's still a gap (live calls are not yet confirmed to route through a tenant's own subaccount),
and the full onboarding path — see `docs/plivo-multi-tenant-onboarding.md`.

## Capabilities

- Search Plivo local, mobile, toll-free, national, and fixed numbers with country, region, city, pattern, NPANXX, service, and pagination filters.
- Purchase, list, and release numbers with a tenant-owned durable record. Purchases and releases are disabled by default.
- Track number port-in orders, including LOA/invoice references, masked carrier references, country validation, and status history. Plivo's documented port-in path is currently a console workflow, so `submit` marks Holos' local handoff to the provider instead of claiming a REST submission.
- Manage Zentrunk trunks, IP ACLs, digest-auth credentials, and origination URIs. An inbound trunk accepts `primaryUriUuid` and `fallbackUriUuid` for automatic URI fallback.
- Build and submit a SIP REFER command for a live SIP dialog. The default transport logs a safe queue event; a deployed SIP/media gateway must implement `SipReferCommandPort` to put the RFC command onto the actual dialog.
- Select among tenant-configured carrier/trunk routes using country, region, carrier, priority, and the latest latency/jitter/MOS/packet-loss sample. This is a Holos admission layer above provider routing, so it can make a deterministic failover decision without pretending to control Plivo's internal carrier interconnect.
- Register caller identities with provider verification state, STIR/SHAKEN status/attestation, and CNAM/brand status. US outbound calls are admitted only when the selected identity is provider-verified and has a verified STIR result; Holos never fabricates a carrier signature.
- Apply tenant geo allow/block rules, high-risk prefix/DNC/velocity signals, suspicious-call thresholds, and immutable masked routing decisions before an outbound call is handed to a provider.

## Configuration

Set these in the runtime environment only after a tenant credential or platform account is ready:

```dotenv
PLIVO_AUTH_ID=
PLIVO_AUTH_TOKEN=
PLIVO_BASE_URL=https://api.plivo.com
PLIVO_SIP_TRUNK_DOMAIN=your-trunk.zt.plivo.com
PLIVO_NUMBER_MANAGEMENT_ENABLED=true
PLIVO_SIP_MANAGEMENT_ENABLED=true
PLIVO_ALLOW_PURCHASES=false
PLIVO_ALLOW_RELEASES=false
PLIVO_REFER_TRANSPORT=logging
```

The tenant's `PLIVO` telephony credential is preferred when present; the platform `PLIVO_AUTH_ID`/`PLIVO_AUTH_TOKEN` values are the fallback. Keep `PLIVO_ALLOW_PURCHASES` and `PLIVO_ALLOW_RELEASES` false until an operator has approved the account and spend controls.

## API surface

All tenant management endpoints require the existing tenant-admin authorization and are feature-gated:

```text
GET    /api/v1/tenants/{tenantId}/plivo/numbers
GET    /api/v1/tenants/{tenantId}/plivo/numbers/owned
POST   /api/v1/tenants/{tenantId}/plivo/numbers
DELETE /api/v1/tenants/{tenantId}/plivo/numbers/{id}

GET    /api/v1/tenants/{tenantId}/plivo/port-in
POST   /api/v1/tenants/{tenantId}/plivo/port-in
POST   /api/v1/tenants/{tenantId}/plivo/port-in/{id}/submit
PUT    /api/v1/tenants/{tenantId}/plivo/port-in/{id}/status
DELETE /api/v1/tenants/{tenantId}/plivo/port-in/{id}

GET/POST/PUT/DELETE /api/v1/tenants/{tenantId}/plivo/sip/trunks[/{id}]
GET/POST/PUT/DELETE /api/v1/tenants/{tenantId}/plivo/sip/ip-acls[/{id}]
GET/POST/PUT/DELETE /api/v1/tenants/{tenantId}/plivo/sip/credentials[/{id}]
GET/POST/PUT/DELETE /api/v1/tenants/{tenantId}/plivo/sip/uris[/{id}]

POST   /api/v1/tenants/{tenantId}/plivo/sip/refer
```

The provider-neutral routing surface is available at:

```text
GET/POST /api/v1/tenants/{tenantId}/telephony/routing/routes
POST     /api/v1/tenants/{tenantId}/telephony/routing/routes/{routeId}/health
GET      /api/v1/tenants/{tenantId}/telephony/routing/routes/{routeId}/health/latest
POST     /api/v1/tenants/{tenantId}/telephony/routing/evaluate

GET/POST /api/v1/tenants/{tenantId}/telephony/routing/caller-identities
GET      /api/v1/tenants/{tenantId}/telephony/routing/caller-identities/{identityId}
POST     /api/v1/tenants/{tenantId}/telephony/routing/caller-identities/{identityId}/provider-status

GET/POST /api/v1/tenants/{tenantId}/telephony/routing/geo-policies
GET      /api/v1/tenants/{tenantId}/telephony/routing/decisions
```

Stream lifecycle state is available at:

```text
GET  /api/v1/tenants/{tenantId}/telephony/streams[?sessionId={sessionId}]
GET  /api/v1/tenants/{tenantId}/telephony/streams/{lifecycleId}
POST /api/v1/tenants/{tenantId}/telephony/streams/callbacks
```

The callback body is provider-neutral:

```json
{
  "provider": "TWILIO",
  "status": "STARTED",
  "sessionId": "call-123",
  "streamId": "MZ123",
  "durationMillis": null,
  "reason": null,
  "occurredAt": "2026-08-25T10:00:00Z",
  "providerEventId": "provider-event-123"
}
```

The media WebSocket records browser/provider `start`, client `stop`, normal close, abnormal close,
and transport errors automatically. Optional signed adapter callbacks are accepted at
`POST /voice/twilio/stream/status` and `POST /voice/exotel/stream/status`; they reconcile against
an already-known stream and never trust a tenant id supplied by the provider. Lifecycle transitions
publish `VoiceStreamStarted`, `VoiceStreamStopped`, or `VoiceStreamFailed` through the existing
outbox, including the derived duration and bounded reason.

`POST /evaluate` returns `ALLOWED`, `REVIEW`, or `BLOCKED`. A `REVIEW` or `BLOCKED` result must stop the dial attempt. To create a deny-by-default tenant, add an outbound `*` geo policy with action `BLOCK`, then add explicit country `ALLOW` policies for approved destinations. Route health is reported by a carrier adapter or CDR/Call Insights ingestion job; a route's configured latency/jitter/MOS thresholds are enforced when a sample exists.

## What remains provider-side

Plivo's own documentation says it automatically signs eligible US outbound calls and exposes STIR verification in CDR/webhook data; A-level verification depends on using a Plivo DID owned by the originating account. CNAM/brand registration and provider caller-ID verification still need to be completed in the provider account, after which the provider result can be applied through Holos' status handoff. Plivo also enforces its own Geo Permissions and high-risk prefix controls, so Holos' policy is an additional tenant guardrail rather than a replacement for the provider controls.

The REFER request requires the live dialog identifiers (`Call-ID`, from/to/contact URIs, and CSeq), a `.zt.plivo.com` trunk domain, and an E.164 transfer target. That prevents an operator API call from pretending it can transfer a call for which Holos does not own the SIP dialog.

## Provider references

- [Plivo Phone Numbers API](https://www.plivo.com/docs/numbers/phone-numbers)
- [Plivo Account Phone Numbers](https://www.plivo.com/docs/numbers/account-phone-numbers)
- [Plivo Number Porting](https://www.plivo.com/docs/numbers/number-porting)
- [Plivo Zentrunk API](https://www.plivo.com/docs/sip-trunking/api/overview)
- [Trunks](https://www.plivo.com/docs/sip-trunking/api/trunks)
- [IP access control lists](https://www.plivo.com/docs/sip-trunking/api/ip-access-control-lists)
- [SIP credentials](https://www.plivo.com/docs/sip-trunking/api/credentials)
- [Origination URIs](https://www.plivo.com/docs/sip-trunking/api/origination-uris)
- [SIP REFER](https://www.plivo.com/docs/sip-trunking/concepts/sip-refer)
- [STIR/SHAKEN](https://www.plivo.com/docs/voice/concepts/stir-shaken)
- [Verified Caller ID](https://www.plivo.com/docs/voice/concepts/verified-caller-id)
- [CNAM lookup](https://www.plivo.com/docs/numbers/cnam-lookup/)
- [Geo Permissions](https://docs.plivo.com/docs/voice/concepts/geo-permissions)
- [Call Insights](https://www.plivo.com/docs/voice/call-insights)

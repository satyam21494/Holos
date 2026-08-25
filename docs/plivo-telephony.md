# Plivo telephony integration

Holos now has a provider-specific Plivo control plane while the existing Exotel provisioning flow remains unchanged.

## Capabilities

- Search Plivo local, mobile, toll-free, national, and fixed numbers with country, region, city, pattern, NPANXX, service, and pagination filters.
- Purchase, list, and release numbers with a tenant-owned durable record. Purchases and releases are disabled by default.
- Track number port-in orders, including LOA/invoice references, masked carrier references, country validation, and status history. Plivo's documented port-in path is currently a console workflow, so `submit` marks Holos' local handoff to the provider instead of claiming a REST submission.
- Manage Zentrunk trunks, IP ACLs, digest-auth credentials, and origination URIs. An inbound trunk accepts `primaryUriUuid` and `fallbackUriUuid` for automatic URI fallback.
- Build and submit a SIP REFER command for a live SIP dialog. The default transport logs a safe queue event; a deployed SIP/media gateway must implement `SipReferCommandPort` to put the RFC command onto the actual dialog.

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

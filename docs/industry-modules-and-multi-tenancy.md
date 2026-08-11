# Industry Modules And Multi-Tenancy

Holos uses one shared platform with separate industry modules. A module owns its intent catalog, workflow keys, prompt policy extensions, business adapters, and compliance profile. Voice transport, conversation memory, transcript redaction, handoff, audit events, and observability remain shared platform capabilities.

## Registered modules

| Module | Slug | Initial workflow surface |
| --- | --- | --- |
| Consumer services | `consumer-services` | FAQ, appointments, service status, technician ETA, payment links, handoff |
| Financial services | `financial-services` | Authentication, balance, card block, loan/EMI, handoff |
| Healthcare | `healthcare` | Appointments, clinic FAQ, care navigation, handoff |
| Hotels | `hotels` | Reservations, guest services, handoff |
| Insurance | `insurance` | Policy FAQ, coverage, claims, handoff |
| Restaurants | `restaurants` | Menu FAQ, reservations, order status, delivery issues, handoff |
| Retail | `retail` | Product FAQ, order status, returns, delivery issues, handoff |
| Telecom | `telecom` | Plans, billing, outage status, technical support, handoff |
| Utilities | `utilities` | Billing, payment links, outages, service requests, handoff |

Each module is registered as an independent Spring component under `com.bankvoiceagent.industry.<vertical>`. Adding a new vertical requires adding its module component and workflow adapters; it does not require copying the application.

## Tenant model

A tenant is a business customer of Holos. End customers are represented inside workflows by opaque `customerReference` values. Tenant IDs are lowercase slugs and are used as the partition key for tenant-owned requests and call sessions.

Onboard a consumer-services business:

```http
POST /api/v1/platform/tenants
Content-Type: application/json

{
  "tenantId": "acme-home-services",
  "displayName": "Acme Home Services",
  "industry": "CONSUMER_SERVICES",
  "timezone": "Asia/Kolkata",
  "defaultLanguage": "en-IN",
  "ownerEmail": "ops@example.com"
}
```

List available modules with `GET /api/v1/platform/industry-modules`. List onboarded businesses with `GET /api/v1/platform/tenants`.

## Consumer-services request boundary

The first consumer-services tenant-scoped surface is:

```http
POST /api/v1/tenants/{tenantId}/consumer-services/requests
GET  /api/v1/tenants/{tenantId}/consumer-services/requests
GET  /api/v1/tenants/{tenantId}/consumer-services/requests/{requestId}
```

The initial implementation persists a generic request with a type, opaque customer reference, summary, external reference, status, and tenant ID. It publishes `TenantOnboarded` and `ConsumerServiceRequestCreated` audit events through the existing outbox.

The same request contract is now available for every non-financial module through its own route:

```http
POST /api/v1/tenants/{tenantId}/healthcare/requests
POST /api/v1/tenants/{tenantId}/hotels/requests
POST /api/v1/tenants/{tenantId}/insurance/requests
POST /api/v1/tenants/{tenantId}/restaurants/requests
POST /api/v1/tenants/{tenantId}/retail/requests
POST /api/v1/tenants/{tenantId}/telecom/requests
POST /api/v1/tenants/{tenantId}/utilities/requests
```

Each route has matching `GET` collection and `GET /{requestId}` endpoints. The shared workflow service validates both the tenant's configured industry and the workflow key registered by that module. Financial services intentionally remains on the existing banking workflow boundary.

## Tenant isolation rules

- Every tenant-owned table carries `tenant_id` and has a tenant-oriented index.
- Consumer request reads require an active tenant and query by both tenant ID and request ID.
- AI sessions accept an optional `tenantId`; unknown tenants are rejected, while the existing `platform-demo` browser demo remains available.
- A tenant can only create and read requests through its assigned industry's route.
- Do not place phone numbers, email addresses, payment data, or medical data in `customerReference` or event payloads. Use an opaque CRM/customer identifier and keep provider credentials in secrets.

## Next implementation slice

The next consumer-services slice should replace the generic request adapter with tenant-configured adapters for scheduling, CRM, dispatch, and payment-link providers. Each adapter should implement the same interface, while tenant configuration selects provider credentials and workflow policy without changing the conversation engine.

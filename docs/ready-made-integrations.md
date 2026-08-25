# Ready-made integrations

Holos now has provider-neutral integration boundaries for customer operations. Every connection is
tenant-scoped, credentials are masked on read APIs, and live network calls are opt-in.

## CRM and support desks

`CrmProvider` supports `ZOHO`, `LEADSQUARED`, `HUBSPOT`, `SALESFORCE`, `ZENDESK`, and `FRESHDESK`.
Connect with `PUT /api/v1/tenants/{tenantId}/crm/connection`, then explicitly sync an interaction
with `POST /api/v1/tenants/{tenantId}/crm/sync`. Use `CRM_PROVIDER=tenant-routed` to enable real
provider calls; the default is `mock`.

For Zendesk and Freshdesk, `apiDomain` is the tenant subdomain URL, `accessToken` is the provider
token/API key, and `secondaryCredential` is reserved for a provider-specific secret when required.
The adapter creates a support ticket with the redacted conversation summary and requester context.

## Calendar

`CalendarProvider` supports `GOOGLE_CALENDAR`, `CALENDLY`, and `CAL_COM`.

- `PUT /api/v1/tenants/{tenantId}/calendar/connection`
- `GET /api/v1/tenants/{tenantId}/calendar/availability?serviceType=...&from=...&to=...`
- `POST /api/v1/tenants/{tenantId}/calendar/bookings`
- `DELETE /api/v1/tenants/{tenantId}/calendar/bookings/{appointmentId}`

`secondaryCredential` is the Google calendar ID, Calendly event type URI, or Cal.com event type
slug. Use `CALENDAR_PROVIDER=tenant-routed` together with `agent.integration.scheduling.provider=
tenant-routed` when the workflow engine should use the connected calendar instead of the in-memory
demo adapter. All booking and connection changes emit auditable domain events.

## Data sources

`DataSourceProvider` supports `NOTION`, `AIRTABLE`, `GOOGLE_SHEETS`, `POSTGRESQL`, `BIGQUERY`, and
`MONGODB`. A tenant can have multiple named connections:

- `PUT /api/v1/tenants/{tenantId}/data-sources/{name}/connection`
- `GET /api/v1/tenants/{tenantId}/data-sources`
- `POST /api/v1/tenants/{tenantId}/data-sources/{name}/query`
- `DELETE /api/v1/tenants/{tenantId}/data-sources/{name}/connection`

Queries are read-only by policy. PostgreSQL uses `apiDomain` as the JDBC URL, `secondaryCredential`
as the database username, and `accessToken` as the password. BigQuery uses `secondaryCredential` as
the project ID. MongoDB uses the Atlas Data API endpoint in `apiDomain` and JSON configuration with
`dataSource` and `database` keys. Notion uses a database ID; Airtable uses `baseId/table`; Sheets
uses a spreadsheet ID and an optional A1 range in `query`.

Set `DATASOURCE_PROVIDER=tenant-routed` only after credentials, scopes, egress, and provider rate
limits have been reviewed. Every query is capped at 1,000 rows and emits a tenant audit event.

## Production checklist

1. Store access tokens in OCI Vault or an equivalent secret manager and replace the plain columns with
   ciphertext/key references before handling production data.
2. Grant least-privilege scopes: read contacts/tickets, free/busy plus event write only where needed,
   and read-only data-source scopes.
3. Configure allowlisted egress, provider webhooks for refresh/revocation, timeout/retry budgets, and
   per-tenant quotas before enabling `tenant-routed`.
4. Keep PII redaction and audit retention enabled. Never place raw provider responses, credentials, or
   full customer records in prompts, logs, or event payloads.

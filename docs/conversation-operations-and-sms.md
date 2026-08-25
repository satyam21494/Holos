# Conversation Operations and SMS Controls

This slice adds the tenant-scoped control plane for live voice operations and outbound SMS. The
default providers remain safe mocks; real telephony and messaging adapters can be enabled without
changing the API contract.

## Session and live call operations

| Capability | Endpoint |
| --- | --- |
| Inject user, tenant, channel, provider, and arbitrary session metadata | `PUT /api/v1/tenants/{tenantId}/calls/{sessionId}/metadata` |
| Read injected session metadata | `GET /api/v1/tenants/{tenantId}/calls/{sessionId}/metadata` |
| Create/list queues | `POST/GET /api/v1/tenants/{tenantId}/call-queues` |
| Add agents to a queue | `POST /api/v1/tenants/{tenantId}/call-queues/{queueId}/members` |
| Enqueue, assign, accept, abandon, and complete calls | `POST /api/v1/tenants/{tenantId}/call-queues/{queueId}/entries` plus the entry actions under the same queue path |
| Blind or assisted transfer | `POST /api/v1/tenants/{tenantId}/calls/{sessionId}/supervision/transfer` |
| Supervisor whisper/coaching | `POST /api/v1/tenants/{tenantId}/calls/{sessionId}/supervision/whisper` and `/coaching` |
| Review supervision actions | `GET /api/v1/tenants/{tenantId}/calls/{sessionId}/supervision/actions` |
| Ingest/list recording metadata | `POST/GET /api/v1/tenants/{tenantId}/calls/{sessionId}/recordings` |
| Read, update, generate summaries, and add operator notes | `GET/PUT /api/v1/tenants/{tenantId}/calls/{sessionId}/summary`, `POST .../summary/generate`, `POST .../notes` |

The inbound voice TwiML now carries `sessionId`, `tenantId`, provider, channel, and optional
`userId` as stream parameters. Those parameters are available to a provider media adapter and can
be persisted through the metadata endpoint. Every queue, transfer, coaching, recording, summary,
and note mutation emits a tenant-scoped audit event.

## SMS delivery and workflows

| Capability | Endpoint |
| --- | --- |
| Send an SMS and inspect delivery ledger | `POST/GET /api/v1/tenants/{tenantId}/sms/messages` and `/sms/deliveries` |
| Receive provider delivery receipts | `POST /webhooks/sms/delivery` |
| Create, activate, pause, and inspect workflows | `POST/GET /api/v1/tenants/{tenantId}/sms-workflows`, `POST .../{workflowId}/activate|pause` |
| Trigger marketing or abandoned-cart SMS | `POST .../sms-workflows/{workflowId}/trigger` or `/abandoned-cart-events` |
| Inspect workflow executions | `GET .../sms-workflows/{workflowId}/executions` |

Marketing workflows enforce the existing contact consent and DNC state. Templates use simple
`{{variable}}` interpolation. Delivery is recorded before provider dispatch, so blocked, accepted,
failed, and delivered outcomes are visible to operators. The internal FraudShield policy currently
protects three dimensions: per-recipient hourly velocity, per-tenant minute velocity, and repeated
same-message hourly sends.

## Configuration

```yaml
agent:
  provider:
    sms: mock # use market-routed after provider credentials are connected

holos:
  sms:
    fraud:
      max-per-recipient-hour: 5
      max-per-tenant-minute: 120
      max-same-message-hour: 3
```

Use `SMS_PROVIDER=market-routed` for Exotel/Kaleyra/Twilio routing. Provider delivery and recording
callbacks must be exposed through HTTPS and signature-verified in the provider adapter before
production traffic is enabled. The default supervisor control adapter (`holos-control-plane`)
persists and audits whisper/coaching commands; a tenant-specific SIP/CCaaS adapter is still needed
to carry those commands into live media.

## Migration

Flyway migration `V47__conversation_operations_and_sms_controls.sql` creates the new tenant-scoped
tables and adds tenant ownership to recording metadata. It has been validated against the existing
H2 test database and is compatible with the PostgreSQL profile.

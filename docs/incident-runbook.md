# First-Incident Runbook

**E3** in `docs/production-launch-roadmap.md`. Covers the two scenarios that
document explicitly asked for — "the SMS provider is down" and "a tenant's
live calls are failing" — plus the general first-three-steps shape every
other incident should follow.

This assumes **E1** (alerts routed to Slack) and the extended **Grafana
dashboard** (`infra/observability/grafana/provisioning/dashboards/
bank-voice-agent.json`, `Holos Operations`, uid `bank-voice-agent-operations`)
are both live — both were boot-tested end-to-end while writing this (real
Prometheus discovering a real Alertmanager, a real Alertmanager routing a
synthetic `severity=critical` alert to the `slack-critical` receiver, and
Grafana provisioning all 10 panels from that same JSON file). Panel/alert
names below are the real ones, not illustrative placeholders.

## Where to look, in order

1. **Slack** (`#holos-alerts` / `#holos-alerts-critical`, once a real webhook
   replaces `infra/observability/secrets/slack_webhook_url.txt`'s
   placeholder) — the alert name and its `summary`/`description` annotation
   tell you which of the 7 rules in `infra/observability/alerts.yml` fired.
2. **Grafana** → `Holos Operations` dashboard — one panel per alert-driving
   metric (added alongside this runbook specifically so every alert has
   somewhere to look):

   | Alert (`alerts.yml`) | Dashboard panel |
   |---|---|
   | `HolosHigh5xxRate` | HTTP Throughput, HTTP Latency |
   | `HolosDbPoolSaturation` | Database Connections |
   | `HolosKafkaOutboxBacklog` | Kafka Outbox Backlog |
   | `HolosWebhookSignatureFailures` | Webhook Signature Failures |
   | `HolosVerificationFailureSpike` | Verification Failure Spike |
   | `HolosEscalationSpike` | Escalation Spike |
   | `HolosAiProviderHighLatency` | AI Provider Latency |
   | `HolosAiProviderFailures` | AI Provider Failures |

3. **`GET /actuator/health`** — overall app liveness/readiness (probes are
   enabled: `management.endpoint.health.probes.enabled=true`).
4. **`GET /actuator/metrics/<name>`** / **`GET /actuator/prometheus`** — the
   same metrics the dashboard graphs, queryable directly against one
   instance if Grafana itself is unavailable.

## Scenario 1 — "The SMS provider is down"

**What this looks like**: `HolosWebhookSignatureFailures` or
`HolosVerificationFailureSpike` firing (OTP delivery riding on SMS is the
most common path this surfaces through), or a direct report that OTP/
notification SMS aren't arriving. There is currently no dedicated
`sms_send_failures` alert — see "Known gap" below.

**First three steps**:

1. **Confirm it's the provider, not us.** Check which SMS provider is live:
   `SMS_PROVIDER` (`src/main/resources/application.yml`, default `mock`) —
   if it's `mock` in the environment reporting the problem, this isn't a
   real provider outage, it's a config/environment mismatch. If it's a real
   provider (Exotel per Phase 1's stack — see the roadmap's Part 2), check
   that provider's own public status page before assuming the fault is
   ours.
2. **Check the blast radius.** `Verification Failure Spike` and `Escalation
   Spike` panels: is this every tenant/every OTP send, or one tenant's
   fraud-limit rules (`SMS_FRAUD_MAX_PER_RECIPIENT_HOUR`/
   `SMS_FRAUD_MAX_PER_TENANT_MINUTE`) tripping legitimately? A spike
   confined to one tenant is very unlikely to be a real provider outage.
3. **Escalate or wait it out.** If it's a genuine provider-side outage:
   there is no automatic failover to a second SMS provider yet (**A5** in
   the roadmap — Twilio-as-second-provider hasn't been brought up) — this is
   a wait-for-the-vendor situation, not something a redeploy fixes. Post the
   status in the tenant-facing channel this incident affects (**H3**), and
   note the start time for the postmortem; there's no synthetic-transaction
   monitor yet either (**A6**), so vendor-side detection currently depends
   on this alert firing on real traffic, not a canary.

## Scenario 2 — "A tenant's live calls are failing"

**What this looks like**: `HolosEscalationSpike` (calls are being punted to
a human at an abnormal rate) and/or `HolosAiProviderFailures`/
`HolosAiProviderHighLatency` firing together — a live call depends on the AI
provider responding in real time, so AI-provider degradation is the most
common root cause behind "calls are failing."

**First three steps**:

1. **Check AI Provider Latency and AI Provider Failures together.** A
   latency spike without a failure spike usually self-resolves (calls are
   slow, not broken) — a failure spike is the more urgent case, since
   `BankingVoiceAgentServiceTest#escalatesWhenCoreBankingServiceIsUnavailable`'s
   own documented behavior is that the app should already be degrading
   gracefully into human escalation, not hard-failing the call. Confirm
   `Escalation Spike` is rising in step with `AI Provider Failures` — if it
   isn't, the AI provider isn't the cause and the escalation spike needs its
   own investigation (a different upstream dependency, or a real product
   issue in the conversation flow).
2. **Check Database Connections for pool saturation.** `HolosDbPoolSaturation`
   firing alongside call failures point at the DB, not the AI provider — a
   saturated Hikari pool (>85% of `DB_POOL_MAX_SIZE`) degrades every
   in-flight call, not just one tenant's.
3. **Escalate with the actual scope.** Is this one tenant (check their
   provider config — a per-tenant credential or a tenant-specific real vs.
   `mock` provider setting) or every tenant on the shared AI provider? A
   single-tenant failure is a config/credential problem investigable now; a
   platform-wide AI-provider failure is a vendor incident — post status
   (H3) and page on-call (H1) if it's ongoing past a few minutes, since a
   live call failing is directly customer-visible in a way most other
   alerts aren't.

## General first-three-steps shape (any alert)

1. **Read the alert's own `summary`/`description`** in Slack before touching
   anything — every rule in `alerts.yml` already states in plain language
   what threshold it crossed.
2. **Open the matching Grafana panel** (table above) to see whether it's a
   sustained condition or a single spike that may already be resolving —
   Alertmanager's `for: 5m`/`for: 10m` on every rule means it only fired
   because the condition held for that whole window, so don't assume it's
   already over.
3. **Decide scope before acting**: one tenant vs. all tenants, one instance
   vs. every instance. Everything in this codebase is tenant-scoped by
   design (see `docs/production-launch-roadmap.md`'s Track D/compliance
   notes) — a single-tenant symptom is very rarely a platform-wide incident,
   and treating it as one wastes the response.

## Known gaps this runbook doesn't paper over

- **No dedicated SMS/WhatsApp/CRM send-failure alert** — today's alert set
  (`alerts.yml`) covers HTTP/DB/Kafka/AI-provider/security-relevant spikes,
  but not "the SMS provider's API is returning errors" directly; that
  currently surfaces indirectly via `HolosVerificationFailureSpike` or a
  direct customer/tenant report. Worth a dedicated alert once A1/A2 put a
  real provider into production traffic.
- **No synthetic/canary transaction** (**A6**) — every alert here is reactive
  to real traffic, not a proactive check that would catch a vendor-side API
  change before a real customer does.
- **No automatic second-provider failover** (**A5**) — an SMS/WhatsApp
  outage today is a wait-it-out situation for exactly the provider category
  affected, not a failover.
- **On-call owner is not yet decided** (**H1**) — this runbook assumes
  someone is watching `#holos-alerts-critical`; until H1 is answered, that's
  not guaranteed.

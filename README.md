# Holos

Realtime AI voice-agent starter for replacing routine high-trust customer-care phone calls.

This project is a Spring Boot scaffold with explicit banking safety boundaries:

- Phone entrypoint for a SIP/Twilio-style inbound call webhook.
- WebSocket media endpoint for realtime call streams.
- Browser voice demo using WebSocket, Web Speech recognition, and speech synthesis.
- Admin dashboard for calls, intents, escalations, blocked-card cases, handling time, and audit logs.
- Provider boundary for OpenAI Realtime, OpenAI SIP, Twilio Media Streams, or another voice provider.
- Banking intent routing for balances, card blocks, loans, branches, fraud, and escalation.
- Complete banking workflows: card block, balance inquiry, and loan/EMI inquiry.
- Provider-switchable core banking integration with mock/generic HTTP adapters:
  a single vendor-agnostic, JSONPath-configurable adapter (bearer/API-key/OAuth2
  auth, mTLS, bounded retries, idempotent card blocking) that any bank/NBFC
  partner's API maps onto without a bank-specific adapter. (A bank-specific
  ICICI adapter existed in an earlier revision; removed for now — see git
  history if reviving it.)
- Risk-based authentication with IAM/KYC lookup, OTP, device/call risk, voice-biometric assertions, durable short-lived proofs, and human step-up.
- AI orchestration with intent detection, prompt policy, tool-style workflow routing, call memory, transcript redaction, and human handoff rules.
- Core backend foundation: Flyway migrations, OpenAPI docs, actuator health/metrics, request correlation, transactional outbox, Docker, and CI.
- Production readiness assets: PostgreSQL, Redis, Kafka-compatible Redpanda, Docker Compose, Kubernetes manifests, Terraform skeleton, Prometheus, Grafana, CI/CD, and security notes.
- Verification and escalation guardrails before account data or risky account actions.
- Transcript redaction for cards, long numeric identifiers, email addresses, OTPs, PINs, and CVVs.
- Vibe Agent Studio: plain-language, policy-bounded flow proposals that require explicit review
  before creating a new draft version.

## Architecture

```mermaid
flowchart LR
    Phone["Customer phone call"] --> Provider["Telecom provider or SIP trunk"]
    Provider --> Inbound["/voice/inbound or /openai/realtime/incoming"]
    Provider <--> Media["/media-stream WebSocket"]
    Media --> Agent["BankingVoiceAgentService"]
    Agent --> Intent["IntentClassifier"]
    Agent --> Guardrails["PolicyGuardrailService"]
    Agent --> Router["WorkflowToolRouter"]
    Router --> Workflows["Card, Balance, Loan Workflows"]
    Agent --> Auth["IAM, KYC, risk, OTP, and biometrics"]
    Agent --> Realtime["RealtimeSessionClient"]
    Realtime --> Model["Realtime speech model"]
    Agent --> Human["Human banker escalation"]
```

Portfolio diagrams and the full showcase narrative are in:

```text
docs/portfolio/architecture-diagrams.md
docs/portfolio/cost-analysis.md
docs/portfolio/contra-showcase.md
```

## Local Run

```bash
mvn spring-boot:run
```

Then check:

```bash
curl http://localhost:8080/health
```

The default realtime provider is `mock`, so you can run the service without API keys.

Useful local endpoints:

```text
https://holos.co.in/
https://holos.co.in/voice/demo
https://holos.co.in/admin/dashboard
https://holos.co.in/health
https://holos.co.in/api-docs
https://holos.co.in/swagger-ui.html
https://holos.co.in/actuator/health
https://holos.co.in/actuator/prometheus
```

The root page is the public Holos product site. It links into the browser voice lab, the operations dashboard, API documentation, health, and metrics.

Production base URL: `https://holos.co.in`

### Demo data

To check the UI against realistic data instead of empty states, run with the `demo-seed` profile.
No env vars need exporting first — a `demo-seed`-only `EnvironmentPostProcessor` fills in dev
encryption keys automatically:

```bash
SPRING_PROFILES_ACTIVE=demo-seed mvn spring-boot:run
```

`DemoDataSeeder` (`com.holos.devtools`) populates **one** tenant (`demo-tenant-01`) on startup with
real, substantial volume in every section this codebase has a UI for — not just a handful of
illustrative rows:

- ~10,000 each of: completed calls + real transcripts, QA results, post-call analysis results,
  phone numbers, campaign targets (10 campaigns × 1,000), and knowledge base chunks.
- A published agent (+4 draft versions), a telephony credential, an activated India DLT
  registration, a CRM connection (LeadSquared), 5 webhook subscriptions, 60 monthly billing
  invoices (5 years), and 500 SMS + 500 WhatsApp delivery records.
- Plus 3 platform-wide status incidents (one resolved, one active, one CERT-In-reportable and
  reported).

The tenant's real API key is logged at startup; sign in at `/signin.html` with workspace id
`demo-tenant-01` and that key. Safe to re-run — skips seeding if the tenant already exists. Only
active under this profile, so it never runs against a real deployment.

This creates roughly 110,000+ rows total, all held in H2's in-memory database (JVM heap, not
disk) — give the JVM real headroom for a full run:

```bash
SPRING_PROFILES_ACTIVE=demo-seed mvn spring-boot:run -Dspring-boot.run.jvmArguments="-Xmx2g"
```

**Not seeded**: webhook *deliveries* (as opposed to the subscriptions themselves) — a real
delivery is tied to a real transactional-outbox event, and fabricating that pipeline correctly was
judged out of scope for this pass.

## Vibe Agent Studio

The Agent Builder includes a review-first no-code path from an intended customer outcome to a
validated flow draft. It is bounded by the tenant's permitted workflows and tools; it cannot
execute free-form generated code or publish directly. See
[docs/vibe-agent-studio.md](</Users/satyamsingh/Documents/AI Voice Agents/docs/vibe-agent-studio.md>)
for its API lifecycle, safety model, and optional model-provider configuration.

## IntelliJ Setup

See [docs/intellij-start.md](/Users/satyamsingh/Documents/AI%20Voice%20Agents/docs/intellij-start.md).

## Local Infrastructure

The app runs with H2 by default. For a production-like local environment:

```bash
docker compose -f infra/docker-compose.yml up -d
SPRING_PROFILES_ACTIVE=docker mvn spring-boot:run
```

This starts PostgreSQL, Redis, and Redpanda-compatible Kafka.

To run the app inside Docker as well:

```bash
docker compose -f infra/docker-compose.yml --profile app up --build
```

To run local monitoring separately:

```bash
docker compose -f infra/docker-compose.yml --profile app --profile observability up --build
```

Then open:

```text
http://localhost:9090
http://localhost:3000
```

## Banking Workflows

Every protected workflow requires a verified `authenticationSessionId` tied to the same customer. The local mock OTP is `654321`; submit it only through a secure OTP endpoint or DTMF, never as transcript text.

The default `BANK_API_PROVIDER=mock` uses local responses. Set
`BANK_API_PROVIDER=http` only after adding sandbox configuration. See
[docs/bank-api-integration.md](</Users/satyamsingh/Documents/AI Voice Agents/docs/bank-api-integration.md>)
for the canonical, vendor-agnostic provider boundary — the same generic adapter
any bank/NBFC partner's API maps onto. (A bank-specific ICICI adapter and its
own doc existed in an earlier revision; removed for now.)

The complete authentication flow is documented in [docs/customer-authentication.md](</Users/satyamsingh/Documents/AI Voice Agents/docs/customer-authentication.md>).

Importable API collections:

```text
docs/api/bank-voice-agent.postman_collection.json
docs/api/card-block.http
```

### Block Card

```bash
curl -X POST http://localhost:8080/api/v1/card-block-requests \
  -H 'Content-Type: application/json' \
  -d '{
    "customerId": "cust_9876543210",
    "authenticationSessionId": "auth_returned_by_customer_auth",
    "callSessionId": "demo-call",
    "reason": "Customer reported stolen card"
  }'
```

### Balance Inquiry

```bash
curl -X POST http://localhost:8080/api/v1/balance-inquiries \
  -H 'Content-Type: application/json' \
  -d '{
    "customerId": "cust_9876543210",
    "authenticationSessionId": "auth_returned_by_customer_auth",
    "callSessionId": "demo-call",
    "accountType": "SAVINGS"
  }'
```

### Loan/EMI Inquiry

```bash
curl -X POST http://localhost:8080/api/v1/loan-emi-inquiries \
  -H 'Content-Type: application/json' \
  -d '{
    "customerId": "cust_9876543210",
    "authenticationSessionId": "auth_returned_by_customer_auth",
    "callSessionId": "demo-call",
    "loanType": "HOME_LOAN"
  }'
```

## AI Orchestrator Demo

Start a session:

```bash
curl -X POST http://localhost:8080/api/v1/ai/sessions \
  -H 'Content-Type: application/json' \
  -d '{
    "sessionId": "demo-ai-call",
    "callerPhoneNumber": "+15551234567"
  }'
```

Ask for a workflow:

```bash
curl -X POST http://localhost:8080/api/v1/ai/sessions/demo-ai-call/turns \
  -H 'Content-Type: application/json' \
  -d '{"text": "What is my savings balance?"}'
```

Complete the secure OTP step. This executes the pending workflow after verification:

```bash
curl -X POST http://localhost:8080/api/v1/ai/sessions/demo-ai-call/secure-otp \
  -H 'Content-Type: application/json' \
  -d '{"otpCode": "654321"}'
```

Inspect redacted memory:

```bash
curl http://localhost:8080/api/v1/ai/sessions/demo-ai-call/memory
```

## Admin Dashboard

Open:

```text
https://holos.co.in/admin/dashboard
```

Dashboard API:

```bash
curl http://localhost:8080/api/v1/admin/dashboard
```

The dashboard shows calls, intent mix, escalations, blocked-card cases, average handling time, and audit logs from the outbox table.

## Voice Interface Demo

Browser voice demo:

```text
https://holos.co.in/voice/demo
```

This uses the browser's speech recognition as the free local STT path and browser speech synthesis for agent replies. Chrome usually gives the smoothest demo.

Raw WebSocket endpoint:

Connect to:

```text
ws://localhost:8080/media-stream?sessionId=demo-call&caller=+15551234567&provider=BROWSER
```

Send a text event:

```json
{"event":"utterance","text":"I need to block my card"}
```

The server responds with an agent event containing the routed intent and whether escalation is required.

Twilio trial setup after exposing the app with ngrok:

```bash
ngrok http 8080
PUBLIC_BASE_URL=https://holos.co.in mvn spring-boot:run
```

Configure the Twilio phone number Voice webhook:

```text
POST https://holos.co.in/voice/twilio/inbound
```

Optional signature validation:

```text
TWILIO_VALIDATE_SIGNATURE=true
TWILIO_AUTH_TOKEN=your_twilio_auth_token
```

Provider-ready endpoints:

```text
POST /voice/twilio/inbound
POST /voice/twilio/status
POST /voice/exotel/inbound
POST /voice/exotel/status
POST /openai/realtime/incoming
```

## Production Integration Plan

1. Use SIP trunking for phone numbers. OpenAI's current Realtime docs describe routing phone calls through a SIP trunk provider to an OpenAI SIP endpoint and receiving `realtime.call.incoming` webhooks.
2. Use WebSocket when your backend needs direct control over the media path. OpenAI's current WebSocket docs show server-side realtime sessions over `wss://api.openai.com/v1/realtime?model=gpt-realtime-2.1`.
3. Implement `OpenAiRealtimeSessionClient` with signed webhook verification, realtime session update events, tool calls for bank APIs, and audio chunk forwarding.
4. Map the implemented IAM/KYC, OTP, device-risk, and voice-biometric HTTP adapters to the bank sandbox contracts.
5. For any bank/NBFC partner, set `BANK_API_PROVIDER=http` and configure the
   generic adapter's endpoints/auth/response-mapping against that partner's
   real API contract (see [docs/bank-api-integration.md](</Users/satyamsingh/Documents/AI Voice Agents/docs/bank-api-integration.md>)) —
   confirm their API matches the canonical shape before considering a
   bank-specific adapter. Branch, fraud, identity, ticketing, and CRM remain
   separate provider integrations.
6. Add call recording consent, retention policy, audit trails, PCI/PII controls, and human takeover workflows before going live.

## Production Readiness

Infrastructure is separated from application code:

```text
infra/docker-compose.yml
infra/k8s/base
infra/oci/terraform
infra/observability
```

See [docs/milestone-6-production-readiness.md](</Users/satyamsingh/Documents/AI Voice Agents/docs/milestone-6-production-readiness.md>) and [OCI production infrastructure](</Users/satyamsingh/Documents/AI Voice Agents/infra/oci/README.md>) for Kubernetes, Terraform, CI/CD, metrics, logging, and security notes.

## Portfolio Package

Milestone 7 packages this project for portfolio and client conversations:

- [Architecture diagrams](</Users/satyamsingh/Documents/AI Voice Agents/docs/portfolio/architecture-diagrams.md>)
- [Cost analysis](</Users/satyamsingh/Documents/AI Voice Agents/docs/portfolio/cost-analysis.md>)
- [Contra showcase write-up](</Users/satyamsingh/Documents/AI Voice Agents/docs/portfolio/contra-showcase.md>)
- [Postman API collection](</Users/satyamsingh/Documents/AI Voice Agents/docs/api/bank-voice-agent.postman_collection.json>)
- [Milestone 7 overview](</Users/satyamsingh/Documents/AI Voice Agents/docs/milestone-7-portfolio-polish.md>)

## Important Banking Rules

- Never ask for full card numbers, PINs, CVVs, passwords, or OTPs.
- Do not reveal balances, account status, or loan details before verification.
- Escalate fraud, disputes, account ownership changes, wire transfers, and failed verification.
- Store redacted transcripts by default.
- Treat generated model output as advisory until checked by deterministic policy code.

## Configuration

Environment variables:

```text
PORT=8080
PUBLIC_BASE_URL=https://holos.co.in
BANK_NAME=Holos
BANK_API_PROVIDER=mock
BANK_API_VENDOR=generic
BANK_API_BASE_URL=
BANK_API_AUTH_TYPE=none
BANK_API_OAUTH2_TOKEN_URL=
BANK_API_OAUTH2_CLIENT_ID=
BANK_API_OAUTH2_CLIENT_SECRET=
CUSTOMER_AUTH_SESSION_TTL=10m
CUSTOMER_AUTH_OTP_TTL=3m
CUSTOMER_AUTH_MAX_ATTEMPTS=3
CUSTOMER_AUTH_VOICE_BIOMETRIC_ENABLED=true
REALTIME_PROVIDER=mock
OPENAI_REALTIME_MODEL=gpt-realtime-2.1
TWILIO_VALIDATE_SIGNATURE=false
TWILIO_AUTH_TOKEN=
EXOTEL_VALIDATE_SIGNATURE=false
EXOTEL_TOKEN=
OPENAI_VALIDATE_WEBHOOK=false
OPENAI_WEBHOOK_SECRET=
```

See `.env.example` for all endpoint, timeout, response mapping, API-key, OAuth2, and mTLS variables.

## Current Status

The core banking HTTP boundary is implemented for customer verification, card blocking, balance inquiry, and loan/EMI inquiry. Activating a real bank still requires its sandbox URL, credentials/certificates, endpoint contract, response mappings, and approved caller-to-customer identifier mapping.

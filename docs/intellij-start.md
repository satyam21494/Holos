# IntelliJ Start Guide

## Required Tools

- IntelliJ IDEA
- JDK 21
- Maven
- Docker Desktop
- Git
- Postman, Bruno, or curl

## Open The Project

Open this folder in IntelliJ:

```text
/Users/satyamsingh/Documents/AI Voice Agents
```

IntelliJ should detect `pom.xml` automatically.

## Run Without Docker

Use the default H2 database:

```bash
mvn spring-boot:run
```

Check health:

```bash
curl http://localhost:8080/health
```

## Run With Local Infrastructure

Start PostgreSQL, Redis, and Redpanda:

```bash
docker compose -f infra/docker-compose.yml up -d
```

Then run:

```bash
SPRING_PROFILES_ACTIVE=docker mvn spring-boot:run
```

For normal runs, prefer:

```bash
SPRING_PROFILES_ACTIVE=docker mvn spring-boot:run
```

The schema is managed by Flyway migrations in:

```text
src/main/resources/db/migration
```

## Test The Banking Workflows

Protected workflows require a verified authentication session. Run the requests in `docs/api/card-block.http` in order: start IAM/KYC and risk assessment, request OTP, verify the local code `654321`, then invoke the card, balance, or loan endpoint with the returned authentication proof.

Never send the OTP as transcript text. The browser and phone paths use the secure OTP endpoint or DTMF.

## Test The AI Orchestrator

Start a call session:

```bash
curl -X POST http://localhost:8080/api/v1/ai/sessions \
  -H 'Content-Type: application/json' \
  -d '{
    "sessionId": "demo-ai-call",
    "callerPhoneNumber": "+15551234567"
  }'
```

Ask for a protected workflow:

```bash
curl -X POST http://localhost:8080/api/v1/ai/sessions/demo-ai-call/turns \
  -H 'Content-Type: application/json' \
  -d '{"text": "What is my savings balance?"}'
```

Verify and route the workflow through the secure endpoint:

```bash
curl -X POST http://localhost:8080/api/v1/ai/sessions/demo-ai-call/secure-otp \
  -H 'Content-Type: application/json' \
  -d '{"otpCode": "654321"}'
```

Inspect memory and prompt policy:

```bash
curl http://localhost:8080/api/v1/ai/sessions/demo-ai-call/memory
curl http://localhost:8080/api/v1/ai/sessions/demo-ai-call/prompt-policy
```

## Open The Admin Dashboard

Open:

```text
http://localhost:8080/admin/dashboard
```

The dashboard shows active and completed calls, intent mix, escalations, blocked-card cases, average handling time, and audit logs.

Dashboard API:

```bash
curl http://localhost:8080/api/v1/admin/dashboard
```

## Test The Voice Interface

Open the free browser voice demo:

```text
http://localhost:8080/voice/demo
```

Use the browser mic button or text fallback. Try:

```text
What is my savings balance?
Please block my lost card
What is my home loan EMI due date?
There is fraud on my account
```

When prompted, enter `654321` in the secure OTP field. Do not speak or send it as transcript text.

Twilio webhook smoke test without credentials:

```bash
curl -X POST http://localhost:8080/voice/twilio/inbound \
  -H 'Content-Type: application/x-www-form-urlencoded' \
  --data-urlencode 'CallSid=demo-twilio-call' \
  --data-urlencode 'From=+15551234567'
```

For a real Twilio trial call:

```bash
ngrok http 8080
PUBLIC_BASE_URL=https://holos.co.in mvn spring-boot:run
```

Then configure your Twilio number Voice webhook:

```text
POST https://holos.co.in/voice/twilio/inbound
```

Later, enable request validation with:

```text
TWILIO_VALIDATE_SIGNATURE=true
TWILIO_AUTH_TOKEN=your_twilio_auth_token
```

## API Docs And Observability

OpenAPI:

```text
http://localhost:8080/swagger-ui.html
http://localhost:8080/api-docs
```

Actuator:

```text
http://localhost:8080/actuator/health
http://localhost:8080/actuator/metrics
http://localhost:8080/actuator/prometheus
```

Every HTTP response includes `X-Correlation-Id`. Pass your own value while debugging or let the app generate one.

## Production Readiness Assets

Local infrastructure:

```bash
docker compose -f infra/docker-compose.yml up -d postgres redis redpanda
```

Local app and monitoring:

```bash
docker compose -f infra/docker-compose.yml --profile app --profile observability up --build
```

Kubernetes manifests:

```bash
kubectl kustomize infra/k8s/base
```

Terraform skeleton:

```bash
terraform -chdir=infra/oci/terraform init -backend=false
terraform -chdir=infra/oci/terraform validate
```

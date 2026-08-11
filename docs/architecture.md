# Architecture

This project is being built as an enterprise AI workflow platform with voice as one adapter.

## First Milestone

The first complete workflows are card blocking, balance inquiry, and loan/EMI inquiry:

```mermaid
sequenceDiagram
    participant C as Caller
    participant V as Voice Gateway
    participant A as AI Orchestrator
    participant I as IAM, KYC, and Risk
    participant W as Banking Workflow
    participant B as Mock Bank Adapter
    participant E as Event Publisher

    C->>V: Banking request
    V->>A: Browser transcript or provider media stream
    A->>A: Redact transcript and update memory
    A->>A: Detect intent and apply prompt policy
    A->>I: Resolve customer, KYC, and risk
    I-->>A: OTP, biometric, or human step-up
    A->>A: Validate short-lived authentication proof
    A->>W: Tool-style workflow route
    W->>W: Revalidate proof and customer binding
    W->>B: Fetch or execute banking action
    B-->>W: Masked banking result
    W->>E: Outbox audit event
    W-->>A: Workflow result
    A-->>C: Safe spoken response
```

## Service Boundaries

- Voice Gateway: phone/SIP/WebSocket adapter.
- Browser Voice Demo: free local speech recognition and speech synthesis.
- Telephony Webhooks: Twilio, Exotel, and OpenAI Realtime phone-call entrypoints.
- AI Orchestrator: intent routing, prompts, realtime model sessions.
- Prompt Policy: model instructions, allowed banking tools, and disclosure constraints.
- Tool Router: deterministic mapping from verified intents to workflow services.
- Conversation Memory: redacted per-call transcript and short call facts.
- Workflow Engine: deterministic banking workflows and policy decisions.
- Bank Connectors: narrow adapters to core banking, card, loan, CRM, and fraud systems.
- Event Publisher: transactional outbox plus Kafka relay for audit, analytics, and notifications.

## Local Development Stack

- Java 21
- Spring Boot 3
- Maven
- H2 by default for zero-setup local runs
- PostgreSQL, Redis, and Redpanda through Docker Compose
- Flyway for schema migrations
- Transactional outbox relay for reliable Kafka/OCI Streaming handoff
- Durable call sessions and redacted transcripts in PostgreSQL
- Redis-backed active call session cache
- Actuator, Prometheus, and OpenAPI for operations and API discovery
- Prometheus and Grafana through the `observability` Compose profile
- Kubernetes manifests under `infra/k8s/base`
- OCI Terraform skeleton under `infra/oci/terraform`
- IntelliJ IDEA for development

## Core Backend Foundation

```mermaid
flowchart TD
    Controller["REST and WebSocket Controllers"] --> Validation["Bean Validation"]
    Validation --> Service["Workflow Services"]
    Service --> Repository["JPA Repositories"]
    Repository --> Database["H2 or PostgreSQL"]
    Service --> Outbox["Transactional Outbox"]
    Outbox --> Publisher["Kafka Outbox Relay"]
    Controller --> Problems["ProblemDetail Error Handler"]
    HTTP["HTTP Request"] --> Correlation["X-Correlation-Id Filter"]
    Correlation --> Controller
    Actuator["Actuator and Prometheus"] --> Ops["Operations"]
    OpenAPI["OpenAPI and Swagger UI"] --> Developers["API Consumers"]
```

## Banking Workflow Matrix

| Workflow | REST API | Service | Provider adapters | Persistence | Audit/outbox events |
| --- | --- | --- | --- | --- | --- |
| Block card | `/api/v1/card-block-requests` | `CardBlockWorkflowService` | `MockBankCardClient` / `HttpBankCardClient` | `card_block_cases` | `CardBlocked`, `CardBlockVerificationFailed` |
| Balance inquiry | `/api/v1/balance-inquiries` | `BalanceInquiryWorkflowService` | `MockBankAccountClient` / `HttpBankAccountClient` | `balance_inquiry_cases` | `BalanceInquiryCompleted`, `BalanceInquiryVerificationFailed` |
| Loan/EMI inquiry | `/api/v1/loan-emi-inquiries` | `LoanEmiInquiryWorkflowService` | `MockBankLoanClient` / `HttpBankLoanClient` | `loan_emi_inquiry_cases` | `LoanEmiInquiryCompleted`, `LoanEmiInquiryVerificationFailed` |

Customer authentication uses provider-switchable IAM/KYC, OTP, device-risk, and voice-biometric clients. Durable authentication sessions are bound to a customer and call, expire automatically, and are revalidated by every protected workflow. All HTTP adapters share the authenticated, timeout-bounded, retrying `CoreBankingHttpGateway`.

## AI Orchestrator Matrix

| Capability | Implementation | Demo/API |
| --- | --- | --- |
| Intent detection | `IntentClassifier` with confidence/rationale | `POST /api/v1/ai/sessions/{sessionId}/turns` |
| Prompt policy | `PromptPolicyService` and tool definitions | `GET /api/v1/ai/sessions/{sessionId}/prompt-policy` |
| Tool routing | `WorkflowToolRouter` | Routes `block_card`, `balance_inquiry`, `loan_emi_inquiry` |
| Conversation memory | `CallSession`, Redis cache, PostgreSQL transcript records, and `ConversationMemory` | `GET /api/v1/ai/sessions/{sessionId}/memory` |
| Transcript redaction | `TranscriptRedactor` | Redacts card numbers, long IDs, email, OTP, PIN, CVV |
| Human handoff | `PolicyGuardrailService` | Fraud, disputes, high-risk actions, explicit agent requests, repeated verification failure |
| Step-up authentication | `CustomerAuthenticationService` | Secure OTP/DTMF, voice-biometric assertion, or human escalation |

## Voice Interface Matrix

| Provider | Entry point | Stream path | Current behavior |
| --- | --- | --- | --- |
| Browser demo | `/voice/demo` | `/media-stream?provider=BROWSER` | Browser speech recognition sends transcript events to the AI orchestrator; browser speech synthesis speaks agent replies. |
| Twilio | `/voice/twilio/inbound` | `/media-stream?provider=TWILIO` | Returns TwiML `<Connect><Stream>` and accepts raw media frames for future STT/OpenAI Realtime forwarding. |
| Exotel | `/voice/exotel/inbound` | `/media-stream?provider=EXOTEL` | Provider-ready webhook and media boundary. |
| OpenAI Realtime phone | `/openai/realtime/incoming` | Provider managed | Accepts incoming call webhooks and starts a session; full audio session update is the next production step. |

Raw provider audio frames are not treated as transcript text. That prevents accidental banking actions before an STT or realtime audio adapter has produced a trusted transcript.

## Production Direction

The production version should split high-churn capabilities into separate services after the first workflows stabilize:

- `voice-gateway-service`
- `ai-orchestrator-service`
- `workflow-service`
- `customer-auth-service`
- `notification-service`
- `audit-service`
- `analytics-service`

The current repository intentionally starts as a modular monolith so the first features are easy to understand, test, and demo.

## Production Infrastructure Boundary

```mermaid
flowchart LR
    Repo["Application Repo"] --> App["src Spring Boot App"]
    Repo --> Infra["infra"]
    Infra --> Compose["Docker Compose Local Stack"]
    Infra --> K8s["Kubernetes Manifests"]
    Infra --> Tf["Terraform Skeleton"]
    Infra --> Obs["Prometheus and Grafana"]
    K8s --> Runtime["Managed Kubernetes"]
    Tf --> Cloud["Cloud Resources"]
    Runtime --> AppPod["Holos Pods"]
    AppPod --> Pg["Managed PostgreSQL"]
    AppPod --> Redis["Managed Redis"]
    AppPod --> Kafka["Managed Kafka or Redpanda"]
    Obs --> Metrics["Actuator Prometheus Metrics"]
```

Application code owns banking behavior. `infra/` owns deployment, monitoring, and cloud resource shape.

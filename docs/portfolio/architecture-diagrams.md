# Architecture Diagrams

These diagrams are written in Mermaid so they render directly in GitHub and most portfolio viewers.

## System Context

```mermaid
flowchart LR
    Caller["Bank Customer"] --> Phone["Phone Call or Browser Mic"]
    Phone --> Voice["Voice Interface"]
    Voice --> Orchestrator["AI Orchestrator"]
    Orchestrator --> Policy["Policy and Safety Guardrails"]
    Orchestrator --> Memory["Conversation Memory"]
    Orchestrator --> Router["Tool-Calling Workflow Router"]
    Router --> Card["Block Card Workflow"]
    Router --> Balance["Balance Inquiry Workflow"]
    Router --> Loan["Loan and EMI Workflow"]
    Card --> BankAdapters["Mock Core Banking Adapters"]
    Balance --> BankAdapters
    Loan --> BankAdapters
    Card --> Outbox["Transactional Audit Outbox"]
    Balance --> Outbox
    Loan --> Outbox
    Outbox --> Dashboard["Admin Dashboard"]
    Outbox --> Relay["Kafka Outbox Relay"]
    Relay --> Kafka["Kafka / OCI Streaming Handoff"]
    Orchestrator --> Handoff["Human Banker Handoff"]
```

## Production Deployment Shape

```mermaid
flowchart TB
    subgraph Edge["Edge and Provider Layer"]
        Twilio["Twilio or Exotel"]
        SIP["OpenAI Realtime SIP"]
        Browser["Browser Voice Demo"]
    end

    subgraph K8s["Kubernetes Namespace"]
        Ingress["TLS Ingress"]
        App["Holos Pods"]
        HPA["HorizontalPodAutoscaler"]
        Svc["ClusterIP Service"]
    end

    subgraph Data["Managed Data Services"]
        Pg["PostgreSQL"]
        Redis["Redis / OCI Cache"]
        Kafka["Kafka / OCI Streaming"]
    end

    subgraph Ops["Operations"]
        Prom["Prometheus"]
        Grafana["Grafana"]
        Logs["Centralized Logs"]
    end

    Twilio --> Ingress
    SIP --> Ingress
    Browser --> Ingress
    Ingress --> Svc
    Svc --> App
    HPA --> App
    App --> Pg
    App --> Redis
    App --> Kafka
    Prom --> App
    Grafana --> Prom
    App --> Logs
```

## Verified Workflow Sequence

```mermaid
sequenceDiagram
    participant Customer
    participant Voice as Voice Interface
    participant AI as AI Orchestrator
    participant Policy as Guardrail Policy
    participant Router as Workflow Router
    participant Workflow as Banking Workflow
    participant Bank as Bank Adapter
    participant Audit as Outbox Audit
    participant Dashboard

    Customer->>Voice: "Please block my lost card"
    Voice->>AI: Redacted transcript text
    AI->>Policy: Evaluate intent and verification state
    Policy-->>AI: Verification required
    AI-->>Voice: Request secure OTP step-up
    Customer->>Voice: Enter OTP using secure keypad
    Voice->>Policy: Verify OTP outside model context
    Policy-->>AI: Authentication proof verified
    AI->>Router: Tool call: block_card
    Router->>Workflow: Create card block case
    Workflow->>Bank: Block card through adapter
    Bank-->>Workflow: Masked card reference
    Workflow->>Audit: Persist CardBlocked event
    Workflow-->>Router: Case ID and user-safe message
    Router-->>AI: Tool result
    AI-->>Voice: "Your card has been blocked..."
    Audit-->>Dashboard: Case and audit log visible
```

## Safety Boundary

```mermaid
flowchart LR
    Transcript["Customer Transcript"] --> Redaction["Transcript Redaction"]
    Redaction --> Intent["Intent Detection"]
    Intent --> Guardrails{"Allowed?"}
    Guardrails -- "Needs verification" --> Verify["Step-Up Verification"]
    Guardrails -- "Unsafe or low confidence" --> Human["Human Handoff"]
    Verify --> Tools["Narrow Banking Tools"]
    Tools --> Filter["Masked Tool Results"]
    Filter --> Response["Spoken Response"]
```

## Modular Monolith To Services

```mermaid
flowchart LR
    Mono["Current Modular Monolith"] --> Split["Scale-Out Split"]
    Split --> VoiceGateway["voice-gateway-service"]
    Split --> AiOrchestrator["ai-orchestrator-service"]
    Split --> WorkflowService["workflow-service"]
    Split --> AuthService["customer-auth-service"]
    Split --> AuditService["audit-service"]
    Split --> AnalyticsService["analytics-service"]
```

# Milestone 3: AI Orchestrator

Status: complete for portfolio-grade development.

## Completed Capabilities

| Capability | Implementation |
| --- | --- |
| Intent detection | `IntentClassifier` returns intent, confidence, and rationale for banking utterances. |
| Prompt policy | `PromptPolicyService` defines model instructions and allowed banking tools. |
| Tool-style routing | `WorkflowToolRouter` maps verified intents to card, balance, and loan workflow services. |
| Conversation memory | `CallSession` stores redacted transcript, verified context, tool history, and memory facts. |
| Transcript redaction | `TranscriptRedactor` redacts card numbers, long IDs, email, OTP, PIN, and CVV. |
| Human handoff | `PolicyGuardrailService` escalates fraud, disputes, high-risk actions, agent requests, low confidence, and repeated failed verification. |

## Demo API

Start a session:

```bash
curl -X POST http://localhost:8080/api/v1/ai/sessions \
  -H 'Content-Type: application/json' \
  -d '{"sessionId":"demo-ai-call","callerPhoneNumber":"+15551234567"}'
```

Ask for balance:

```bash
curl -X POST http://localhost:8080/api/v1/ai/sessions/demo-ai-call/turns \
  -H 'Content-Type: application/json' \
  -d '{"text":"What is my savings balance?"}'
```

Complete secure OTP verification:

```bash
curl -X POST http://localhost:8080/api/v1/ai/sessions/demo-ai-call/secure-otp \
  -H 'Content-Type: application/json' \
  -d '{"otpCode":"654321"}'
```

Inspect redacted memory:

```bash
curl http://localhost:8080/api/v1/ai/sessions/demo-ai-call/memory
```

## Handoff Rules

- Customer explicitly asks for a human agent.
- Customer reports fraud, unauthorized transactions, stolen-account activity, or disputes.
- Customer asks for high-risk actions such as wire transfers, account closure, or phone/email ownership changes.
- Customer fails verification repeatedly.
- Intent confidence is too low for automated handling.

## Safety Boundary

The AI orchestrator does not directly mutate bank data. It routes only through deterministic workflow services, and those services still enforce a durable authentication proof and publish audit events. OTP and biometric secrets never enter the transcript or model tool arguments.

# Milestone 7: Portfolio Polish

This milestone packages the project so it can be shown on Contra, GitHub, LinkedIn, or in client conversations without needing a long verbal explanation.

## Portfolio Assets

- Architecture diagrams: [portfolio/architecture-diagrams.md](portfolio/architecture-diagrams.md)
- Cost analysis: [portfolio/cost-analysis.md](portfolio/cost-analysis.md)
- Contra showcase write-up: [portfolio/contra-showcase.md](portfolio/contra-showcase.md)
- Postman collection: [api/bank-voice-agent.postman_collection.json](api/bank-voice-agent.postman_collection.json)
- HTTP scratch collection: [api/card-block.http](api/card-block.http)

## Showcase Positioning

Use this one-liner:

> Enterprise AI voice-agent platform for high-trust customer-care calls, with secure workflow routing, human handoff, audit logs, observability, and production-ready deployment assets.

## What To Demo

1. Open the browser voice demo.
2. Say: `What is my savings balance?`
3. Enter `654321` in the secure OTP field.
4. Say: `Please block my lost card`
5. Open the admin dashboard and show:
   - Calls
   - Intent mix
   - Blocked-card cases
   - Average handling time
   - Audit logs

## What This Proves

- Backend engineering: Spring Boot, JPA, Flyway, validation, layered services.
- AI engineering: intent detection, prompt policy, tool-style routing, memory, redaction.
- Realtime systems: browser/WebSocket voice demo and provider-ready phone webhooks.
- Banking safety: IAM/KYC lookup, risk-based step-up, secure OTP/biometric boundaries, handoff rules, transcript redaction.
- Production readiness: Docker, Kubernetes, Terraform, CI/CD, Prometheus, Grafana.
- Product thinking: a dashboard and reusable architecture, not just isolated APIs.

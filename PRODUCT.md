<!-- impeccable:product-schema 1 -->

# Holos Product Brief

## Platform

Web marketing site and browser-based product demos backed by a Spring Boot voice-agent platform.

## Users

- Customer experience and contact-center leaders evaluating voice automation.
- Operations teams responsible for resolution quality, escalation, and auditability.
- Developers and integration teams connecting telephony, business systems, and AI providers.
- Security, compliance, and product stakeholders in regulated and high-trust industries.

## Purpose

Holos is an enterprise AI voice-agent platform for natural customer conversations. It listens in real time, detects intent, applies prompt and workflow policy, invokes approved tools, remembers useful context, redacts sensitive transcript data, and hands conversations to people when confidence or policy requires it.

## Positioning

Holos is a conversation operating system, not a banking-only bot. One governed runtime can support financial services, healthcare, travel, retail, telecom, and other service operations. Voice is the first interface; the orchestration, workflow, and audit core is reusable across channels.

## Operating Context

- Browser and WebSocket voice demo for local product exploration.
- Telephony adapters for Twilio, Exotel, and OpenAI Realtime, configured when provider credentials are available.
- Spring Boot APIs for banking workflows, AI orchestration, transcripts, handoff, calls, and audit events.
- Admin dashboard for calls, intents, escalations, handling time, blocked-card cases, and audit logs.
- OCI deployment with Caddy serving the public marketing experience at `holos.co.in`.

## Capabilities

- Low-latency voice turns with interruption-aware conversation flow.
- Intent detection and tool-style workflow routing.
- Governed workflows, verification boundaries, and human handoff rules.
- Conversation memory with transcript redaction.
- Mock banking workflows for card blocking, balance inquiry, and loan or EMI inquiry.
- Operational metrics, call review, and audit history.

## Constraints

- The public OCI host currently serves the static site; backend product routes require a deployed Spring application before they work publicly.
- Telephony and any real bank/NBFC integration's live UAT depend on external credentials, certificates, allowlisting, contracts, and sandbox data.
- Do not invent customer logos, testimonials, adoption numbers, latency benchmarks, or compliance certifications.
- Public product statements must distinguish implemented capabilities from provider configuration still required.

## Brand Commitments

- Use the name Holos and the canonical domain `holos.co.in` everywhere.
- Feel precise, alive, modern, and enterprise-ready without reading as a generic AI template.
- Show the conversation itself as the primary visual subject.
- Use liquid glass as purposeful interface material: bounded refraction, readable contrast, and restrained blur.
- Maintain a multi-industry story, with banking presented as one proven workflow set.

## Evidence

- Runnable Spring Boot implementation and automated test suite in this repository.
- Working browser voice demo, admin dashboard, API documentation, and production infrastructure code.
- No approved public customer proof is available yet; use product evidence and transparent demo states instead.

## Product Principles

1. Let people speak naturally; never force them through a menu-shaped conversation.
2. Let policy decide what an agent may do before a tool runs.
3. Make every automated outcome explainable and reviewable.
4. Preserve context when a human takes over.
5. Prove one valuable conversation before expanding to many.

## Accessibility

- Target WCAG 2.2 AA contrast and keyboard behavior.
- Preserve content and controls when JavaScript, motion, blur, or transparency are unavailable.
- Respect `prefers-reduced-motion` and avoid scroll-jacking.
- Support 375px through wide desktop layouts without horizontal overflow.

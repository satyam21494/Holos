# Contra Showcase Write-Up

## Project Title

Holos: Real-Time AI Customer Care Platform

## One-Line Summary

Enterprise AI voice-agent platform that handles high-trust customer-care calls with real-time voice interfaces, secure workflow routing, human handoff, audit logs, and production-ready infrastructure.

## Short Description

I built a backend-heavy AI voice-agent platform that shows how regulated businesses can automate routine customer-care calls without giving an LLM unsafe control over sensitive actions. The system combines Spring Boot workflows, AI intent orchestration, voice/webhook interfaces, transcript redaction, deterministic guardrails, audit logs, an admin dashboard, and deployment assets for Docker, Kubernetes, Terraform, Prometheus, and Grafana.

## Problem

Banks receive large volumes of repetitive support calls for balance checks, blocked cards, loan EMI details, branch information, and escalation requests. A simple chatbot is not enough because banking workflows require verification, auditability, redaction, safe fallback, and integration with regulated backend systems.

## Solution

This project implements a modular AI voice-agent platform where voice is only one adapter. The core system detects banking intent, verifies the customer, routes safe workflow actions through narrow backend tools, redacts sensitive transcript data, and escalates risky or low-confidence cases to a human banker.

## Key Features

- Browser voice demo using WebSocket, speech recognition, and speech synthesis.
- Twilio, Exotel, and OpenAI Realtime webhook boundaries.
- AI orchestrator with intent detection, prompt policy, tool-style workflow routing, memory, and handoff rules.
- Banking workflows for card blocking, balance inquiry, and loan/EMI inquiry.
- Mock bank adapters that can be replaced with real core banking APIs.
- Transactional audit outbox.
- Admin dashboard for calls, intent mix, escalations, blocked-card cases, handling time, and audit logs.
- Production-ready assets for Docker, Docker Compose, Kubernetes, Terraform, CI/CD, Prometheus, and Grafana.
- Security notes for verification, redaction, webhook validation, human handoff, and PII/PCI boundaries.

## Tech Stack

- Java 21
- Spring Boot 3
- Maven
- PostgreSQL
- Redis
- Kafka-compatible Redpanda
- WebSocket
- Docker and Docker Compose
- Kubernetes
- Terraform
- Prometheus and Grafana
- GitHub Actions
- OpenAPI
- Twilio/Exotel/OpenAI Realtime-ready integration points

## Architecture Highlights

The system is built as a modular monolith first, so the workflows are easy to test and demo. It can later split into:

- Voice gateway service
- AI orchestrator service
- Workflow service
- Customer authentication service
- Audit service
- Analytics service

The most important design choice is that the model does not directly perform banking actions. The AI detects intent and speaks naturally, but deterministic backend policy decides whether a workflow is allowed.

## Demo Script

1. Start the app with `mvn spring-boot:run`.
2. Open `https://holos.co.in/voice/demo`.
3. Ask: `What is my savings balance?`
4. Enter `654321` in the secure OTP field.
5. Ask: `Please block my lost card`.
6. Open `https://holos.co.in/admin/dashboard`.
7. Show the call, intent, blocked-card case, handling time, and audit log.

## Results

- Built end-to-end banking workflows with tests.
- Added AI orchestration and safety guardrails.
- Added browser voice and provider-ready phone integration boundaries.
- Added a working admin dashboard.
- Added production deployment and observability assets.
- Verified with Maven tests and packaging.

## What I Would Do Next

- Replace mock bank adapters with real core banking APIs.
- Add streaming STT/TTS for Twilio or OpenAI Realtime audio.
- Persist call-session history durably.
- Map the implemented customer IAM, OTP, risk, and biometric adapters to a bank sandbox.
- Add alerting for verification failures, escalation spikes, and audit outbox backlog.

## Suggested Contra Tags

- Backend Development
- AI Engineering
- Spring Boot
- Java
- System Design
- AI Agents
- FinTech
- Cloud Architecture
- Kubernetes
- API Development

## Portfolio Headline

Backend and AI engineer building secure, production-oriented voice-agent systems for financial services.

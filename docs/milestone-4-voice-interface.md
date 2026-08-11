# Milestone 4: Voice Interface

Status: complete for portfolio-grade development.

## Completed Capabilities

| Capability | Implementation |
| --- | --- |
| Browser voice demo | `/voice/demo` serves `voice-demo.html` using browser speech recognition, WebSocket, and speech synthesis. |
| WebSocket stream boundary | `/media-stream` accepts browser transcript events and provider audio media events. |
| Twilio integration | `/voice/twilio/inbound` returns TwiML with `<Connect><Stream>` to `/media-stream`; `/voice/twilio/status` accepts callbacks. |
| Exotel integration | `/voice/exotel/inbound` and `/voice/exotel/status` are provider-ready webhook boundaries. |
| OpenAI Realtime phone webhook | `/openai/realtime/incoming` accepts incoming call events and starts an agent session. |
| Twilio phone audio round-trip | Twilio `media` frames are forwarded to OpenAI Realtime and OpenAI audio deltas are streamed back to Twilio. |
| Optional webhook validation | Twilio signature validation, Exotel token validation, and OpenAI shared-secret validation are configurable. |

## Browser Demo

Run the app:

```bash
mvn spring-boot:run
```

Open:

```text
http://localhost:8080/voice/demo
```

The browser demo is the free path. It uses browser speech recognition for customer speech and browser speech synthesis for agent replies.

## Twilio Trial Wiring

Expose local app:

```bash
ngrok http 8080
PUBLIC_BASE_URL=https://holos.co.in mvn spring-boot:run
```

Configure Twilio Voice webhook:

```text
POST https://holos.co.in/voice/twilio/inbound
```

Optional validation:

```text
TWILIO_VALIDATE_SIGNATURE=true
TWILIO_AUTH_TOKEN=your_twilio_auth_token
```

## Current Audio Boundary

The browser demo uses browser speech recognition and speech synthesis. The real phone-call demo uses OpenAI Realtime as the streaming STT/TTS and reasoning layer. Twilio audio frames are accepted through `/media-stream`, forwarded to OpenAI Realtime, and OpenAI audio deltas are returned to Twilio as media events.

## TODO: Production Voice Hardening

- Prove Exotel real media-stream round-trip; webhook boundaries exist, but a live Exotel audio test is still pending.
- Improve transcript visibility and debugging by logging or persisting what OpenAI heard from the caller.
- Add audio recording or debug capture for short test calls, with redaction and explicit consent controls.
- Harden codec handling beyond the current Twilio `g711_ulaw` happy path.
- Add reconnect/fallback behavior if the OpenAI Realtime socket disconnects during a call.
- Configure a real Twilio human-transfer target for escalation instead of demo-only handoff behavior.

## Next Production Step

Prioritize transcript observability first. It will make balance, card-block, loan, and handoff behavior much easier to debug during live phone calls.

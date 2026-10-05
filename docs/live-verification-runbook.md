# Live verification runbook

How to move a row of `docs/capability-matrix.md` from "Live-verified: no" to "yes". Nothing here has been run: this
repository has no provider credentials. Run each section against a **sandbox or test account**, in a staging
deployment, and only then edit the matrix, naming the evidence (date, account type, what was observed).

General rules

- Use a throwaway tenant (`live-check-<date>`), never a customer's.
- Credentials go in through the tenant-scoped API or the secret manager, never in this repository or a chat.
- A pass is an observation in the vendor's own system (a lead in the CRM, an SMS on a handset, an event in the
  calendar), not just an HTTP 200 from Holos.
- Record failures too. A failing section is a finding for the matrix's "Implemented" column, not a reason to skip it.

Start any local run with: `mvn spring-boot:run` (H2, mock providers, `admin`/`admin`), then set the provider property for
the section below (for example `CRM_PROVIDER=tenant-routed`) and restart.

## 1. LeadSquared (CRM, first priority)

Needs: a LeadSquared sandbox or trial account, its **access key** (token), **secret key** and API host
(e.g. `api-in21.leadsquared.com`).

```bash
export H=http://localhost:8080 T=live-check-$(date +%F)
curl -u admin:admin -X POST $H/api/v1/platform/tenants -H 'Content-Type: application/json' \
  -d "{\"tenantId\":\"$T\",\"displayName\":\"Live check\",\"industry\":\"FINANCIAL_SERVICES\"}"
curl -u admin:admin -X PUT $H/api/v1/tenants/$T/crm/connection -H 'Content-Type: application/json' \
  -d '{"provider":"LEADSQUARED","accessToken":"<access key>","secondaryCredential":"<secret key>","apiDomain":"https://<your-host>.leadsquared.com"}'
curl -u admin:admin -X POST $H/api/v1/tenants/$T/crm/sync -H 'Content-Type: application/json' \
  -d '{"customerPhoneNumber":"+91XXXXXXXXXX","customerName":"Live Check","summary":"Live verification"}'
```

Pass: a lead with that phone number exists in LeadSquared, and (if `activityConfig` was set to a custom activity code)
an activity is logged against it.

## 2. Twilio (voice and SMS) and Exotel (India SMS/voice)

Needs: Twilio account SID, auth token and a verified number, or Exotel SID, API key/token and a DLT-registered sender and
template (SMS to Indian numbers is blocked without DLT).

1. Set `SMS_PROVIDER=market-routed` plus the provider's variables from `.env.example`; restart.
2. Send one SMS to your own handset through the tenant SMS API (`docs/conversation-operations-and-sms.md`).
3. Pass: it arrives, and the delivery webhook moves the Holos delivery record to a delivered status.
4. For voice, place one outbound call to your own phone through the outbound-call endpoint documented in
   `docs/plivo-telephony.md` / `docs/milestone-4-voice-interface.md` and confirm audio both ways.

## 3. Calendars

- **Google Calendar:** an OAuth access token with the calendar scope and a test calendar id (`secondaryCredential`).
  Connect through the tenant calendar API, fetch availability for a day with known events, then book a slot returned by
  availability. Pass: the event appears at exactly that time and the busy slots were not offered.
- **Cal.com:** an API key and an event type slug. Same sequence.
- **Calendly:** a **paid-plan** token with `scheduled_events:write` and an event type URI. Booking goes through
  `POST /invitees` and needs the invitee's email; availability through `event_type_available_times`. These calls follow
  Calendly's public developer documentation but have never been run against an account. Pass: the booking shows in
  Calendly and the invitee receives the email.

## 4. Telephony and media path (needs a carrier)

1. Run `media-runtime` with real STT/TTS keys (`SARVAM_*`, `DEEPGRAM_*` or `ELEVENLABS_*`; see `media-runtime/README.md`).
2. Place a call through a carrier trunk into LiveKit SIP (`infra/livekit`), with the Java app reachable by the bridge.
3. Measure with the lab: `python -m holos_media.lab recording.wav` on a recording of the call to see where turns would
   end, and listen for barge-in (interrupt the agent mid-sentence; playback should stop within about the
   `HOLOS_BARGE_IN_MS` window, default 250 ms). Pass: a full conversation with correct turn-taking and no echo-triggered
   interruptions.

## 5. After a successful run

Edit the matching row in `docs/capability-matrix.md`: set Live-verified to `yes (<what was observed>, <date>, <account
type>)`, run `npm run check:matrix`, and commit with the evidence in the message.

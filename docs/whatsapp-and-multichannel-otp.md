# WhatsApp and Multi-channel OTP

Holos now exposes a tenant-scoped messaging layer for transactional WhatsApp and OTP delivery.
The implementation is provider-neutral at the application boundary and keeps provider-specific
credentials and payload translation inside the existing WhatsApp/SMS ports.

## WhatsApp capabilities

Implemented message types:

- approved templates with language and variable substitution;
- HTTPS media messages for images, video, audio, and documents;
- quick-reply buttons, limited to three buttons per message;
- list messages with up to ten sections and ten items per section;
- delivery ledger and provider delivery webhooks;
- tenant-scoped template lifecycle: draft, approved, and paused.

API base:

```text
/api/v1/tenants/{tenantId}/whatsapp
```

Endpoints:

```text
GET  /templates
POST /templates
PUT  /templates/{templateId}
POST /templates/{templateId}/approve
GET  /deliveries
POST /messages
POST /webhooks/delivery
```

The message endpoint accepts `messageType` values `TEXT`, `TEMPLATE`, `MEDIA`, `BUTTONS`, and
`LIST`. Free text requires `sessionWindowOpen=true`; business-initiated messages outside the
WhatsApp customer-care window must use a provider-approved template. Holos never logs or stores
message bodies in the delivery ledger; it stores a content hash, provider ID, status, and error
metadata.

Provider behavior:

- `mock` is the local default and accepts every provider-neutral message shape.
- `market-routed` sends India traffic through Gupshup and other configured traffic through Twilio.
- Gupshup receives text, template, media, quick-reply, and list JSON payloads.
- Twilio receives text/media through Messages API fields. Templates, buttons, and lists require
  a Twilio Content Template ID; the adapter rejects interactive payloads without one rather than
  silently converting them to plain text.
- `meta-direct` sends straight to Meta's own Graph API (`POST
  /{apiVersion}/{phoneNumberId}/messages`), no BSP in between. Unlike Twilio, it can send
  `BUTTONS`/`LIST` as ordinary session messages with no pre-approved template, the same as
  Gupshup — Twilio's Content-API-only requirement for structured content is a Twilio product
  choice, not a WhatsApp Business Platform rule. Going direct means owning Meta business
  verification, template submission, and Meta's own developer support directly; see
  `docs/direct-messaging-connectivity.md` (Part A) for the full tradeoff, what's still missing
  before this is a complete channel (a Meta-native inbound webhook, template-lifecycle sync, real
  message-ID delivery reconciliation, and Meta-specific webhook signature validation), and the
  two-milestone rollout plan.

Before UAT, register and approve each template with Meta through the chosen BSP (or, for
`meta-direct`, with Meta directly) and store the returned provider template ID through the
approve endpoint. Configure `WHATSAPP_PROVIDER`, `GUPSHUP_API_KEY`, `GUPSHUP_SOURCE_NUMBER`,
`GUPSHUP_APP_NAME`, `TWILIO_ACCOUNT_SID`, `TWILIO_AUTH_TOKEN`, `TWILIO_WHATSAPP_FROM_NUMBER`, or
`META_WHATSAPP_ACCESS_TOKEN`, `META_WHATSAPP_PHONE_NUMBER_ID`, `META_WHATSAPP_BUSINESS_ACCOUNT_ID`
(as applicable to the chosen provider) through a secret manager.

## Multi-channel OTP

API base:

```text
/api/v1/tenants/{tenantId}/otp
```

Endpoints:

```text
POST /challenges
GET  /challenges/{challengeId}
POST /challenges/{challengeId}/verify
```

Example issue request:

```json
{
  "subjectId": "customer-1001",
  "sessionId": "session-abc",
  "purpose": "card_block",
  "phoneNumber": "+919800000001",
  "whatsappNumber": "+919800000001",
  "channels": ["SMS", "WHATSAPP"]
}
```

The challenge stores only a peppered SHA-256 hash of the code and destination hash. The response
contains a masked destination, expiry, attempts, per-channel provider status, and no code. Codes
are six digits, expire after `OTP_CHALLENGE_TTL`, and lock after `OTP_MAX_ATTEMPTS` failures.

FraudShield enforces both destination velocity and tenant velocity:

```text
OTP_FRAUD_MAX_PER_DESTINATION_HOUR=5
OTP_FRAUD_MAX_PER_TENANT_MINUTE=120
```

Blocked decisions are persisted as fraud events and published as `OtpRiskBlocked`; they are
different from provider failures and result in challenge status `BLOCKED` when every requested
channel is blocked. SMS and WhatsApp attempts are recorded without the secret. If one channel
works and another fails or is blocked, the challenge is `PARTIALLY_SENT`.

## Browser autofill

`src/main/resources/static/assets/otp-autofill.js` exposes `listenForOtp(signal)` for secure
browser clients using the Web OTP API. The API response includes:

- `autocomplete: one-time-code`;
- `inputMode: numeric`;
- the configured `smsOrigin`;
- a user-facing hint when autofill is available.

Set `OTP_AUTOFILL_ORIGIN` to the exact HTTPS origin used by the verification page. The SMS body
adds the origin-bound Web OTP suffix only when both `OTP_AUTOFILL_ENABLED=true` and that origin is
configured. Autofill is a convenience only; server-side verification and rate limits remain
mandatory.

## Database and rollout

Flyway migration `V48__whatsapp_templates_and_multichannel_otp.sql` creates:

- `whatsapp_template`;
- `whatsapp_delivery`;
- `otp_challenge`;
- `otp_delivery_attempt`;
- `otp_fraud_event`.

Set a non-empty `OTP_PEPPER` in every non-development environment and rotate it using the normal
secret-management procedure. Rotation invalidates existing challenge hashes, so schedule it with
an active-session policy. Configure provider webhooks behind signature validation and tenant
authentication before exposing them outside the private integration network.

# Core Banking API Integration

The application separates transport mode from bank-specific contracts:

- `BANK_API_PROVIDER=mock` keeps local development free and deterministic.
- `BANK_API_PROVIDER=http` activates downstream HTTP transport, using a
  single vendor-agnostic adapter (see the canonical contract below).

The workflow services depend only on narrow domain interfaces. Switching providers does not change the REST APIs, AI tool routing, persistence, or audit events.

There is deliberately no bank-specific adapter today — a bank-specific ICICI
adapter existed in an earlier revision and has been removed for now (see git
history if reviving it). Onboard any bank/NBFC partner, ICICI included, by
mapping their real API onto the generic adapter's configurable
endpoints/auth/response-mapping below; build a bank-specific adapter only if
their contract genuinely can't be expressed that way (bespoke request/response
envelope, non-standard crypto, etc.) — confirm that before committing to one,
not before trying the generic path first.

## Enable A Sandbox

Keep `BANK_API_PROVIDER=mock` until the sandbox details are known. Then configure:

```text
BANK_API_PROVIDER=http
BANK_API_BASE_URL=https://sandbox.bank.example
BANK_API_AUTH_TYPE=oauth2
BANK_API_OAUTH2_TOKEN_URL=https://identity.bank.example/oauth/token
BANK_API_OAUTH2_CLIENT_ID=
BANK_API_OAUTH2_CLIENT_SECRET=
BANK_API_OAUTH2_SCOPE=
```

Do not commit credentials. Put them in the local `.env`, IntelliJ run configuration, or a production secrets manager.

The HTTP provider validates required configuration during startup. It will not silently fall back to mock responses.

Customer authentication has an independent provider switch so the three core
banking APIs can be tested while caller lookup and step-up contracts remain
mocked in controlled development.

## Canonical Provider Contract

These are the default contracts implemented by the generic HTTP adapter. Endpoint paths, query parameter names, and response JSON pointers are configurable.

### Customer IAM And KYC Lookup

```http
GET /customers/lookup?caller=%2B919876543210
```

```json
{
  "customerId": "cust_1001",
  "kycStatus": "VERIFIED",
  "maskedOtpDestination": "******3210",
  "active": true
}
```

Supported KYC values are `VERIFIED`, `PENDING`, `RESTRICTED`, and `UNKNOWN`.

### OTP Challenge

```http
POST /customers/{customerId}/otp/challenges
Content-Type: application/json
```

```json
{
  "purpose": "BALANCE_INQUIRY",
  "channel": "AI_VOICE"
}
```

```json
{
  "challengeId": "otp_1001",
  "maskedDestination": "******3210",
  "expiresAt": "2026-08-01T10:00:00Z"
}
```

```http
POST /otp/challenges/{challengeId}/verify
Content-Type: application/json
```

```json
{
  "otpCode": "654321",
  "channel": "AI_VOICE"
}
```

```json
{
  "verified": true
}
```

### Device And Call Risk

```http
POST /customers/{customerId}/risk-assessments
Content-Type: application/json
```

```json
{
  "callSessionId": "call_1001",
  "deviceId": "browser-device-1001",
  "channel": "BROWSER"
}
```

```json
{
  "riskLevel": "MEDIUM",
  "reasonCode": "NEW_DEVICE"
}
```

Supported risk values are `LOW`, `MEDIUM`, `HIGH`, and `UNKNOWN`.

### Voice Biometric Assertion

```http
POST /customers/{customerId}/voice-biometric/verifications
Content-Type: application/json
```

```json
{
  "callSessionId": "call_1001",
  "assertionToken": "signed-assertion-from-approved-biometric-engine",
  "channel": "AI_VOICE"
}
```

```json
{
  "matched": true,
  "resultCode": "MATCH"
}
```

The application forwards an assertion from an approved biometric engine. It does not create voiceprints or score raw voice audio itself.

### Balance Inquiry

```http
GET /customers/{customerId}/accounts/balance?accountType=SAVINGS
```

```json
{
  "maskedAccountNumber": "****6789",
  "availableBalance": 128450.75,
  "ledgerBalance": 130000.00,
  "currency": "INR"
}
```

### Block Primary Card

```http
POST /customers/{customerId}/cards/primary/block
Content-Type: application/json
Idempotency-Key: generated-operation-reference
```

```json
{
  "reason": "Customer reported a stolen card",
  "channel": "AI_VOICE",
  "operationReference": "generated-operation-reference"
}
```

```json
{
  "maskedCardReference": "**** **** **** 4242"
}
```

The same idempotency key is retained across automatic retries so a transient timeout cannot create a duplicate state change.

### Loan And EMI Inquiry

```http
GET /customers/{customerId}/loans/emi?loanType=HOME_LOAN
```

```json
{
  "maskedLoanAccountNumber": "****2222",
  "productName": "Home Loan",
  "outstandingPrincipal": 2450000.00,
  "nextEmiAmount": 42150.00,
  "nextDueDate": "2026-08-05",
  "currency": "INR"
}
```

## Authentication

Supported combinations:

- No authorization header: `BANK_API_AUTH_TYPE=none`
- Static bearer token: `BANK_API_AUTH_TYPE=bearer`
- OAuth2 client credentials: `BANK_API_AUTH_TYPE=oauth2`
- Optional API/subscription key with any of the above using `BANK_API_API_KEY`
- Optional mutual TLS using a PKCS12/JKS keystore

OAuth access tokens are cached until shortly before expiry. A provider `401` invalidates the cached OAuth token and permits a bounded retry.

For mTLS:

```text
BANK_API_MTLS_ENABLED=true
BANK_API_KEY_STORE_PATH=file:/absolute/path/to/client-certificate.p12
BANK_API_KEY_STORE_PASSWORD=
BANK_API_KEY_STORE_TYPE=PKCS12
```

Configure a truststore only when the sandbox uses a private certificate authority. Standard public certificate authorities use the JVM truststore.

## Reliability And Safety

- Connect/read timeouts are mandatory and configurable.
- Retries are bounded to 1-5 attempts and apply only to network failures, `408`, `429`, OAuth `401`, and `5xx` responses.
- Card blocking includes an idempotency key before retrying.
- Provider response bodies, credentials, customer identifiers, OTP values, and biometric assertions are not logged.
- Full references returned accidentally by a provider are masked before entering workflow responses.
- Correlation ID, request ID, and channel headers are added to every bank request.
- Micrometer records `bank.api.client.requests` latency by operation and outcome.
- Provider failures return controlled `ProblemDetail` responses rather than raw downstream errors.
- Voice and OpenAI Realtime tool paths convert bank-provider failures into a safe human-handoff response instead of dropping the call.

## Adapting A Bank Contract

When the sandbox documentation arrives:

1. Enter the base URL, authentication, certificate, timeout, and endpoint values.
2. Point each response mapping variable at the real field using an RFC 6901 JSON pointer. For example, `/data/balance/available`.
3. Run the IAM, OTP, risk, biometric, balance, card, and loan HTTP adapter tests against bank sandbox customers.
4. If the bank request body differs from the canonical contract, change only the matching `HttpBank...Client` request record.
5. Confirm the bank's idempotency semantics, rate limits, error codes, and maintenance windows.
6. Add provider-specific contract tests from sanitized sandbox fixtures.

The HTTP IAM adapter resolves a caller/contact-center identity to the bank's customer/CIF identifier. The bank must approve that lookup contract and the required step-up policy before live calls use it.

## Files

```text
src/main/java/com/bankvoiceagent/bankapi
src/main/java/com/bankvoiceagent/auth/HttpCustomerIdentityClient.java
src/main/java/com/bankvoiceagent/auth/HttpOtpServiceClient.java
src/main/java/com/bankvoiceagent/auth/HttpDeviceRiskClient.java
src/main/java/com/bankvoiceagent/auth/HttpVoiceBiometricClient.java
src/main/java/com/bankvoiceagent/balance/HttpBankAccountClient.java
src/main/java/com/bankvoiceagent/card/HttpBankCardClient.java
src/main/java/com/bankvoiceagent/loan/HttpBankLoanClient.java
src/test/java/com/bankvoiceagent/bankapi/BankApiHttpClientsTest.java
src/test/java/com/bankvoiceagent/auth/CustomerAuthenticationServiceTest.java
```

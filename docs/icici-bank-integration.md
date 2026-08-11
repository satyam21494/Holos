# ICICI Bank Developer Integration

Holos includes provider-specific adapters for three ICICI Bank retail APIs
listed in the ICICI API Developer Portal:

| Workflow | Portal API | API ID | Default path |
| --- | --- | ---: | --- |
| Balance inquiry | Check Balance | 209 | `/api/v0/checkbalance` |
| Block card | Block Card | 210 | `/api/v0/blockcard` |
| Loan/EMI inquiry | Get Loan Account Details | 618 | `/api/v0/getLoanAccountDetails` |

The implementation is contract-tested with sanitized fixtures. It has not made a
live ICICI UAT request because an API subscription, credentials, certificates,
IP allowlisting, and assigned sandbox customer data are still required.

## Implemented Contracts

### Check Balance

```json
{
  "Type": "DC",
  "MobileNumber": "SANITIZED_MOBILE",
  "AccountNumber": "SANITIZED_ACCOUNT"
}
```

The adapter reads `Balance`, masks the configured account number, and presents
the value as both available and ledger balance because the selected portal
contract exposes one balance value.

### Block Card

```json
{
  "cardNumber": "SANITIZED_CARD",
  "MobileNumber": "SANITIZED_MOBILE",
  "block": "Permanent",
  "type": "DB"
}
```

The adapter checks `Success`, maps `Code` and `Message` on rejection, masks the
card number, and preserves the same idempotency key across bounded retries.

### Get Loan Account Details

```json
{
  "FSID": 22,
  "LoanNumber": "SANITIZED_LOAN"
}
```

The selected portal response contains a provider-specific `LoanDetails` array.
Product, outstanding principal, next EMI, and due-date JSON pointers remain
configurable until ICICI assigns the final UAT response schema.

## Security Envelope

The ICICI adapter implements the portal's hybrid payload protection:

1. Generate a 16-byte AES session key and a separate 16-byte IV.
2. Encrypt request JSON with `AES/CBC/PKCS5Padding`.
3. Encrypt the AES key with the ICICI public certificate using
   `RSA/ECB/PKCS1Padding`.
4. Send `requestId`, `service`, `encryptedKey`, `oaepHashingAlgorithm`, `iv`,
   `encryptedData`, `clientInfo`, and `optionalParam`.
5. Decrypt the returned session key with Holos's private PKCS12 key.
6. Decrypt the response data, accepting either a separate IV or the portal's
   documented response format where the first 16 decoded bytes are the IV.

The API key header is `apikey`. The default UAT gateway is
`https://apigwuat.icicibank.com:8443`, but the value assigned during onboarding
must take precedence.

The application rejects an ICICI HTTP configuration unless the base URL uses
HTTPS and the API-key header is exactly `apikey` (HTTP header names are
case-insensitive). It also fails startup when the API key or encryption key
material is missing, so a deployment cannot silently send unauthenticated or
unencrypted traffic.

The payload-encryption PKCS12 file and the optional transport mTLS keystore are
separate settings. Configure transport mTLS only when ICICI has registered the
Holos client certificate and provided the required trust material:

```text
BANK_API_MTLS_ENABLED=true
BANK_API_KEY_STORE_PATH=file:/secure/holos-transport-client.p12
BANK_API_KEY_STORE_PASSWORD=<secret>
BANK_API_KEY_STORE_TYPE=PKCS12
```

IP allowlisting remains an ICICI onboarding and OCI egress-network task. It is
not a substitute for HTTPS, the `apikey` header, payload encryption, or mTLS.

## Local Configuration

Use [.env.icici.example](</Users/satyamsingh/Documents/AI Voice Agents/.env.icici.example>)
as the checklist. Do not put secrets or real customer references in a committed
file.

Minimum startup configuration:

```text
SPRING_PROFILES_ACTIVE=icici
BANK_API_PROVIDER=http
BANK_API_VENDOR=icici
BANK_API_BASE_URL=https://apigwuat.icicibank.com:8443
BANK_API_API_KEY=<assigned-api-key>
BANK_API_API_KEY_HEADER=apikey
ICICI_BANK_PUBLIC_CERTIFICATE_PATH=file:/secure/icici-uat-public.cer
ICICI_CLIENT_KEY_STORE_PATH=file:/secure/holos-client-private.p12
ICICI_CLIENT_KEY_STORE_PASSWORD=<secret>
```

Add only ICICI-issued, non-production sandbox references:

```text
ICICI_SANDBOX_CUSTOMER_ID=<local-alias>
ICICI_SANDBOX_MOBILE_NUMBER=<sandbox-mobile>
ICICI_SANDBOX_ACCOUNT_NUMBER=<sandbox-account>
ICICI_SANDBOX_CARD_NUMBER=<sandbox-card>
ICICI_SANDBOX_CARD_TYPE=DB
ICICI_SANDBOX_LOAN_FSID=<assigned-fsid>
ICICI_SANDBOX_LOAN_NUMBER=<sandbox-loan>
```

The current resolver intentionally supports one configured sandbox customer.
Replace `ConfiguredIciciCustomerReferenceResolver` with an approved,
tenant-aware customer-reference service before production.

## ICICI Onboarding Checklist

1. Create or obtain an organization account in the
   [ICICI API Developer Portal](https://api-portal.icici.bank.in/).
2. Request access to API IDs 209, 210, and 618 for the UAT application.
3. Obtain the assigned API key, UAT base URL, service identifiers, rate limits,
   error-code catalog, and maintenance-window policy.
4. Obtain the ICICI UAT public encryption certificate.
5. Generate a Holos client key pair in a secrets-managed environment,
   provide only its public certificate to ICICI, and retain the private PKCS12
   file outside source control.
6. Give ICICI the fixed public egress IPs that must be allowlisted.
7. Request sanitized UAT customer, mobile, account, card, loan, and FSID data.
8. Confirm the exact encrypted response envelope and all loan response field
   names, then update the configurable JSON pointers.
9. Run positive, rejection, timeout, retry, malformed-response, and idempotency
   tests in UAT without recording sensitive payloads.
10. Complete ICICI security review and UAT certification before enabling live
    traffic.

## Authentication Boundary

`CUSTOMER_AUTH_PROVIDER=mock` is acceptable only for local and controlled UAT
development. These three ICICI APIs do not define Holos's complete caller
identity, OTP, risk, or voice-biometric contract.

Before production, the bank must approve:

- caller or contact-center identity to customer/CIF lookup;
- OTP challenge and verification;
- risk and fraud signals;
- step-up rules for balance, loan, and card-block operations;
- authorization scopes and consent evidence;
- human handoff and recovery behavior.

Set `CUSTOMER_AUTH_PROVIDER=http` only after those endpoints and response
mappings are implemented and certified.

## Relevant Code

```text
src/main/java/com/bankvoiceagent/bankapi/icici
src/main/java/com/bankvoiceagent/balance/IciciBankAccountClient.java
src/main/java/com/bankvoiceagent/card/IciciBankCardClient.java
src/main/java/com/bankvoiceagent/loan/IciciBankLoanClient.java
src/main/resources/application-icici.yml
src/test/java/com/bankvoiceagent/bankapi/icici
```

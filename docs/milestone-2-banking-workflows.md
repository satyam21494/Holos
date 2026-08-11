# Milestone 2: Banking Workflows

Milestone 2 is complete.

## Completed Workflows

| Workflow | Endpoint | Safe success behavior | Safe failure behavior |
| --- | --- | --- | --- |
| Block card | `POST /api/v1/card-block-requests` | Blocks the mock primary card and returns a masked card reference. | Persists verification failure and instructs human transfer. |
| Balance inquiry | `POST /api/v1/balance-inquiries` | Returns masked account number, available balance, ledger balance, and currency. | Persists verification failure and returns no balance values. |
| Loan/EMI inquiry | `POST /api/v1/loan-emi-inquiries` | Returns masked loan account, product name, outstanding principal, next EMI, due date, and currency. | Persists verification failure and returns no loan values. |

## Implementation Checklist

- REST API for all three workflows.
- Workflow service layer for all three workflows.
- Mock bank adapter for card, account, and loan systems.
- Persistence table and JPA repository for each workflow.
- Flyway migration for new workflow tables.
- Outbox audit event for success and verification-failure paths.
- Service tests for success and failure paths.
- API tests for all workflow endpoints.
- IntelliJ HTTP examples for all workflows.

## Authentication Proof

Each workflow now requires a short-lived `authenticationSessionId` for the same customer. The authentication session is created through IAM/KYC lookup, risk assessment, and OTP or biometric step-up. Invalid, expired, or customer-mismatched proofs produce a safe human-handoff response.

## Event Types

- `CardBlocked`
- `CardBlockVerificationFailed`
- `BalanceInquiryCompleted`
- `BalanceInquiryVerificationFailed`
- `LoanEmiInquiryCompleted`
- `LoanEmiInquiryVerificationFailed`

## Next Milestone

Milestone 3 should add AI orchestration:

- Intent-to-workflow routing.
- Prompt policy for safe banking speech.
- Tool-call boundary over these REST workflows.
- Conversation memory and handoff summaries.

# Milestone 5: Dashboard

The admin dashboard gives a compact operations view over the voice-agent platform.

## UI

Open:

```text
https://holos.co.in/admin/dashboard
```

or directly:

```text
https://holos.co.in/dashboard.html
```

The page refreshes every 10 seconds and shows:

- Active, completed, and total call counts.
- Escalation count.
- Blocked-card case count.
- Average handling time.
- Intent distribution.
- Recent call sessions.
- Blocked-card cases.
- Audit logs from the transactional outbox.

## API

```bash
curl http://localhost:8080/api/v1/admin/dashboard
```

The API returns one JSON read model:

```json
{
  "generatedAt": "2026-07-25T10:00:00Z",
  "activeCalls": 1,
  "completedCalls": 3,
  "totalCalls": 4,
  "escalations": 1,
  "blockedCardCases": 2,
  "averageHandlingTimeSeconds": 42.5,
  "intents": {
    "BALANCE_INQUIRY": 1,
    "CARD_BLOCK": 2,
    "HUMAN_ESCALATION": 1
  },
  "calls": [],
  "blockedCardCaseRows": [],
  "auditLogs": []
}
```

## Data Sources

- Active and completed calls come from `BankingVoiceAgentService`.
- Blocked-card cases come from `card_block_cases`.
- Audit logs come from `outbox_events`.
- Active/completed call rows come from durable `call_sessions` records, with recent active state cached in Redis.

Completed call history is durable in PostgreSQL through `call_sessions`; redacted transcript lines are stored in `call_transcript_entries`.

## Demo Flow

1. Start the app with `mvn spring-boot:run`.
2. Open the dashboard.
3. Use the browser voice demo or AI orchestrator API to create calls.
4. Run card block, balance, and loan workflows.
5. Watch dashboard metrics, tables, and audit logs update.

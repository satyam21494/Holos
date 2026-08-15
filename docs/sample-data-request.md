# Sample Data Request

What to ask a prospective partner for, and why it is a small ask.

This sits between demoing on mock data and getting integration access. It is an email attachment
rather than a procurement item, and it removes the largest technical unknown in the pilot: whether
our field mappings match their system.

**Ask for it at the second conversation, not the fifth.** A partner who will not send anonymised
sample data within two weeks is unlikely to grant integration access within two months — so the
request also qualifies them.

---

## The ask, in one paragraph

> Before we talk about integration, could you send us around twenty rows of anonymised sample data
> from your customer export — or one example API response if you have an API? Real values replaced
> with fake ones is fine; we only need the shape. It lets us configure against your actual field
> names, so when we demo again it will be running on your data format rather than ours. It usually
> takes someone ten minutes.

## Why this is genuinely low-effort for them

- No production access, no credentials, no network change
- No personal data — anonymised or synthetic values are equally useful
- No commitment beyond the file itself
- Their IT team has almost certainly produced an extract like this before

## What we need, in priority order

### 1. Customer / account export — the essential one

Either their existing export format, or this shape:

```csv
customerReference,accountNumber,meterId,servicePointId,active,lastReadingValue,lastReadingDate
CUST-1001,900012345678,MTR-7781,SP-4410,true,48250,2026-07-01
```

**Their format is preferable to ours.** The file adapter's column names are configurable; what we
cannot configure around is not knowing the shape.

### 2. One sample API response, if they have an API

A single JSON body from their account or service-point endpoint. This is what verifies the Oracle
adapter's field mappings, which are currently plausible defaults rather than confirmed ones.

### 3. Outage feed, if one exists

Any shape. Even a status page or a scheduled export tells us whether outage status can be answered
at all, or whether it needs a separate system.

---

## What we are actually looking for in it

Worth knowing so the conversation about the file is useful rather than mechanical:

| Question | Why it matters |
| --- | --- |
| Does one account ever have **multiple meters**? | Our model currently assumes one meter per account. If not true, that is a real change |
| What **format** are meter IDs and account numbers? | Length and character set drive validation |
| How many **digits** does a meter dial have? | Determines the rollover point when a reading wraps |
| Which fields are **routinely empty**? | An optional field we treat as required breaks on real rows |
| How **fresh** is the export? | Daily is fine; weekly changes what we can safely tell a customer |
| Are customer references **stable**? | If they change, we cannot key on them |
| What does an **inactive or disconnected** account look like? | We must not serve a live workflow to a closed account |

## What we will do with it

1. Configure the file adapter against their columns, or the Oracle adapter against their field names
2. Load the twenty rows and re-run the pilot scenarios against their data shape
3. Demo again — this time using their field names, their ID formats, their quirks

That third step is the payoff. A demo running on a prospect's own data shape is a materially
different conversation from a generic one, and it costs them ten minutes.

---

## Handling it safely

- **Ask for anonymised or synthetic values.** We do not want real customer data at this stage, and
  saying so plainly makes the request easier to approve.
- **If they send real data anyway**, treat it as customer data: keep it out of the repository, out
  of logs, and delete it once the mappings are configured. Sample files belong in a local working
  directory, never committed.
- `.gitignore` already excludes `output/` and `tmp/`; put sample data there.

# Cost Analysis

This cost analysis is for portfolio planning and early client conversations. Real bank pricing depends on country, provider contract, call volume, AI model, speech provider, recording retention, and compliance requirements.

## Portfolio Build Cost

For a polished demo used by one developer:

| Component | Monthly Estimate |
| --- | ---: |
| Local Spring Boot app | Free |
| H2 local database | Free |
| Docker PostgreSQL, Redis, Redpanda | Free |
| Browser speech recognition and synthesis | Free |
| Optional Twilio trial phone number and usage | $10-30 |
| Optional LLM/API experimentation | $20-100 |
| Optional small cloud VM | $10-50 |

Expected range:

- Local-only demo: $0
- Phone-number demo: $10-50/month
- Cloud-hosted demo: $50-150/month

## Prototype Cost

For a small public MVP with light testing:

| Component | Monthly Estimate |
| --- | ---: |
| App hosting | $25-100 |
| Managed PostgreSQL | $15-100 |
| Redis | $0-50 |
| Kafka or Redpanda | $0-150 |
| Metrics and logs | $0-100 |
| Telephony | $20-150 |
| AI speech and LLM usage | $50-400 |

Expected range: $100-1,000/month depending on call volume.

## Production Pilot

Assumption: 500 calls/day, 4 minutes average handling time.

| Component | Monthly Estimate |
| --- | ---: |
| AI inference | $500-3,000 |
| Speech-to-text and text-to-speech | $500-2,000 |
| Telephony | $300-1,500 |
| Cloud infrastructure | $500-2,000 |
| Observability, storage, backups | $200-800 |

Expected range: $2,000-9,000/month.

## Mid-Market Production

Assumption: 10,000 calls/day, 4 minutes average handling time.

| Component | Monthly Estimate |
| --- | ---: |
| AI inference | $15,000-60,000 |
| Speech services | $10,000-40,000 |
| Telephony | $8,000-30,000 |
| Cloud infrastructure | $5,000-20,000 |
| Observability, backups, security | $2,000-8,000 |

Expected range: $40,000-160,000/month.

## Cost Drivers

- Call duration.
- Number of model turns per call.
- Whether the model receives long conversation history every turn.
- RAG passage count.
- Model choice.
- Speech model choice.
- Phone provider rates.
- Audio recording retention.
- Multi-region availability requirements.

## Cost Controls In This Architecture

- Intent detection happens before workflow routing.
- Verified banking workflows are deterministic services, not free-form model actions.
- RAG and LLM use can be reserved for ambiguous or policy-heavy turns.
- Redacted memory summaries avoid replaying entire call transcripts.
- Transactional outbox protects audit reliability without blocking calls on Kafka availability.
- Dashboard metrics expose escalation and handling-time trends early.

## Production Recommendation

Start with one high-value workflow, such as card blocking or balance inquiry, then expand. Banks should measure:

- Average handling time.
- Human transfer rate.
- Verification failure rate.
- Fraud/escalation rate.
- Cost per completed call.
- Customer satisfaction.
- Missed intent rate.

The fastest path to ROI is usually not "replace all customer care." It is automating the safest, highest-volume workflows with clear fallback to trained staff.

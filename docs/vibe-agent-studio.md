# Vibe Agent Studio

Vibe Agent Studio turns a plain-language outcome into a **reviewable agent-flow proposal**. It
does not execute arbitrary generated code and it never publishes an agent directly.

## Safety model

1. A proposal is limited to a lifecycle workflow registered for the agent's industry.
2. Tool bindings must belong to the tenant and be allowed for that industry.
3. The generated graph is validated for a single root, registered references, forward phases, and
   cycles before it is stored and again before it is applied.
4. Applying a proposal creates a new `DRAFT` agent version. Existing promotion controls still
   govern staging and production.
5. Every generate, apply, and reject action is tenant-scoped and produces an audit event.

The default provider is deterministic and uses no external credentials. It selects a relevant
registered workflow from the stated outcome. An optional OpenAI provider may select from that same
allow-list, but server-side validation remains authoritative.

## Agent Builder flow

Open **Vibe Studio** in the Agent Builder toolbar, describe the outcome, optionally add context,
and select tenant-approved tools. Generate a proposal, inspect the workflow, tool bindings, and
safety notes, then explicitly create the draft version or reject it with a reason. The newly
created draft hydrates the normal canvas and configuration controls for further editing, testing,
and promotion.

## API

All requests require the normal workspace authentication and are scoped to an existing tenant and
agent.

```text
POST /api/v1/tenants/{tenantId}/agents/{agentId}/vibe/generations
GET  /api/v1/tenants/{tenantId}/agents/{agentId}/vibe/generations
GET  /api/v1/tenants/{tenantId}/agents/{agentId}/vibe/generations/{generationId}
POST /api/v1/tenants/{tenantId}/agents/{agentId}/vibe/generations/{generationId}/apply
POST /api/v1/tenants/{tenantId}/agents/{agentId}/vibe/generations/{generationId}/reject
```

Generate request example:

```json
{
  "objective": "Create an agent that verifies a customer before explaining an EMI payment plan.",
  "context": "Escalate when the customer asks for an exception.",
  "author": "operator@tenant.example",
  "toolBindings": ["customer-authentication", "payment-plan-setup"]
}
```

## Configuration

```bash
# Default, no external inference required
VIBE_STUDIO_PROVIDER=deterministic

# Optional controlled structured-model selection
VIBE_STUDIO_PROVIDER=openai
VIBE_STUDIO_OPENAI_API_KEY=...
VIBE_STUDIO_OPENAI_MODEL=gpt-4.1-mini
```

`openai` is intentionally optional: only server-known workflow keys are accepted from the model.
If the provider cannot return a valid proposal, the API responds with `503` and no proposal is
persisted.

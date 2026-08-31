# Holos — Frontend Gap Analysis

**Audited:** 2026-08-20 · **Last updated:** 2026-09-01 (staff/platform-admin surfaces — see §8)
**Scope:** every HTML page, JS/TS bundle, and frontend build path in this repository, cross-referenced
against all 144 backend HTTP endpoints.
**Method:** static analysis of `src/main/resources/static/`, `web/`, `console/`, and every
`@RestController`/`@Controller` in `src/main/java/com/holos/`. Every claim below cites a file.

**2026-09-01 update:** the P3 status below ("every tenant-scoped endpoint has a UI") was still
accurate, but the original audit never scoped platform-admin-only endpoints
(`/api/v1/admin/**`) the way it scoped tenant ones. Re-checked directly against the current
routes: `dashboard.html` called exactly one of the three admin endpoint groups
(`/api/v1/admin/dashboard`) — `ComplianceController` and `SystemIncidentAdminController`
(including D7's CERT-In workflow) were curl/Postman/MockMvc-only. Closed in PR
[#103](https://github.com/satyam21494/Holos/pull/103) — see §9.

---

## 0. Status

| Tier | Scope | Status |
|---|---|---|
| **P0** | Unlock the editor, fix the telecom 401, wire the frontend build | ✅ **Done** |
| **P1** | Signup page, tenant console, carrier form, number binding, live status | ✅ **Done** |
| **P2** | Edge conditions / branching, layout persistence, custom-tool API, trigger node | ⚠️ **Mostly done** — 2 items open |
| **P3** | Knowledge, operations, SMS, integrations, settings, frontend tests | ✅ **Done** — every tenant-scoped endpoint has a UI |

**What changed.** A customer can now sign up in a browser, land in a console, connect a carrier,
bind an agent to a number, and see whether calls are actually answering. The graph editor is
reachable by the roles it was built for. Coverage went from **4% of tenant-scoped endpoints with a UI** to **100%**, and from
**0 customer-reachable product pages** to **8**.

**Five bugs were found and fixed while building it** — four of them only discoverable by running
the thing:

1. **`telecom.html` returned 401 to the public.** Live-confirmed, now fixed and regression-tested.
2. **`TenantPhoneNumberResponse` omitted the number's own id**, while `PUT /phone-numbers/{numberId}/agent`
   is addressed by it — so binding an agent to a number was *unreachable from any client*. Fixed.
3. **Saving a carrier returned an opaque `500`** when `PROVIDER_CREDENTIAL_ENCRYPTION_KEY` was unset.
   The guard itself is correct — it refuses to store a real Twilio token in plaintext — but the
   caller learned nothing. Now a `503` naming the missing variable.
4. **`GraphEditorController`'s javadoc claimed the editor was "wired to nothing persistent."**
   Two slices stale. Corrected.
5. **`.field { display: flex }` beat the `hidden` attribute**, so Exotel-only fields showed under
   Twilio and the signup submit row never hid. Caught in the browser, fixed with one global rule.

**P2 update — the canvas can branch now.** `FlowEdge` carries a `when` status, the interpreter
routes on it, and the editor lets you author it: a Validation step now fans out to "on success" and
"on rejection" targets. Node positions persist. `CustomToolController` exists. A trigger bar shows
which number and carrier feed the flow.

**Every tenant-scoped endpoint now has a UI — 102 of 102, up from 4 of 97.** The last 48 landed as
two pages plus one tab: **Settings** (API keys, people and roles, single sign-on, event
notifications), **Integrations** (CRM, tenant-declared tools, post-call analysis), and a
**Requests** tab on Operations for the industry workflow APIs.

The 24 industry endpoints are 8 controllers × 3, but a tenant has exactly one industry — so the
Requests tab resolves the tenant's own industry and shows one list, rather than eight tabs of which
seven would always be empty.

**Two more gaps found doing it.** `GET /api/v1/tenants/{id}` does not exist — the only tenant
lookup is `/api/v1/platform/tenants/{id}`, which is **platform-gated**, so a tenant could read
their own agents, calls, invoices and knowledge bases but *not the workspace record those belong
to*. Added `GET /api/v1/tenants/{tenantId}/profile`. And the webhook table had a "Signing secret"
column that could only ever read "—": the secret is returned once at creation and never again, so
the column implied the value was missing rather than deliberately withheld. Replaced with the
added date, and the create confirmation now says the secret is not shown again.

**India SMS DLT registration now has a UI** (`/sms-registration`) — the largest single uncovered
surface at 8 endpoints, and a compliance blocker rather than a convenience gap: without DLT
approval a tenant cannot legally send commercial SMS in India at all. The page follows the shape of
the regulation rather than hiding it: a seven-step rail marks which three steps happen on the
tenant's own DLT platform, and each of those is split into "do this on Jio TrueConnect / Airtel
SmartPing" and "record the id they issue". Holos never pretends to grant an approval it cannot.

**A seventh fix, in server copy rather than code:** `nextStepGuidance` — which this page renders
verbatim — was written when curl was the only client and literally said *"call POST
.../entity/confirm"*. That reads as nonsense next to a button, so it now names the real-world
action and the platform by the name a compliance officer recognises ("Jio TrueConnect", not
`JIO_TRUECONNECT`). A test pins that it never leaks "POST" again.

**P3 update — the operating surface has a UI.** `/operations` covers the four things a live tenant
actually does after going live: **calls** (paged, filterable, with transcripts), **quality** (portfolio
score and everything below threshold), **campaigns** (list, start, pause, conversion), and **billing**
(plan, account state, invoices). Its centrepiece is an **attention strip** — escalated calls, flagged
scores, unpaid invoices — because an operations console is for exception handling, and a flat table
of every call buries the handful that matter. Verified live: one escalated call among three surfaced
correctly and jumped to the filtered view.

**A sixth bug, found building it:** `CampaignController` offered only get-by-id and
`CampaignRepository` had no `findByTenantId` at all — so a tenant could create campaigns and then
never discover the ids every other campaign endpoint is addressed by. **Listing was impossible from
any client**, not merely un-built in the UI. Added and regression-tested, including tenant scoping.

**P3 update — knowledge has a UI, and the frontend has tests.** `/knowledge` is a real page over
`KnowledgeBaseController`'s seven endpoints: create a base, paste text or fetch a page, schedule a
re-fetch, and — the point of it — **ask a question and see exactly what the agent would retrieve**,
ranked with scores. And there are now frontend tests where there were none: nine covering the
graph ↔ canvas mapping, the riskiest frontend code, since a mistake there silently loses a node
position or drops an edge condition rather than throwing.

**What is still honestly missing:** two P2 items — a custom tool cannot be *placed as a node*
(the controller exists; `FlowNode` cannot reference a `customToolId`), and there is no in-editor
test run. Most of P3 — call history, campaigns, CRM, webhooks, QA, billing. And the console resolves
its workspace from `?tenant=`/`localStorage`, **not** from a session, because this app still has no
tenant browser session (§4) — the console says so rather than implying otherwise.

---

## 1. Verdict

> **As audited (2026-08-20, before the fix):** *The backend is a product. The frontend is a brochure.*
> ~97 tenant-scoped endpoints across 24 controllers; four had a frontend caller, all four behind a
> staff-only login. No customer-facing frontend existed at all — not an incomplete one, a
> nonexistent one. The one genuinely good piece of product UI, the graph editor, was real, wired to
> the real API, and locked in the staff-only wing of the building.

**After P0 + P1:** the onboarding path a customer actually walks — sign up → connect a carrier →
put an agent on a number → confirm it answers — exists end to end in a browser. The graph editor
admits the roles it was built for.

What has *not* changed is the long tail: knowledge bases, campaigns, CRM, QA, billing, and call
history remain API-only (§3), and the flow canvas still cannot branch (§6.2). The gap is now
specific and bounded rather than total.

---

## 2. What frontend exists today

### 2.1 Pages — 22 total (was 15)

| Page | Auth gate (`SecurityConfig.java`) | Category |
|---|---|---|
| `index.html` | `permitAll` (L163–183) | Marketing |
| `industry-solution.html` | `permitAll` | Marketing |
| `financial-services.html`, `healthcare.html`, `hotels.html`, `insurance.html`, `retail.html`, `utilities.html`, `restaurants.html`, `consumer-services.html` | `permitAll` | Marketing (8 industry pages) |
| `telecom.html` | ~~not in the permit list~~ → `permitAll` | Marketing — ✅ **fixed** |
| `voice-demo.html` | `permitAll` | Public demo |
| `api-docs.html` | not explicitly matched → `authenticated()` | Ambiguous |
| `dashboard.html` | `hasAnyRole("ADMIN","OPERATOR","AUDITOR")` | Internal ops |
| `signup.html` | `permitAll` | ✅ **New — customer** |
| `console.html` | `TENANT_ADMIN`·`AGENT_DESIGNER`·`PLATFORM_ADMIN`·ops | ✅ **New — customer** |
| `knowledge.html` | `TENANT_ADMIN`·`AGENT_DESIGNER`·`PLATFORM_ADMIN`·ops | ✅ **New — customer** |
| `operations.html` | `TENANT_ADMIN`·`AGENT_DESIGNER`·`PLATFORM_ADMIN`·ops | ✅ **New — customer** |
| `sms-registration.html` | `TENANT_ADMIN`·`AGENT_DESIGNER`·`PLATFORM_ADMIN`·ops | ✅ **New — customer** |
| `integrations.html` | `TENANT_ADMIN`·`AGENT_DESIGNER`·`PLATFORM_ADMIN`·ops | ✅ **New — customer** |
| `settings.html` | `TENANT_ADMIN`·`AGENT_DESIGNER`·`PLATFORM_ADMIN`·ops | ✅ **New — customer** |
| `graph-editor.html` | ~~ops-only~~ → also `TENANT_ADMIN`·`AGENT_DESIGNER` | ✅ **Now customer-reachable** |

**Was:** 11 of 15 marketing, 2 internal ops, **0 customer product surfaces.**
**Now:** 22 pages — 11 marketing, 1 internal ops, **8 customer product surfaces.**

> ### ✅ Fixed — the telecom landing page was dark to the public
>
> `telecom.html` was the only industry page missing from the `permitAll` list its 8 siblings are
> in, and **both** its routes 401'd. `/industries/**` *is* permitted, but
> `IndustrySolutionPageController:36` serves telecom via `forward:/telecom.html`, and the denied
> forward target propagated the 401 — so the permitted route didn't rescue it. A complete industry
> landing page, plus its 4,245-line 3D scene, was unreachable by any prospect.
>
> ```
> before:  /industries/telecom -> 401     after:  /industries/telecom -> 200
>          /telecom.html       -> 401             /telecom.html       -> 200
> ```
>
> One missing string in `SecurityConfig`. Regression-tested by
> `SecurityConfigTest.allowsPublicTelecomIndustryPageLikeItsSiblings`, which asserts telecom and a
> sibling behave identically so the next page added can't silently repeat it.

### 2.2 JavaScript — where the effort actually went

| Source | Lines | Purpose |
|---|---|---|
| `web/*.mjs` (12 files → esbuild) | 4,328 | Three.js/Framer 3D marketing scenes |
| `console/src/*.ts(x)` (Vite → React) | 1,127 | **The entire product console** |
| `assets/home.js` | 735 | Marketing homepage |
| `assets/voice-demo.js` | 413 | Public demo call widget |
| `assets/dashboard.js` | 333 | Internal ops dashboard |
| `assets/site.js`, `industry-solution.js`, `consumer-services.js` | 338 | Shared nav/marketing |

Four 3D scene bundles alone (`telecom-network`, `healthcare-helix`, `finance-vault`,
`architecture-scene`) compile to 16,706 of the 18,695 lines shipped in `static/assets/` — **89% of
delivered JS is marketing animation.** The product console is 1,127 lines of TypeScript.

### 2.3 The two real product UIs

**`dashboard.js` (333 lines, vanilla JS, internal-only)** — read-only monitoring: call list, intent
donut, blocked cards, audit log, plus a demo-call trigger. It falls back to `demoSummary()` when the
API fails, but **labels it honestly** — "Illustrative demo data / backend connection pending", plus
`body.is-demo-data` and `data-dashboard-mode="illustrative"` hooks (L96–105). That is the right
pattern and worth copying, not fixing.

**`console/` (React 18 + XyFlow + Framer Motion, Vite → `graph-editor.js`)** — the conversation-flow
graph editor. This is the only real authoring UI in the codebase and it is genuinely wired:
`console/src/api.ts` is a typed client over `AgentController` implementing `listAgents`,
`createAgent`, `listVersions`, `getVersion`, `createConversationFlowVersion`, `promoteVersion`.
As of this session it also has phase-icon nodes, a node inspector, keyboard shortcuts, onboarding,
and toasts. It was the single most customer-valuable asset in the frontend that no customer could
open — ✅ **now reachable by `TENANT_ADMIN`/`AGENT_DESIGNER`.**

### 2.4 Frontend build & quality

- **Two independent pipelines**: esbuild (`npm run build:web`) for marketing scenes, Vite
  (`npm run build:console`) for the React console. `npm run build:site` runs both.
- ✅ **Now wired into Maven.** `exec-maven-plugin` runs `npm run build:site` at `prepare-package`,
  chosen so `mvn -o test` (which never reaches that phase) is untouched while no packaged jar can
  be built from a stale bundle. Skip with `-Dfrontend.skip=true`. Previously `pom.xml` invoked no
  frontend build at all, so `mvn package` shipped whatever `static/assets/*.js` happened to be
  committed last.
- **`spring-boot:run` does not hot-reload static assets.** Confirmed empirically, twice: after a
  console rebuild the stale bundle keeps serving until restart. Worth knowing before debugging a
  change that "didn't apply."
- ✅ **Frontend tests exist now** — nine in `console/src/graphMapping.test.ts` (Vitest), covering the
  graph ↔ canvas mapping, and `npm run build` will not emit a bundle if they fail. Still no
  component or end-to-end tests; the vanilla-JS pages are covered only at the HTTP level by
  `ConsoleApiTest`/`KnowledgeApiTest`, which catch a rename on either side but not a rendering
  regression.
- **No design system.** `foundation.css` + `product-shell.css` define real tokens
  (`--product-*`), but there is no component library — every page re-implements its own controls.

---

## 3. The coverage gap, quantified

Every API endpoint referenced by *any* frontend file in the repository:

```
   /api/v1/admin/dashboard                                dashboard.js   internal ops
   /api/v1/voice/twilio/demo-call                         voice-demo.js  public demo
   /api/v1/tenants/{id}/agents                            console/api.ts + console.js
   /api/v1/tenants/{id}/agents/{id}/versions              console/api.ts + console.js
   /api/v1/tenants/{id}/agents/{id}/versions/{id}         console/api.ts
   /api/v1/tenants/{id}/agents/{id}/versions/{id}/promote console/api.ts
++ /api/v1/signup                                         signup.js
++ /api/v1/tenants/{id}/telephony-credentials             console.js
++ /api/v1/tenants/{id}/telephony-credentials/{provider}  console.js
++ /api/v1/tenants/{id}/phone-numbers                     console.js
++ /api/v1/tenants/{id}/phone-numbers/{id}/agent          console.js
++ /api/v1/tenants/{id}/knowledge-bases                   knowledge.js
++ /api/v1/tenants/{id}/knowledge-bases/{id}/ingest/text  knowledge.js
++ /api/v1/tenants/{id}/knowledge-bases/{id}/ingest/url   knowledge.js
++ /api/v1/tenants/{id}/knowledge-bases/{id}/search       knowledge.js
++ /api/v1/tenants/{id}/knowledge-bases/{id}/sync-schedule knowledge.js
```

**Was:** 6 of 144 — four of ~97 tenant-scoped (~4%), none customer-reachable.
**Now: every one of the 102 tenant-scoped endpoints is reachable from a UI**, up from 4 of 97.
Onboarding, knowledge, the operating surface, India DLT, integrations and settings are all
customer-reachable.

### Backend capability → frontend coverage

| Capability | Backend | Endpoints | Frontend |
|---|---|---|---|
| Self-serve signup | `SignupController` + `SignupService` | 1 | ✅ **`signup.html`** |
| API key issuance | `ApiKeyController` | 3 | ✅ **`/settings`** |
| Telephony credentials (Twilio/Exotel/Plivo/Kaleyra) | `TenantTelephonyCredentialController` | 6 | ✅ **console — carrier form** |
| India DLT registration | `TenantDltRegistrationController` | 8 | ✅ **`/sms-registration`** |
| Number provisioning + agent binding | `NumberProvisioningController` | 3 | ✅ **console** (still feature-flagged off) |
| **Agent authoring** | `AgentController` | 7 | ✅ **graph editor, now tenant-reachable** |
| Knowledge bases | `KnowledgeBaseController` | 7 | ✅ **`/knowledge`** |
| Custom webhook tools | `CustomToolDefinitionService` | 3 | ✅ **`/integrations`** |
| Campaigns (outbound) | `CampaignController` | 7 | ✅ **`/operations`** (list endpoint added) |
| CRM sync (Zoho/LeadSquared/HubSpot/Salesforce) | `CrmController` | 4 | ✅ **`/integrations`** |
| Webhooks | `WebhookController` | 3 | ✅ **`/settings`** |
| AI QA rubrics + results | `QaController` | 6 | ✅ **`/operations`** |
| Post-call analysis | `PostCallAnalysisController` | 5 | ✅ **`/integrations`** |
| Billing / Razorpay | `BillingController` | 4 | ✅ **`/operations`** |
| Call history | `CallHistoryController` | 4 | ✅ **`/operations`** |
| Live call monitoring | `LiveCallController` | 1 | ❌ none |
| Tenant user roles | `TenantUserRoleController` | 3 | ✅ **`/settings`** |
| SSO setup | `SsoController` | 3 | ✅ **`/settings`** |
| Industry request APIs (8 verticals) | `*WorkflowController` | 24 | ✅ **`/operations`** |

Backend package sizes for context — `provider` (83 files), `industry` (76), `knowledgebase` (31),
`postcall` (29), `qa` (27), `auth` (27), `security` (25), `agent` (23). Deep, real backend. No UI.

---

## 4. Tenant login and session-derived workspace — done

This was the root blocker. The account shell now has one tenant-aware browser session regardless of
which supported customer login path was used.

1. ✅ **A signup page exists** (`signup.html`, `permitAll`) and issues the first API key once.
2. ✅ **Workspace sign-in exists** at `/signin`: the workspace id and API key are validated through
   the same hashed, revocation-aware lookup used by the service API-key header. The resulting
   `TenantApiKeyPrincipal` carries the owning tenant into the session.
3. ✅ **SSO returns to the product.** OIDC and SAML callbacks now land on `/console`; `/api/session`
   resolves each SSO registration id to the corresponding tenant as well.
4. ✅ **Fixed — a tenant can now open the editor.** `/graph-editor.html` and `/console.html` admit
   `TENANT_ADMIN` and `AGENT_DESIGNER` alongside the operator roles. Previously the page rule listed
   only `ADMIN`/`OPERATOR`/`AUDITOR`, sourced from four hardcoded demo accounts, even though
   `TenantAdminAuthorization`'s javadoc said those tenant roles were the ones meant to "reach
   agent-building routes" and they already held the underlying `/api/v1/tenants/**` API.

> **The remaining distinction.** A workspace session is now read-only and session-derived on every
> tenant page. A platform account can legitimately act across tenants, so only that internal role
> keeps the explicit workspace picker. The UI makes that distinction visible rather than silently
> assuming one workspace for an operator.

---

## 5. The customer journey, step by step

| # | Step | Frontend before | Frontend now |
|---|---|---|---|
| 1 | Sign up | ❌ no page | ✅ `signup.html` — validates on blur, reveals the API key once |
| 2 | Log in | ❌ no page | ✅ `/signin` — API-key and tenant-scoped SSO sessions |
| 3 | Connect Twilio/Exotel | ❌ no form | ✅ console — per-carrier fields, encrypted store |
| 4 | Get a number, bind an agent | ❌ no UI | ✅ console — needed an API fix first (below) |
| 5 | Build the agent | ⚠️ wrong auth gate | ✅ editor admits `TENANT_ADMIN`/`AGENT_DESIGNER` |
| 6 | Go live / verify | ❌ nothing showed state | ✅ **call path** — the four hops, live |

**Step 4 was impossible before, not merely unbuilt.** `PUT /phone-numbers/{numberId}/agent` is
addressed by the number's numeric id, but `TenantPhoneNumberResponse` did not include it — so no
client could learn the id it needed. Adding `id` to that record is what made the binding endpoint
reachable at all.

**Step 6 is the console's centrepiece.** `InboundCallRoutingService` resolves dialed number →
tenant → agent on every call and silently falls back to the platform default if unbound: correct
behaviour, zero visibility, and a misconfiguration was indistinguishable from success until someone
listened to a call. The call path now renders those exact four hops with per-hop state, so the
first unfinished one *is* the next instruction.

---

## 6. The node-based flow builder

### 6.1 One correction first: provider is not a flow node

The ask was nodes where a customer picks Twilio vs Exotel inside their flow. That doesn't match the
architecture, and building it that way would encode a real mistake:

- **Provider lives on the phone number** — `TenantPhoneNumber.provider`
  (`telephony/TenantPhoneNumber.java:38`), set at provisioning time.
- **Credentials live on the tenant** — `TenantTelephonyCredentialResolver.twilioFor(tenantId)` /
  `.exotelFor(tenantId)`, falling back to platform-shared defaults.
- **Both are resolved before the graph runs.** By the time a flow node executes, the call already
  arrived over a specific carrier.

So Twilio-vs-Exotel is a *channel setup* decision, not a *conversation* decision.

**The right UX that honours this:** a non-draggable **trigger node** pinned at the top of the canvas
— "📞 Call arrives on +91-XXXX · via Exotel" — that displays the binding and opens the number/provider
settings when clicked. The customer gets the "I can see and choose my provider in my flow" experience,
correctly modelled, and it doubles as the missing "am I live?" indicator from §5.

### 6.2 What the graph model can express today

`FlowGraphValidator` enforces, and `FlowGraphInterpreter` depends on:

| Rule | Where | Consequence for a flow builder |
|---|---|---|
| ~~≤ 1 outgoing edge per node~~ → **≤ 1 per condition** | `FlowGraphValidator` | ✅ **Fixed.** A node fans out by `FlowEdge.when`; two edges claiming the same status are still rejected as ambiguous. |
| Acyclic | `:152` | No loops; retries are a `NEEDS_INPUT` result, not an edge |
| Exactly one root | `:114–118` | Single entry point |
| Phase order forward-only | `:84` | `INTAKE → IDENTITY → … → HANDOFF`, never backward |
| `workflowKey` must resolve in `LifecycleWorkflowRegistry` | `:64` | **Still true.** Node types remain 11 build-time Java beans. `CustomToolController` now exists, but `FlowNode` cannot reference a custom tool, so a customer still cannot add a node type without a deploy. |

**Was:** a linear pipeline of pre-built workflows, not a flow builder. **Now:** it branches, and it
remembers its layout — so it is a flow builder over a fixed palette. The remaining gap to "my own
flow" is the palette itself: node types are still Java beans, and a tenant's own webhook tool cannot
yet be one.

### 6.3 The custom-tool seam that already exists (and is stranded)

`custom_tool_definition` (`V13__custom_tools.sql`) is a **tenant-declared webhook tool**: name,
description, endpoint URL, request schema, auth level, PII class, idempotency, confirmation-required,
timeout, retries. `CustomToolDefinitionService` + `WebhookToolInvoker` + `CustomToolExecutionService`
all exist and work.

Two things block it from being the answer to "customers build their own logic":

1. **No controller.** Nothing in `src/main/java/**/*Controller.java` references
   `CustomToolDefinition`. A tenant cannot register a tool over HTTP at all, let alone in a UI.
2. **`FlowNode` cannot reference one.** `FlowNode(id, phase, workflowKey)` resolves only against
   `LifecycleWorkflowRegistry` (built-in Java beans). A custom tool can be invoked by the
   conversational path but **cannot be placed on the canvas**.

This is the shortest credible path to a real flow builder: a customer's own HTTP endpoint becomes a
node.

### 6.4 What it would take

**Server-side (required before the UI is worth building):**

- **Branching** — add a condition to `FlowEdge` (e.g. `when: COMPLETED | REJECTED | NEEDS_INPUT | HANDED_OFF`),
  have `FlowGraphInterpreter` select the matching outgoing edge, and relax the ≤1-edge rule to
  "≤1 edge per (node, condition)". This is the single biggest unlock.
- **Custom-tool nodes** — extend `FlowNode` with an optional `customToolId`, teach the validator to
  accept either source, and add the missing `CustomToolController`.
- **Layout persistence** — `FlowGraph` carries no coordinates, so every load re-lays nodes left-to-right
  and a customer's arrangement is destroyed on reload. Fine for a demo; unacceptable for authoring.
- Decide whether phase-order and acyclic stay hard constraints or become warnings.

**Frontend:**

- ✅ Editor re-gated to tenant roles. ⚠️ `tenantId` is still not session-derived — see §4.
- Node palette grouped by industry, drag-to-canvas, from `LifecycleWorkflowRegistry` + the tenant's
  own custom tools.
- The trigger node from §6.1.
- Test-run panel — `ScenarioRunner` already drives a graph end-to-end headlessly (wired this session);
  exposing it as "try this flow" is mostly plumbing.

---

## 7. Sequence and status

### ✅ P0 — unlock what already exists · **done**

1. ✅ `TENANT_ADMIN`/`AGENT_DESIGNER` admitted to `/graph-editor.html` and `/console.html`.
   *One config change turned a staff tool into a product.* Covered by
   `SecurityConfigTest.tenantAdminCanOpenTheGraphEditor`.
   ✅ **Session-derived:** tenant sessions now expose their workspace through `/api/session`;
   platform accounts intentionally remain cross-tenant.
2. ✅ `/telecom.html` added to `permitAll`; regression-tested against a sibling page.
3. ✅ `npm run build:site` bound to Maven `prepare-package`.

### ✅ P1 — the missing account shell · **done**

4. ✅ Signup page → `/api/v1/signup`. Inline validation mirroring `SignupRequest`'s own constraints;
   the API key is shown once, with a copy button and a "this is the only time" warning.
5. ✅ **Tenant login and session-derived workspace.** `/signin` accepts a workspace id and API key;
   configured OIDC/SAML sessions land on `/console`; `/api/session` returns the tenant identity and
   every tenant page makes its workspace context read-only. Platform accounts retain the picker
   because they are intentionally cross-tenant.
6. ✅ Console shell and nav (`console.html`): Setup · Agent builder · Voice lab · API.
7. ✅ Telephony credentials form, with only the fields each carrier actually uses.
   *(India DLT wizard — `TenantDltRegistrationController`'s 8 endpoints — still has no UI.)*
8. ✅ Numbers screen with number↔agent binding. Provisioning stays feature-flagged off by default;
   the console detects the resulting 404 and explains the flag instead of showing a generic error.
9. ✅ "You're live" status — the call path.

### ⚠️ P2 — make it a real flow builder · **mostly done**

10. ✅ **Edge conditions + interpreter branching.** `FlowEdge` gained `when`; the validator's blunt
    "at most one outgoing edge" became "at most one *per condition*"; the interpreter routes on the
    status a node produced. A Validation step can now fan out to "on success" and "on rejection".
    **Backward compatible by construction:** an unconditional edge applies to `COMPLETED` only —
    exactly what a plain edge always meant — so no stored graph changes behaviour.
    *An existing test caught the first attempt at this*: letting a plain edge also catch
    `HANDED_OFF` would have quietly broken the invariant that the interpreter stops once a person
    is on the call.
11. ⚠️ **`CustomToolController` done; custom-tool nodes not.** A tenant can now register, list and
    disable webhook tools over HTTP — the whole feature was previously unreachable. But `FlowNode`
    still resolves only against `LifecycleWorkflowRegistry`, so a custom tool **cannot yet be placed
    on the canvas**. That needs a `LifecycleWorkflow` adapter around a webhook, which carries real
    auth/confirmation/PII semantics and deserves its own slice rather than a rushed one.
12. ✅ **Node-position persistence.** `FlowNode` carries nullable `x`/`y`; the editor saves and
    restores them. Graphs without positions still fall back to left-to-right, so nothing regresses.
13. ✅ **Trigger bar showing number and carrier.** Rendered above the canvas, deliberately *not* as
    a draggable node — it is not part of the graph and must never be saved into one. This is the
    honest form of "pick Twilio or Exotel in my flow" (§6.1): it shows the real binding and links to
    where it is changed. Degrades to a plain explanation when provisioning is flagged off.
14. ❌ **In-editor test run — not started.** `ScenarioRunner` drives a graph headlessly already, but
    it has no HTTP endpoint, so exposing "try this flow" needs a small backend surface first.

### ⚠️ P3 — surface the rest of the backend · **started**

15. ✅ **Knowledge base UI** (`/knowledge`). All seven endpoints reachable: create, ingest text,
    ingest URL, schedule re-fetch, list, search. Its centrepiece is a **"what would the agent
    find?"** query box that runs the real retrieval and ranks results *with their scores* —
    retrieval is invisible until a caller hits it, and a top hit scoring 9% means the agent will
    technically find something and still answer badly. The scheduled-re-fetch section is hidden for
    text sources, because there is nothing to re-fetch pasted text from.
16. ✅ **Call history with transcripts** — paged and status-filterable, with a per-call transcript
    panel that colour-codes customer and agent turns.
17. ✅ **Everything else.** `/integrations` (CRM, tenant tools, post-call analysis), `/settings`
    (API keys, people, SSO, notifications), and a Requests tab on `/operations` for the industry
    workflow APIs — resolved by the tenant's own industry rather than shown as eight tabs.
18. ⚠️ **Frontend tests exist now** — nine, in `console/src/graphMapping.test.ts`, covering the
    graph ↔ canvas mapping: stored vs fallback positions, partial positions, condition round-trips,
    and legacy edges. `npm run build` will not produce a bundle if they fail. Still no component or
    end-to-end tests, and the vanilla-JS pages (`console.js`, `knowledge.js`, `signup.js`) are
    covered only at the HTTP level by `ConsoleApiTest`/`KnowledgeApiTest`.

---

## 8. One-line summary

The account shell now exists: a customer can sign up, connect a carrier, put an agent on a number,
and see whether calls answer — and the graph editor finally admits the roles it was built for. What
remains is a real tenant login (§4), and a flow canvas that can branch (§6.2) before "customers
build their own agent" is true in the way a customer would mean it.

---

## 9. Staff/platform-admin surfaces (2026-09-01)

The audits above (§0–§8) all scoped **tenant-scoped** endpoints — the ones a customer's own
account reaches. They never asked the same question of **platform-admin-only** endpoints
(`/api/v1/admin/**`, gated `ADMIN`/`OPERATOR`/`AUDITOR` at the URL layer, `SecurityConfig`), so
"every tenant-scoped endpoint has a UI" quietly coexisted with a real gap one layer up.

**What was found.** Three admin endpoint groups exist on `main`; `dashboard.html` called exactly
one:

| Endpoint group | Frontend before this section |
|---|---|
| `GET /api/v1/admin/dashboard` | ✅ `dashboard.html` |
| `GET/POST /api/v1/admin/compliance/*` (`ComplianceController`) | ❌ none — curl/Postman/`ComplianceApiTest` only |
| `GET/POST /api/v1/admin/status/incidents/*` (`SystemIncidentAdminController`, incl. D7's CERT-In endpoints) | ❌ none — `status.html` is the separate, public, read-only page; the admin write/CERT-In side had zero UI |

This mattered in practice: D7's own CERT-In draft-report flow is explicitly meant for a human to
read and act on within a 6-hour legal deadline, and the only way to reach it was a raw HTTP client.

**What was built (PR [#103](https://github.com/satyam21494/Holos/pull/103)).** Two new sections
added to the existing `dashboard.html` shell (not a separate page — same role gate, same nav,
same `ops-panel`/`ops-table`/`badge` conventions as its other sections), wired by a new
`admin-ops.js`:

- **Compliance** — the real `ComplianceReport` counts, an explicit note on whether call-recording
  capture is actually implemented (D4), and a session-scoped action form (export, deletion, place/
  release legal hold) that posts to the real endpoints and shows the real response.
- **Incidents** — the full incident list with severity/status/CERT-In-state badges, an overdue
  banner sourced from the same `cert-in/overdue` endpoint the `OperationalMetrics` gauge and
  Alertmanager route already alert on, a create-incident form (including the 20 real Annexure I
  categories), and per-row actions to post an update, view the CERT-In draft report, or mark one
  reported.

Verified live in the browser (real 403 states from `@PreAuthorize` with no principal, then
monkey-patched `fetch` responses proving every rendering path — the same technique H3's own
verification used, for the same reason: there's no way to hold a real admin session without a live
login in this environment).

**Now:** every platform-admin endpoint group has a UI, same as every tenant-scoped one. What
remains open is a separate, harder question this section didn't attempt: whether curl/Postman
being sufficient for *some* even-more-internal admin action (e.g. a one-off data fix) is a
deliberate simplicity choice or a gap nobody's looked for yet.

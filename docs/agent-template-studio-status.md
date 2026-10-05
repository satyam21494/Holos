# Agent Template Studio Implementation Status

## Implemented

- Additive template catalog in the existing graph editor; legacy canvas, Vibe,
  versions, simulations, tools, and publishing remain available.
- Ten industry templates with search, industry/use-case filters, workflow
  outlines, requirements, and existing theme-aware recorded video previews.
- Server-persisted setup records with tenant ownership, validation,
  idempotent creation, optimistic revisions, and resume.
- Progressive configure, connections, voice, and review steps.
- Authorized registered-tool selection and search; credentials remain in the
  existing integrations/vault experience.
- Existing Vibe generation API produces a validated proposal displayed in a
  read-only, zoomable graph with an accessible node/edge list.
- Explicit unpublished-draft creation through the existing apply API.
- Runtime preview requires explicit authorization; edited configurations
  invalidate the current test. Recorded examples are not runtime tests.

## Not Yet Complete

- Catalog workflow outlines are not executable prebuilt template graphs.
- Connection health tests, OAuth setup, and credential mapping remain in the
  integrations page rather than the wizard.
- Knowledge source binding, business context, and voice audition are not
  integrated into this wizard.
- Persistent test evidence and mock execution. Test runs now return a real
  per-turn trace (see below), but it lives in memory for the life of the test
  session only, covers editor test sessions rather than live calls, and does
  not record token or cost usage.
- Template sharing/import, source filtering, regression scenario packs, and
  template upgrade/diff workflows are not implemented here.
- Advanced canvas-only node metadata (expressions, retries, knowledge sources,
  handoff contracts, schemas, memory scope) is still not part of the backend
  node contract. As of 2026-10-05 the server refuses those fields instead of
  silently dropping them; see "Node contract v1" below.

## Verification

- `npm --prefix console run build`: TypeScript, 23 tests, production bundle.
- `mvn -q -Dtest=TemplateSetupApiTest test`: two integration tests covering
  validation, isolation, idempotency, revision conflicts, and no publishing.
- Local Chrome checks: catalog search, both themes, recorded video metadata,
  mobile bounds, real setup creation/save, wizard navigation, and close.
- External provider calls and live Vibe generation were not executed by the
  browser test. No production deployment or publish was performed.

## Node contract v1 (2026-10-05)

`FlowNode` persists and executes exactly: `id`, `phase`, `workflowKey` or
`toolName`, canvas `x`/`y`, plus three authored fields:

- `label` (80 characters at most): display name, shown in the editor and in traces.
- `successMessage` (500): spoken instead of the step's own wording when it
  `COMPLETED`.
- `failureMessage` (500): spoken instead when it is `REJECTED`.

Prompts for missing input, confirmations and handoffs are never replaced, and
wording never affects routing. `FlowGraph.contractVersion` (currently 1) names
the contract; an unknown version is refused at save time. `FlowGraph`,
`FlowNode` and `FlowEdge` reject unknown JSON properties (`FlowContractJacksonConfig`),
so an unsupported setting returns a 400 naming the field rather than being
saved and never run. Graphs stored before these fields existed load unchanged.
The editor no longer offers inputs for unsupported settings; design-only step
kinds (condition, switch, loop, knowledge, ...) can be sketched but block a
save.

## Real test traces (2026-10-05)

`POST .../test-sessions/{id}/turns` returns a `trace` for the turn (node, kind,
status, next node, server-side latency, whether authored wording was used, and
the *names* of collected slots, never their values).
`GET .../test-sessions/{id}/trace` returns every turn plus a per-node roll-up.
Both are tenant-scoped. The editor's Runtime trace tab and the per-step "last
test run" panel read these; the previous formula-based latency, variables and
completion rates were removed.

## Template drafts and Vibe (2026-10-05)

The workbench's Vibe tab now hosts the server-backed Vibe Studio (proposal,
review, apply). The offline keyword generator and the three local blueprint
templates were removed, so there is one proposal lifecycle shared with Template
Studio. A template-created draft also gets a persisted safety scenario
(`templateSafetyScenario`) asserting only the published guardrails: the agent
must not ask for a CVV, a spoken PIN or a password. Still open: prebuilt
per-template graphs, knowledge-source binding (the version API does not accept
knowledge references yet) and outcome scenarios specific to each template.


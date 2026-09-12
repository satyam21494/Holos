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
- Detailed per-node runtime traces, mock execution, and persistent test
  evidence require runtime/API work.
- Template sharing/import, source filtering, regression scenario packs, and
  template upgrade/diff workflows are not implemented here.
- Advanced canvas-only node metadata is not part of the existing backend
  FlowNode contract; this change does not claim to make it executable.

## Verification

- `npm --prefix console run build`: TypeScript, 23 tests, production bundle.
- `mvn -q -Dtest=TemplateSetupApiTest test`: two integration tests covering
  validation, isolation, idempotency, revision conflicts, and no publishing.
- Local Chrome checks: catalog search, both themes, recorded video metadata,
  mobile bounds, real setup creation/save, wizard navigation, and close.
- External provider calls and live Vibe generation were not executed by the
  browser test. No production deployment or publish was performed.

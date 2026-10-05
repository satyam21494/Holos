# Holos Code Cleanup and Next Tasks

Reviewed: 2026-10-05. Branch: `main`. Baseline: `3c159d8` (PR #113).

## Executive Assessment

The first priority is to replace misleading builder simulations with real persisted behavior. Deleting unused components and assets is worthwhile, but smaller than the gap between the graph editor's visible controls and its executable backend contract.

There are working implementations for agent versioning, tenant-scoped operations, integration setup, payments, provider adapters, and the Java/Python media bridge. Preserve these. Several older roadmap documents describe them as absent and should no longer be used as the current implementation checklist.

This document recommends changes; it does not delete code or modify runtime behavior.

## Scope and Confidence

- Repository-wide tracked-file inventory: 2,056 files; 1,181 main Java files, 255 Java test files, 65 Flyway migration files, and 29 static HTML pages.
- Cross-file reference scans covered tracked source, configuration, tests, scripts, documentation, and static assets. Exact-content duplicate detection covered tracked files.
- Detailed inspection focused on graph authoring/runtime mapping, unused components/classes/assets, build and deployment workflows, SDK generation, provider routing, media selection, URL fetching, and current implementation-status documents.
- Coverage includes the Spring application, React console, static pages, marketing source bundles, Python media runtime, SDKs, migrations, infrastructure, and CI configuration.
- This is a static review, not proof that every execution path is correct. No full backend suite, live provider calls, deployment, or fresh cross-page browser audit was run for this document. Previous PR verification is not counted as fresh verification.
- An absent textual reference is strong evidence for an ordinary component, but not conclusive for reflection, dependency injection, external consumers, or dynamically generated asset paths. Conditional candidates below require verification before deletion.

## 1. Remove in the First Cleanup PR

| Candidate | Evidence and reason | Required verification |
| --- | --- | --- |
| `console/src/NodeInspector.tsx` | No tracked source imports or uses `NodeInspector`; the active node editor is inline in `BuilderWorkbench.tsx`, around line 900. Maintaining two implementations invites drift. | Remove the file, run console typecheck/build, and verify node selection/edit/delete on the active board. |
| The `EdgeInspector` component in `console/src/EdgeInspector.tsx:16` | The workbench imports only `EDGE_CONDITIONS` at line 62, not the component. The active route editor is in the workbench. | Move `EDGE_CONDITIONS` into a small shared route-model module first. Keep the constants; remove only the unused component and its motion import. |
| Inspector-only CSS in `console/src/styles.css:501` and related responsive/edge rules | The `.node-inspector*` family belongs to the two legacy inspectors. | After their removal, search JSX and generated class usage before removing each selector. Preserve shared workbench/sidebar styles. |
| `src/main/java/com/holos/billing/BillingPlanChangeRequest.java` | No references outside its own definition in tracked Java/XML/YAML, including tests; it is an ordinary record rather than a discovered Spring bean. | Check the billing controller's current request DTOs, compile, and run billing API tests. |
| `src/main/java/com/holos/events/LoggingEventPublisher.java` | No tracked references and no Spring bean annotation. The durable event path is `OutboxEventPublisher`. This unused alternative also logs full event payloads. | Verify no external configuration instantiates it; run outbox/event tests after removal. |
| Dead sample-call library in `src/main/resources/static/assets/voice-demo.js` | `#callLibraryRows` is no longer present in `voice-demo.html`. The code still declares `CALL_SCRIPTS` (line 173), speech voice-cache/listeners (line 904 onward), renderer, and playback handlers. `renderCallLibrary` immediately exits without its container. | Remove library-specific constants, functions, state, and listeners only. Preserve the live demo's speech synthesis at lines 588-597 and the active recorded replay section. Search every removed symbol for shared usage. |
| Four unused root dependencies | No tracked implementation imports `@paper-design/shaders-react`, `@react-three/drei`, `@react-three/fiber`, or `@shadergradient/react`. Actual scenes use Three.js directly. | Remove these entries, regenerate the root lockfile, and build both web and console bundles. Check whether root `react`/`react-dom` are needed after removal before deleting them too; the console has its own manifest. |

These are repository-supported candidates, not permission to delete public endpoints or persisted data contracts.

## 2. Verify Before Removing

| Candidate | Current evidence | Decision |
| --- | --- | --- |
| `src/main/java/com/holos/workflow/shared/AppointmentBookingWorkflow.java` | No tracked references or bean annotation. It was intended as a shared scheduling workflow, but is not currently instantiated. | Either register it with real use cases and tests or remove it. Do not confuse it with the active scheduling port or tenant-routed calendar adapter. |
| `src/main/resources/static/assets/consumer-services.css` | No literal filename references in tracked text. The current page has other consumer-services stylesheets. | Confirm the current HTML and stylesheet imports, then remove the obsolete stylesheet. |
| `src/main/resources/static/assets/holos-network.mp4` | No literal filename references found. | Confirm no external links depend on this public asset, then remove or archive it outside the application package. |
| `hotels-lobby-hero.png`, `insurance-claims-hero.png`, `retail-operations-hero.png`, `utilities-service-hero.png` under static assets | No literal filename references; corresponding JPG variants exist. | Verify the JPGs supply the active media and the PNGs are not retained source masters. Move source masters outside the shipping static directory or delete unused exports. |
| `sdks/node/git_push.sh` and `sdks/python/git_push.sh` | Exact duplicate generated helper scripts. | Remove from generated deliverables if unused; configure generation so they do not return. Duplicate generator-ignore files are normal package-local configuration and do not need consolidation. |
| `media-runtime/holos_media/livekit_agent.py` | Documented connectivity proof; production bridge exists in `livekit_bridge.py`. | Keep as an explicit example/test harness or relocate to examples. Remove only after its tests and troubleshooting role are replaced. |

Asset reference checks cannot see links from external sites. The deletion PR should state any URL compatibility impact.

## 3. Replace Before Removing: Builder Functionality

| Current code | Problem | Better implementation / removal condition |
| --- | --- | --- |
| `BuilderWorkbench.tsx:547`, `generateVibe` | Waits 420 ms, picks one of three templates by keyword, and emits a blueprint. A separate `VibeStudioPanel` already uses the server-side proposal lifecycle. | Use the existing Vibe API as the common implementation. Retain a clearly identified offline template fallback only if needed. Remove the duplicate generator after proposal review/apply behavior is preserved. |
| `BuilderWorkbench.tsx:692`, `runVoiceTest` | Sets status to passed after 800 ms without acquiring a microphone, measuring audio, or running telephony assertions. | Replace timer success with real input acquisition and measured results, or show unavailable until connected. A timer must never count as passed evidence. |
| `BuilderWorkbench.tsx:444`, selected node analytics | Completion, failures, latency, cost, errors, and drop-off are formulas based on node position. Variant comparison text reports a predetermined improvement. | Feed metrics from recorded node executions and experiment assignments. Until available, explicitly mark illustrative data or show no observations. Remove formulas when the endpoint is connected. |
| `BuilderWorkbench.tsx:566` and trace inspector near line 959 | Trace steps are constructed locally; context fields such as caller verification and confidence are hardcoded by step index. | Consume actual test/runtime events with node IDs, variables, tool result redaction, timings, and errors. Keep a separate graph walkthrough if useful, with accurate naming. |
| `BuilderWorkbench.tsx:971`, approvals and branches | Review state is local; branch snapshots/comments use localStorage. This cannot enforce multi-user approval, durable history, or concurrent editing. | Persist reviews/branches/comments under tenant and agent/version identity. Enforce publication approval on the server. Preserve local draft convenience while removing false shared-workflow claims. |
| `BuilderWorkbench.tsx:969`, rollback target button | Updates local text and a toast; no production version changes. | Select an actual historical version and call the governed version promotion/routing API. Show success only after confirmed server state. |
| `console/src/PhaseNode.tsx`, inline behavior fields, `console/src/graphMapping.ts:67`, `src/main/java/com/holos/agent/FlowNode.java:39` | UI metadata includes expressions, retries, prompts, mappings, etc. `toGraphDto` sends only IDs, phase, workflow/tool key, positions, and fixed edge outcomes. Backend nodes require a workflow or tool key. Advanced canvas settings are not an executable persisted contract. | Add a versioned supported-node contract, server validation and interpreter behavior. Round-trip every supported field. Disable unsupported executable settings until implemented; do not silently strip author input. |

The active canvas should remain the sole editing surface. Extract shared editors from the workbench if complexity warrants it, instead of reviving the unused upper-board inspectors.

## 4. Consolidation and Maintenance

### Styling and theme ownership

Authenticated pages load multiple layers: foundation, product/workspace shells, liquid glass, page styles, authenticated theme, and console layout overrides. The React editor additionally emits its own stylesheet. This is a maintenance risk, not evidence that any whole layer can be deleted safely.

Define one token owner for colors, typography, spacing, control heights, borders, focus, and dark/light mode. Inventory actual cascade winners before moving rules. Fold correction overrides into the owning component stylesheet incrementally. Keep the recent alignment fixes until equivalent behavior is verified on populated pages, narrow viewports, and dialogs.

`site.js:65` owns theme controls and stores `holos-theme`; retain compatibility with existing theme initialization and replay switching. Public marketing styles and operational console styles have different requirements and should not be merged merely because both use panels.

### HTTP policies

`SafeUrlFetcher`, `WebhookToolInvoker`, and `IntegrationUrlPolicy` share private-address protection but differ in transport implementation. `SafeUrlFetcher.java:77` validates one DNS result, then its Java HTTP client resolves separately; the class itself documents the rebinding gap. It also reads the entire response into a String.

Consolidate common outbound URL policy and bounded response handling, while preserving provider-specific authentication and allowed-host rules. Use the stronger tool invoker's resolution strategy as a reference, not an assumed drop-in replacement. Add mixed public/private DNS, rebinding, redirects, oversized bodies, and timeout cases. Keep knowledge ingestion and tool execution as distinct services.

### SDK generation drift

`sdks/generate.sh` rewrites Axios to `1.6.1`, while checked-in `sdks/node/package.json` uses `1.20.0`. Regeneration would undo the current dependency choice. Fix the generator/post-generation configuration before regenerating. Use one version source, verify generated clients compile, and add a spec/generation drift check. Do not hand-edit generated models as the primary repair mechanism.

### Build artifacts

`web/*.mjs` and `console/src/*` are source; `static/assets/*-scene.js`, motion bundles, and graph-editor bundles are generated outputs. Keeping shipped bundles is compatible with the current static server. Deleting them without changing packaging breaks distribution.

The Maven package phase already runs `build:site` (`pom.xml:365`) and copies fresh assets. Preserve that requirement. Decide explicitly whether generated outputs remain committed or become build-only artifacts, then update CI, Docker, and static deployment together.

### Deployment paths

OCI OKE, OCI small VM, AWS/EKS, and on-prem assets serve different targets. They are not automatic duplicates. For the current testing stage, identify the small VM path as the primary runbook and label other targets as optional.

CI publishes `ghcr.io/${{ github.repository }}` while the deploy workflow defaults to `ghcr.io/holos/bank-voice-agent:latest`. Align the deployment default with the actual published repository image and prefer an immutable tag/digest. Do not remove alternative infrastructure until its users and environments are known.

### Documentation

- Rewrite `media-runtime/README.md`: it says real STT/TTS selection and Java bridge are not built, but `providers/factory.py`, `session.py:47`, and `livekit_bridge.py` implement them.
- Mark `docs/production-readiness-delta.md` as historical. Its baseline says versioning is absent; `AgentVersionService` now implements create/update/promote/publish/traffic routing.
- Keep `docs/agent-template-studio-status.md` as a useful gap list, but update its verification date/counts when features change.
- Establish one current capability matrix with implementation, test, configuration, and live-verification status. Archive superseded milestones rather than retaining contradictory current checklists.

## 5. Keep These Components

- Flyway migrations: never delete or rewrite applied history to reduce file count. Add forward migrations.
- Mock provider ports, demo seeding, local preview data, and in-memory integration adapters: preserve explicit local/test paths. They are not redundant with live adapters.
- The provider factory and tenant-routed adapters: these select implementations and enforce boundaries.
- Generated protobuf stubs and SDK models: regenerate from their source contracts; do not classify generated repetition as unused business code.
- Tenant authorization, tool confirmation, redaction, credential encryption, consent, transactional outbox, webhook delivery, and payment reconciliation: retain and verify when neighboring code changes.
- Existing agent versioning, draft autosave, simulation/test panels, template setup persistence, and the claims Example agent: keep working behavior while completing the missing runtime contracts.
- Recorded Voice Lab media: the 20 theme-specific files total about 47 MB on this checkout and are referenced dynamically by the replay catalog. Move them to object storage/CDN if package size matters; do not delete them as unreferenced assets.
- `framer-motion`, `motion`, and `three`: actual source imports exist. Different motion package names/versions may be consolidatable, but are not currently proven unused.

## 6. Coverage by Area

| Area | Cleanup direction | Remaining validation / work |
| --- | --- | --- |
| Authentication, tenant/security | Preserve isolation and role boundaries | Recheck permissions under real tenant accounts when wiring builder publication/reviews. |
| Agents, Vibe, templates | Remove dead editors and duplicate proposal generation | Complete executable graph fields, template graphs, persistent approvals and test evidence. |
| Conversation/workflow runtime | Keep registered workflows and deterministic safeguards | Add supported control-flow semantics; decide the unused shared appointment workflow's role. |
| Media/telephony | Retain Java/Python bridge and live provider selection | Both media paths still instantiate `MockTurnDetector`; implement configurable real endpointing and test a real carrier call. |
| CRM/calendar/data/MCP | Preserve adapters and setup APIs | Catalog states CRM sync is outbound only and runtime MCP graph binding unsupported. Close those gaps only for selected product use cases. |
| MongoDB connector | Existing client targets legacy Atlas Data API; catalog marks unavailable | Replace with a supported adapter or remove new-connection availability while preserving persisted enum compatibility. |
| Billing/Razorpay | Remove unused DTO; keep reconciliation and refunds | Verify complete checkout/webhook/invoice/refund flow in a configured sandbox. |
| Operations/QA/post-call | Keep real services and pagination | Validate tenant-wide metrics and details against known seeded totals; do not rely solely on preview fixtures. |
| Knowledge | Keep ingest/retrieval ports | Harden outbound URL fetching and bounded content ingestion. |
| SMS/WhatsApp | Both Gupshup and direct Meta code exist | Verify selected provider onboarding and delivery callbacks; do not reimplement an already present client. |
| Infrastructure/observability | Label primary development target | Repair image default, investigate failing backend CI, and document actual runtime provider configuration. |
| Static/public pages | Remove proven unused exports only | Build and inspect affected scenes after dependency/asset cleanup. |
| SDK/proto | Fix generator drift | Automate reproducibility and language-specific smoke tests. |

## 7. Next Task Sequence

| Order | Task | Done when |
| --- | --- | --- |
| 1 | Diagnose the last reported failing `CI / test` for PR #113 | The failure is reproduced or traced to its exact environment cause, fixed where needed, and backend tests/package checks pass. Its current GitHub status was not rechecked during this audit. |
| 2 | Ship the small dead-code cleanup | Unused inspector components, DTO/publisher, obsolete sample library, and unused dependencies are removed with no lost graph editing or live voice behavior. Conditional assets have reference evidence. |
| 3 | Make builder results truthful | Timer-based passed status and invented operational metrics are removed; walkthroughs and examples are explicitly identified; real preview retains server results. |
| 4 | Extend the persisted graph contract | Supported node behaviors and fields survive save/load, execute under server validation, and are covered by positive/failure tests. Unsupported settings cannot silently disappear. |
| 5 | Connect real node trace and metrics | Test sessions emit node/tool events; the UI shows actual variables, outcomes, latency, and usage for the selected run with redaction and tenant isolation. |
| 6 | Unify Vibe and executable templates | Both entry points use the existing proposal lifecycle; selected industry templates create executable validated drafts, with knowledge/tool/voice bindings and test scenarios. |
| 7 | Persist reviews and operational rollback | Server-authored review history gates publication; rollback changes real routing/version state; concurrent edits receive revision conflicts. |
| 8 | Complete voice endpointing and lab tests | Configurable VAD/turn detection replaces `MockTurnDetector` on live paths; microphone/audio tests measure interruptions and latency; a configured carrier call proves end-to-end behavior. |
| 9 | Harden outbound requests and selected integrations | Bounded URL ingestion and DNS policy pass adversarial tests; chosen CRM/calendar/MCP flows have contract tests and live verification where credentials permit. |
| 10 | Consolidate theme/layout ownership | Shared tokens and component rules cover populated sign-in/authenticated pages, mobile, light/dark, dialogs, and keyboard focus without depending on expanding overrides. |
| 11 | Repair build/SDK/deployment reproducibility | Regeneration preserves dependencies; bundles are fresh; deployment references the published image; media storage strategy is documented. |
| 12 | Publish an accurate capability matrix | Each feature has implemented/tested/configured/live-verified status and one current owner/runbook; historical docs are clearly labeled. |

## Suggested PR Boundaries

1. Dead files, obsolete library, unused dependencies, and generator configuration fixes.
2. Builder truthfulness and consolidation of Vibe entry points.
3. Backend graph-contract extension plus matching persistence/runtime/UI changes.
4. Real trace/analytics and durable review/rollback.
5. Media endpointing and provider verification.
6. Theme/cascade consolidation, packaging, and documentation refresh.

Keep each PR focused. Avoid combining migration changes, security policy changes, and stylesheet cleanup into one large deletion patch. No removal should be approved solely because a class name or filename has no direct textual reference.

## Progress, 2026-10-05 (tasks 1-6 of the sequence)

| Task | Status |
| --- | --- |
| 1. CI failure | Done. The failing step was the Trivy gate, not the backend tests: Jackson 2.21.4, Tomcat 10.1.55 and Netty 4.1.135 carried CRITICAL/HIGH CVEs, and an OpenSSH private key (`infra/oci/dev/keys/holos-dev`) was tracked. Dependencies bumped by property override, key untracked and ignored, Trivy `pom.xml` clean, backend suite green. **The key is still in git history and must be rotated.** |
| 2. Dead-code cleanup | Done for section 1 (both inspectors, `BillingPlanChangeRequest`, `LoggingEventPublisher`, the dead call library and its CSS, six unused root dependencies). From section 2: `consumer-services.css`, four unreferenced `*-hero.png` files and the two duplicate `git_push.sh` scripts were removed (and the generator now deletes them). Left in place on purpose: `holos-network.mp4` (public URL, external links cannot be ruled out), `AppointmentBookingWorkflow` (needs a product decision) and `livekit_agent.py`. |
| 3. Truthful builder | Done. Timer-based "passed", invented node analytics, fixed 91.4% metrics, fake presence/avatars/collaborators, simulated trace latency and variables, local-only credential/trigger/knowledge cards and the fake rollback/contract toasts were removed or relabelled. The voice check now measures a real microphone. Local-only review/branch state is labelled as this-browser-only. |
| 4. Persisted graph contract | Partly done, by design. Contract v1 persists and executes `label`, `successMessage` and `failureMessage`; everything else the canvas could hold is refused by the server and disabled in the editor. Control-flow semantics (expressions, retries, knowledge, handoff contracts) are **not** implemented. |
| 5. Real trace and metrics | Done for editor test sessions: per-turn node, status, next node, server latency and slot names, plus a per-node roll-up. Not done: traces for live calls, durable storage, token/cost usage. |
| 6. Vibe and templates | Partly done. One proposal lifecycle (workbench Vibe tab now uses the server Vibe Studio; local generator and templates removed) and a saved safety scenario per template draft. Not done: prebuilt per-template graphs, knowledge binding (no API for it), template-specific outcome scenarios. |


## Progress, task 7 (reviews, rollback, revision conflicts)

| Area | Status |
| --- | --- |
| Reviews | Done. `POST/GET .../versions/{id}/reviews` store APPROVED / CHANGES_REQUESTED under the authenticated identity (never a client-supplied name), pinned to a SHA-256 fingerprint of the version content. An approval stops counting once the draft changes. |
| Publication gate | Done, **off by default**. `agent.versioning.review.required=true` makes promotion to PRODUCTION return 409 until the current content has an approval and no later change request; `agent.versioning.review.distinct-reviewer=true` also forbids the approver from publishing. Enabling it is a deployment decision, so existing tenants are unaffected until it is set. |
| Release history | Done. Every promotion to PRODUCTION, rollback and retirement is recorded in `agent_version_event` (V67). `GET .../release-history` returns events and valid rollback targets. |
| Rollback | Done. `POST .../versions/{id}/rollback` (tenant admin, reason required) archives the other production versions and restores the target, so `AgentVersionTrafficRouter` serves it immediately. Only a version with a recorded production history can be restored; it re-runs content validation and does not need a fresh review. |
| Revision conflicts | Done. Versions carry a JPA `@Version` revision. `PUT .../versions/{id}` honours `If-Match`; a stale revision returns 409 with `currentRevision`. Without the header the save is unchecked (older API clients). The editor sends it, stops autosaving on a conflict and offers "Reload latest copy". |
| Editor | Review tab shows server reviews, the policy and why Publish is blocked, a rollback form with confirmation, and release history. Branch snapshots and notes remain browser-only and are labelled so. |

Known limits: V67 only backfills a PRODUCTION event for versions live at migration time, so older releases that were already archived cannot be rolled back to. The review gate is not enforced for the `STAGING` step. Backend coverage is in `AgentVersionReviewAndRollbackTest`, `AgentVersionReviewGateTest` and `AgentReleaseApiTest`; the editor changes are type-checked and the bundle rebuilt, but were not exercised in a browser against a running server.

## Progress, task 8 (voice endpointing and lab tests)

| Area | Status |
| --- | --- |
| Endpointing | Done for the gRPC session path and the LiveKit bridge. `EnergyVadTurnDetector` ends a turn after real trailing silence (default 700 ms after at least 200 ms of speech, 30 s hard cap) against an adaptive noise floor. `HOLOS_TURN_DETECTOR=auto` (default) uses it for every real STT provider and keeps the frame-count mock only for mock STT, whose transcript timing is frame-based; `vad` / `mock` force either. Tunables: `HOLOS_VAD_MIN_RMS`, `_FLOOR_RATIO`, `_MIN_SPEECH_MS`, `_END_SILENCE_MS`, `_MAX_TURN_MS` (invalid values fail loudly). |
| Lab | Done. `python -m holos_media.lab` prints endpoint latency, false cuts and speech-onset latency for synthetic scenarios; `python -m holos_media.lab file.wav` reports where a real 16 kHz mono recording would end turns. Covered by `tests/test_turn_detection.py`. |
| Not done | (1) The detector is energy-based, not Silero or a semantic model: it cannot tell a long mid-sentence pause (over the window) from a finished turn and cannot reject loud non-speech noise. The `TurnDetector` protocol is unchanged, so a model can replace it. (2) `livekit_agent.py` is the mock echo loop and keeps the mock detector on purpose. (3) No live capture from a microphone and **no configured carrier call was made**; there are no carrier credentials in this environment, so end-to-end behaviour on a real call is unverified. (4) Interruption (barge-in) handling during TTS playback is measured as onset latency only; nothing yet stops playback on caller speech. |

## Progress, task 10 (theme, dialog and focus ownership)

| Area | Status |
| --- | --- |
| Shared rules | Done for focus, dialogs, reduced motion and forced-colors: `assets/ui-contract.css` is the single owner, linked last on all 15 signed-in pages plus sign-in. Its focus rule uses an intentional `html:root` specificity escalation so older page rules (lime/cyan outlines, unreadable on light) cannot win; duplicate focus rules in `console-layout.css` were removed. |
| Light-theme defects found and fixed on sign-in | Sign-in button text was 1.04:1 (the inverting `--product-black` token was used as text-on-lime); added non-inverting `--product-on-signal`. Links were 1.11:1 and the kicker 1.48:1; added `--product-link` / `--product-accent-text` with darker light values. Measured after the fix: 0 text nodes under 3:1 in light, mobile (375 px) and dark; focus ring 8.1:1 against the light page. |
| Enforcement | `npm run check:ui` (now a CI step) fails when a signed-in page omits `ui-contract.css` as its last stylesheet, runs the theme bootstrap after the first stylesheet, has a viewport-less head or an unnamed `<dialog>` (one found and fixed in `inbox.html`), or a stylesheet removes `:focus` outlines with no replacement. |
| Not done | The 21k lines of per-page CSS were not rewritten: `liquid-glass.css` still carries about 90 `!important` rules and the `--lg-*` / `--product-*` / `--holos-ref-*` token families still overlap. Signed-in pages were checked only for keyboard focus, dialog rendering and 375 px overflow, against a static server with no seeded data, not for populated states; the automated contrast probe cannot see gradient or translucent backgrounds, so signed-in pages were reviewed by eye, not by number. Run `scripts/ui-alignment-audit.cjs` against a seeded server before release. |

## Progress, tasks 9, 11 and 12

| Task | Status |
| --- | --- |
| 9. Outbound hardening | Done for the in-repo surfaces. `PrivateAddressGuard` is the single address rule (IPv4-mapped IPv6, CGNAT incl. 100.100.100.200, benchmarking/doc/reserved ranges, ULA, NAT64; IPv6 only inside 2000::/3); the MCP and integration policies now use it instead of private copies. `SafeUrlFetcher` resolves inside the connection's own resolver (no DNS rebinding window), rejects a name if any answer is private, rejects credentials, caps the body at 2 MB (chunked included) and refuses redirects; IP literals are checked up front because the HTTP client never resolves them. Calendar adapters now book the requested slot (all three previously booked "now + 1 h" whatever the caller chose), refuse a slot id that is not a time, and cap provider responses at 1 MB. Contract tests cover the Google, Cal.com and Calendly request shapes; LeadSquared, HubSpot, Zoho, Salesforce and MCP already had stub-server contract tests. **Not done:** no live verification (no credentials here); Calendly's `POST /scheduled_events` booking call is unconfirmed against its real API (Calendly's public API books through invitees), so treat Calendly booking as unproven; webhook delivery (`WebhookDeliveryClient`) and OpenAI clients still use unbounded `ofString` bodies against fixed, trusted hosts. |
| 11. Reproducibility | Done. SDK pins live in `sdks/versions.env`; `generate.sh` applies them (it used to hard-code axios 1.6.1 while the checked-in SDK used 1.20.0) and `sdks/check-drift.sh` fails CI on disagreement or generator clutter. CI now also fails when `mvn package` rebuilds frontend bundles that differ from the committed ones (the 13 web bundles and the console bundle were verified byte-identical on rebuild today). Deployment references the image CI actually publishes (`ghcr.io/satyam21494/holos`; the old `ghcr.io/holos/bank-voice-agent` default existed nowhere); the deploy workflow refuses any other image, and `:latest` for prod; CI prints the pushed digest. `docs/media-storage-strategy.md` records the decision and the migration path; `voice-replays.js` accepts a CDN base via a meta tag. `media-runtime/README.md` rewritten to match the code. **Not done:** AWS/Terraform placeholders (`ghcr.io/your-org/...`) were left as placeholders; the OCI small-VM path is named the primary runbook, not exercised; the SDK models were not regenerated (needs Java and network). |
| 12. Capability matrix | Done: `docs/capability-matrix.md`, checked by `npm run check:matrix` (CI) for vocabulary and for source paths that exist. Human owners are not assigned in the repository; the column names the document of record instead. Statuses were set conservatively from repository evidence: almost nothing is live-verified. |

## Progress, follow-ups (2026-10-05, after tasks 1-12 merged)

| Item | Status |
| --- | --- |
| Task 7 in a real browser | Done against a local app (H2, mock providers): review recorded and listed under the signed-in user, rollback from the UI changed real state (v1 PRODUCTION, v2 ARCHIVED, ROLLED_BACK_TO and ROLLED_OFF events), the edit-conflict banner appeared after an out-of-band save and "Reload latest copy" cleared it. Found and fixed: single-prompt versions were judged as an empty graph, which blocked publishing every one of them. |
| Response bodies | Done. `BoundedBody` caps every outbound response read into memory (4 MB for the OpenAI, QA, vibe and data-source clients); webhook delivery discards the reply body it never used. |
| Calendly | Booking now follows Calendly's public docs: `POST /invitees` with `event_type`, `start_time`, `invitee{name,email,timezone}`; cancel via `POST /scheduled_events/{uuid}/cancellation`. It needs the invitee's email (`customerEmail` is new on the booking request) and a paid plan. Contract-tested only; not run against a live account. |
| SDKs | Regenerated. Found: springdoc 2.6.0 does not work with Spring Boot 3.5 (`/api-docs` answered 500, which is why `sdks/openapi.json` was 90 paths stale); upgraded to 2.8.13, pinned the spec to OpenAPI 3.0 for the generator, added a test that renders the document. `generate.sh` now validates the spec before deleting anything, keeps the lockfile and applies the axios typing fix that used to live only as a hand edit. Both smoke tests pass against a local instance. |
| Voice, task 8 gaps | Barge-in and transcript-aware end-of-turn are in. The LiveKit bridge keeps reading the caller while the agent speaks (the reply is its own task), stops playback and clears the queued audio after `HOLOS_BARGE_IN_MS` (default 250 ms) of unbroken caller speech, and lets the partial transcript shorten (sentence-final) or lengthen (trailing "and", comma, digit) the silence window. **Not done:** no Silero or learned model (it needs a model download and an onnx runtime dependency); echo from the carrier leg is not cancelled and can read as speech; the gRPC session path does not stream playback so it has no barge-in; nothing was exercised on a real call. |
| UI audit | Probed 9 signed-in pages in the browser against the seeded local app at 1024 px and, in the light theme, at 375 px: zero horizontal overflow and zero overlapping text on all of them. The seed holds almost no data, so populated tables are still unaudited, and per-page CSS consolidation was not started. |
| Live verification | Runbook written (`docs/live-verification-runbook.md`); not run, no credentials. |
| **Deliberately not done** | **Knowledge binding:** `agent_version.knowledge_base_refs_json` exists but is always `[]` and nothing reads it; calls fall back to every knowledge base of the tenant. Binding a version to chosen bases means plumbing the agent version into the live call path, and storing a selection that no runtime honours would repeat the "setting silently disappears" fault the graph contract was fixed for. **Prebuilt per-template graphs:** template drafts are still generated from the server's registered workflows; hand-authored graphs would need workflows that exist per industry. **Further node behaviours:** no concrete list exists to implement. |

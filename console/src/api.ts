// Thin fetch wrapper over com.holos.agent.AgentController — same plain-fetch, same-origin-auth
// shape /assets/dashboard.js already uses for its own API calls (Basic auth already cached by the
// browser for this origin once the page itself loaded, so no explicit credentials handling here).

export type WorkflowPhase =
  | "INTAKE"
  | "IDENTITY"
  | "VALIDATION"
  | "LOOKUP"
  | "CONFIRMATION"
  | "ACTION"
  | "RESULT"
  | "AUDIT"
  | "HANDOFF";

/**
 * One step of a saved flow, exactly the fields the server's node contract (v1) supports. Anything
 * not listed here is rejected by the server instead of ignored, so the editor must not send it:
 * see `PhaseNodeData` for the editor-only settings that are therefore never persisted.
 */
export interface FlowNodeDto {
  id: string;
  phase: WorkflowPhase;
  workflowKey: string | null;
  toolName?: string | null;
  /** Canvas position, persisted server-side so a layout survives a save/load round trip. Null on
   * graphs authored before positions existed, or by API rather than by canvas. */
  x?: number | null;
  y?: number | null;
  /** Author's display name for the step (80 characters at most). Never read by routing. */
  label?: string | null;
  /** Replaces what the caller hears when this step COMPLETES (500 characters at most). */
  successMessage?: string | null;
  /** Replaces what the caller hears when this step is REJECTED (500 characters at most). */
  failureMessage?: string | null;
}

/** The node contract version this editor writes; mirrors FlowGraph.CURRENT_CONTRACT_VERSION. */
export const FLOW_CONTRACT_VERSION = 1;
export const FLOW_LABEL_MAX = 80;
export const FLOW_MESSAGE_MAX = 500;

/** Mirrors com.holos.workflow.WorkflowStatus. Only the statuses an edge can meaningfully branch on
 * are offered: the interpreter ignores edges for NEEDS_INPUT/NEEDS_VERIFICATION/NEEDS_CONFIRMATION,
 * because those are mid-turn states of a node that has not finished. */
export type EdgeCondition = "COMPLETED" | "REJECTED" | "HANDED_OFF";

export interface FlowEdgeDto {
  from: string;
  to: string;
  /** null means unconditional — taken on COMPLETED, which is what a plain edge has always meant. */
  when?: EdgeCondition | null;
}

export interface FlowGraphDto {
  nodes: FlowNodeDto[];
  edges: FlowEdgeDto[];
  /** Which node contract the graph was written against. Omitted means the current one. */
  contractVersion?: number;
}

export type ToolAuthLevel = "NONE" | "IDENTIFIED" | "VERIFIED" | "STEP_UP";
export type ToolIdempotency = "READ_ONLY" | "IDEMPOTENT_KEYED" | "NON_IDEMPOTENT";

export interface ToolCatalogDto {
  toolName: string;
  description: string;
  source: "FUNCTION" | "CUSTOM";
  protocol: "BUILT_IN" | "WEBHOOK";
  workflowKey: string | null;
  authLevel: ToolAuthLevel;
  piiClass: string;
  idempotency: ToolIdempotency;
  confirmationRequired: boolean;
  timeoutMs: number;
  maxAttempts: number;
  industries: string[];
  customToolId: string | null;
  enabled: boolean;
}

export interface CustomToolCreateRequest {
  toolName: string;
  description: string;
  industries: string[];
  endpointUrl: string;
  requestSchemaJson: string;
  authLevel: ToolAuthLevel;
  piiClass: "NONE" | "CONTACT" | "FINANCIAL" | "HEALTH" | "BIOMETRIC";
  idempotency: ToolIdempotency;
  confirmationRequired: boolean;
  timeoutMs: number;
  maxAttempts: number;
}

export interface AgentDefinitionDto {
  agentId: string;
  tenantId: string;
  name: string;
  industry: string;
  createdAt: string;
}

export type AgentVersionStatus = "DRAFT" | "STAGING" | "PRODUCTION" | "ARCHIVED";

export type WhoSpeaksFirst = "AGENT" | "CALLER";

/** Mirrors com.holos.agent.DataRetentionPolicy. Configuration layer only today — not yet wired
 * into CallSessionRecord.retentionUntil or any compliance sweep. */
export type DataRetentionPolicy = "KEEP_FOREVER" | "DAYS_30" | "DAYS_90" | "DAYS_365";

/** Mirrors com.holos.agent.PiiHandling. Configuration layer only today — TranscriptRedactor still
 * runs unconditionally regardless of this field. */
export type PiiHandling = "EVERYTHING" | "EVERYTHING_EXCEPT_PII" | "BASIC_ATTRIBUTES_ONLY";

export interface AgentVersionDto {
  versionId: string;
  agentId: string;
  versionNumber: number;
  status: AgentVersionStatus;
  agentType: "SINGLE_PROMPT" | "CONVERSATION_FLOW";
  promptText: string | null;
  graph: FlowGraphDto | null;
  /** Null on every one of these three means "use the platform default for this tenant's market" —
   * see com.holos.agent.AgentVoiceConfig. Not yet wired into the live call: the runtime still
   * always uses the tenant-market-wide voice/model. Authoring and persisting the choice comes
   * first; the provider wiring is a separate, tracked follow-up. */
  voiceId: string | null;
  languageCode: string | null;
  llmModel: string | null;
  welcomeMessage: string | null;
  whoSpeaksFirst: WhoSpeaksFirst | null;
  pauseBeforeSpeakingMs: number | null;
  interruptionSensitivity: number | null;
  reminderIntervalSeconds: number | null;
  reminderCount: number | null;
  voicemailDetectionEnabled: boolean | null;
  ivrHangupEnabled: boolean | null;
  dataRetentionPolicy: DataRetentionPolicy | null;
  piiHandling: PiiHandling | null;
  dynamicVariables: Record<string, string> | null;
  toolBindings: string[];
  createdAt: string;
  promotedAt: string | null;
  promotedBy: string | null;
  /** Changes on every write to the version. Send it back as the expected revision when saving a
   * draft so a save from a stale window is refused instead of overwriting newer edits. */
  revision: number;
}

export interface AgentToolDto {
  name: string;
  description: string;
  source: "BUILT_IN" | "CUSTOM" | string;
  workflowKey: string;
  authLevel: string;
  piiClass: string;
  idempotency: string;
  confirmationRequired: boolean;
  timeoutMs: number;
  maxAttempts: number;
  auditEventType: string;
  handoffOnFailure: boolean;
  enabled: boolean;
}

export interface AgentVoiceConfigDto {
  voiceId?: string | null;
  languageCode?: string | null;
  llmModel?: string | null;
}

/** Mirrors com.holos.models — the platform-wide model catalog, not tenant-scoped. */
export type ModelCategory = "SPEECH_TO_SPEECH" | "TEXT_LLM";
export type ModelProviderName = "OPENAI" | "ANTHROPIC" | "GOOGLE";
export type ModelIntegrationStatus = "LIVE" | "PLANNED";

export interface CostPerMinuteEstimateDto {
  lowUsd: number;
  highUsd: number;
  source: string;
}

export interface ModelCatalogEntryDto {
  provider: ModelProviderName;
  modelId: string;
  displayName: string;
  category: ModelCategory;
  integrationStatus: ModelIntegrationStatus;
  aiCostPerMinute: CostPerMinuteEstimateDto;
  notes: string;
}

export interface TelephonyCostEstimateDto {
  market: "INDIA" | "GLOBAL";
  costPerMinute: CostPerMinuteEstimateDto;
}

export interface ModelCatalogResponseDto {
  models: ModelCatalogEntryDto[];
  telephonyEstimates: TelephonyCostEstimateDto[];
  disclaimer: string;
}

/** Mirrors com.holos.agent.AgentBehaviorConfig — every field null means "unset" (UNSET). */
export interface AgentBehaviorConfigDto {
  welcomeMessage?: string | null;
  whoSpeaksFirst?: WhoSpeaksFirst | null;
  pauseBeforeSpeakingMs?: number | null;
  interruptionSensitivity?: number | null;
  reminderIntervalSeconds?: number | null;
  reminderCount?: number | null;
  voicemailDetectionEnabled?: boolean | null;
  ivrHangupEnabled?: boolean | null;
  dataRetentionPolicy?: DataRetentionPolicy | null;
  piiHandling?: PiiHandling | null;
}

// --- Vibe Agent Studio: prompt-to-governed-flow proposals ---

/** A proposal is intentionally independent of agent versions. It is reviewable and auditable
 * before it can create a DRAFT; nothing generated here is ever deployed directly. */
export type VibeGenerationStatus = "VALIDATED" | "APPLIED" | "REJECTED";

export interface VibeFlowGenerationDto {
  generationId: string;
  agentId: string;
  baseVersionId: string | null;
  objective: string;
  context: string | null;
  title: string;
  summary: string;
  graph: FlowGraphDto;
  toolBindings: string[];
  safetyNotes: string[];
  provider: string;
  status: VibeGenerationStatus;
  createdBy: string | null;
  createdAt: string;
  appliedBy: string | null;
  appliedVersionId: string | null;
  appliedAt: string | null;
  rejectedBy: string | null;
  rejectionReason: string | null;
  rejectedAt: string | null;
}

export interface VibeFlowApplyDto {
  generation: VibeFlowGenerationDto;
  version: AgentVersionDto;
}

export class ApiError extends Error {
  /** HTTP status, or 0 when the failure never reached the server. */
  readonly status: number;
  /** The problem document the server sent, for fields beyond `detail` (e.g. `currentRevision`). */
  readonly problem: Record<string, unknown> | null;

  constructor(message: string, status = 0, problem: Record<string, unknown> | null = null) {
    super(message);
    this.status = status;
    this.problem = problem;
  }

  /** True when a draft save was refused because the version changed since it was loaded. */
  get isRevisionConflict(): boolean {
    return this.status === 409 && typeof this.problem?.currentRevision === "number";
  }
}

export interface TemplateSetupConfig {
  name: string; goal: string; instructions: string; welcome: string; voiceId: string;
  language: string; model: string; step: number; tools: string[]; generationId: string | null;
}
export interface TemplateSetupDto { id: string; agentId: string; templateId: string; industry: string; revision: number; config: TemplateSetupConfig }
export function listTemplateSetups(tenant: string): Promise<TemplateSetupDto[]> {
  return request(`/api/v1/tenants/${encodeURIComponent(tenant)}/template-setups`);
}
export function saveTemplateSetup(tenant: string, setup: TemplateSetupDto): Promise<TemplateSetupDto> {
  return request(`/api/v1/tenants/${encodeURIComponent(tenant)}/template-setups/${encodeURIComponent(setup.id)}`, {method:'PUT', body:JSON.stringify({revision:setup.revision, config:setup.config})});
}
export function createTemplateSetup(tenant: string, id: string, templateId: string, config: TemplateSetupConfig): Promise<TemplateSetupDto> {
  return request(`/api/v1/tenants/${encodeURIComponent(tenant)}/template-setups`, {method:'POST', body:JSON.stringify({id, templateId, config})});
}

async function request<T>(url: string, init?: RequestInit): Promise<T> {
  const response = await fetch(url, {
    ...init,
    headers: {
      Accept: "application/json",
      ...(init?.body ? { "Content-Type": "application/json" } : {}),
      ...init?.headers,
    },
  });
  if (!response.ok) {
    const problem = await response.json().catch(() => null);
    throw new ApiError(problem?.detail ?? `Request failed with status ${response.status}`, response.status, problem);
  }
  if (response.status === 204) {
    return undefined as T;
  }
  return (await response.json()) as T;
}

export function listAgents(tenantId: string): Promise<AgentDefinitionDto[]> {
  return request(`/api/v1/tenants/${encodeURIComponent(tenantId)}/agents`);
}

/** Not tenant-scoped -- one catalog for every tenant, see com.holos.models.ModelCatalogController. */
export function fetchModelCatalog(): Promise<ModelCatalogResponseDto> {
  return request("/api/v1/models");
}

export function createAgent(tenantId: string, name: string, industry: string): Promise<AgentDefinitionDto> {
  return request(`/api/v1/tenants/${encodeURIComponent(tenantId)}/agents`, {
    method: "POST",
    body: JSON.stringify({ name, industry }),
  });
}

export function listVersions(tenantId: string, agentId: string): Promise<AgentVersionDto[]> {
  return request(
    `/api/v1/tenants/${encodeURIComponent(tenantId)}/agents/${encodeURIComponent(agentId)}/versions`,
  );
}

export function getVersion(tenantId: string, agentId: string, versionId: string): Promise<AgentVersionDto> {
  return request(
    `/api/v1/tenants/${encodeURIComponent(tenantId)}/agents/${encodeURIComponent(agentId)}/versions/${encodeURIComponent(versionId)}`,
  );
}

export function createConversationFlowVersion(
  tenantId: string,
  agentId: string,
  graph: FlowGraphDto,
  voiceConfig?: AgentVoiceConfigDto,
  behaviorConfig?: AgentBehaviorConfigDto,
  dynamicVariables?: Record<string, string>,
  toolBindings?: string[],
): Promise<AgentVersionDto> {
  return request(`/api/v1/tenants/${encodeURIComponent(tenantId)}/agents/${encodeURIComponent(agentId)}/versions`, {
    method: "POST",
    body: JSON.stringify({
      agentType: "CONVERSATION_FLOW",
      graph,
      voiceId: voiceConfig?.voiceId || null,
      languageCode: voiceConfig?.languageCode || null,
      llmModel: voiceConfig?.llmModel || null,
      ...behaviorConfig,
      dynamicVariables: dynamicVariables ?? null,
      toolBindings: toolBindings ?? [],
    }),
  });
}

export function createSinglePromptVersion(
  tenantId: string,
  agentId: string,
  promptText: string,
  voiceConfig?: AgentVoiceConfigDto,
  behaviorConfig?: AgentBehaviorConfigDto,
  dynamicVariables?: Record<string, string>,
  toolBindings?: string[],
): Promise<AgentVersionDto> {
  return request(`/api/v1/tenants/${encodeURIComponent(tenantId)}/agents/${encodeURIComponent(agentId)}/versions`, {
    method: "POST",
    body: JSON.stringify({
      agentType: "SINGLE_PROMPT",
      promptText,
      voiceId: voiceConfig?.voiceId || null,
      languageCode: voiceConfig?.languageCode || null,
      llmModel: voiceConfig?.llmModel || null,
      ...behaviorConfig,
      dynamicVariables: dynamicVariables ?? null,
      toolBindings: toolBindings ?? [],
    }),
  });
}

export function listAgentTools(tenantId: string, agentId: string): Promise<AgentToolDto[]> {
  return request(
    `/api/v1/tenants/${encodeURIComponent(tenantId)}/agents/${encodeURIComponent(agentId)}/tools`,
  );
}

export function listTools(tenantId: string): Promise<ToolCatalogDto[]> {
  return request(`/api/v1/tenants/${encodeURIComponent(tenantId)}/tools`);
}

export function createCustomTool(
  tenantId: string,
  tool: CustomToolCreateRequest,
): Promise<ToolCatalogDto> {
  return request(`/api/v1/tenants/${encodeURIComponent(tenantId)}/tools/custom`, {
    method: "POST",
    body: JSON.stringify(tool),
  });
}

/**
 * Overwrites a DRAFT version's own content in place — see AgentVersionService.updateDraft. This
 * is what autosave calls: full-replace, same shape as create, but PUT to the existing versionId
 * instead of minting a new one. A 400 comes back if the version is no longer DRAFT (already
 * promoted out from under the editor), shown via the promoted version's own status.
 */
export function updateDraftVersion(
  tenantId: string,
  agentId: string,
  versionId: string,
  promptText: string | null,
  graph: FlowGraphDto | null,
  voiceConfig?: AgentVoiceConfigDto,
  behaviorConfig?: AgentBehaviorConfigDto,
  dynamicVariables?: Record<string, string>,
  toolBindings?: string[],
  expectedRevision?: number,
): Promise<AgentVersionDto> {
  return request(
    `/api/v1/tenants/${encodeURIComponent(tenantId)}/agents/${encodeURIComponent(agentId)}/versions/${encodeURIComponent(versionId)}`,
    {
      method: "PUT",
      // If-Match makes the server refuse the save (409 + currentRevision) when another window
      // changed the draft since this one loaded it, instead of silently overwriting it.
      headers: expectedRevision === undefined ? undefined : { "If-Match": String(expectedRevision) },
      body: JSON.stringify({
        promptText: promptText ?? null,
        graph: graph ?? null,
        voiceId: voiceConfig?.voiceId || null,
        languageCode: voiceConfig?.languageCode || null,
        llmModel: voiceConfig?.llmModel || null,
        ...behaviorConfig,
        dynamicVariables: dynamicVariables ?? null,
        toolBindings: toolBindings ?? [],
      }),
    },
  );
}

// AgentVersion.promoteTo only ever moves forward (or to ARCHIVED from anywhere non-archived) — see
// AgentVersion's own javadoc. A disallowed transition comes back as a 409 with the domain's own
// message via ApiError, not a special case this client needs to predict client-side.
export function promoteVersion(
  tenantId: string,
  agentId: string,
  versionId: string,
  target: AgentVersionStatus,
  promotedBy: string,
): Promise<AgentVersionDto> {
  return request(
    `/api/v1/tenants/${encodeURIComponent(tenantId)}/agents/${encodeURIComponent(agentId)}/versions/${encodeURIComponent(versionId)}/promote`,
    {
      method: "POST",
      body: JSON.stringify({ target, promotedBy }),
    },
  );
}

export function publishVersion(
  tenantId: string,
  agentId: string,
  versionId: string,
  publishedBy: string,
): Promise<AgentVersionDto> {
  return request(
    `/api/v1/tenants/${encodeURIComponent(tenantId)}/agents/${encodeURIComponent(agentId)}/versions/${encodeURIComponent(versionId)}/publish`,
    {
      method: "POST",
      body: JSON.stringify({ publishedBy }),
    },
  );
}

function vibeGenerationPath(tenantId: string, agentId: string): string {
  return `/api/v1/tenants/${encodeURIComponent(tenantId)}/agents/${encodeURIComponent(agentId)}/vibe/generations`;
}

export function listVibeFlowGenerations(tenantId: string, agentId: string): Promise<VibeFlowGenerationDto[]> {
  return request(vibeGenerationPath(tenantId, agentId));
}

export function generateVibeFlow(
  tenantId: string,
  agentId: string,
  payload: {
    objective: string;
    context?: string | null;
    baseVersionId?: string | null;
    toolBindings?: string[];
    requestedBy?: string | null;
  },
): Promise<VibeFlowGenerationDto> {
  return request(vibeGenerationPath(tenantId, agentId), {
    method: "POST",
    body: JSON.stringify(payload),
  });
}

export function applyVibeFlow(
  tenantId: string,
  agentId: string,
  generationId: string,
  appliedBy?: string | null,
): Promise<VibeFlowApplyDto> {
  return request(`${vibeGenerationPath(tenantId, agentId)}/${encodeURIComponent(generationId)}/apply`, {
    method: "POST",
    body: JSON.stringify({ appliedBy: appliedBy || null }),
  });
}

export function rejectVibeFlow(
  tenantId: string,
  agentId: string,
  generationId: string,
  payload?: { rejectedBy?: string | null; reason?: string | null },
): Promise<VibeFlowGenerationDto> {
  return request(`${vibeGenerationPath(tenantId, agentId)}/${encodeURIComponent(generationId)}/reject`, {
    method: "POST",
    body: JSON.stringify(payload ?? {}),
  });
}

export interface TenantPhoneNumberDto {
  id: number;
  phoneNumber: string;
  series: string;
  provider: string;
  friendlyName: string | null;
  provisionedAt: string;
  agentId: string | null;
}

/**
 * Numbers are provisioned per tenant and carry their own provider — which is why the carrier is a
 * property of the *number*, not something a conversation node could choose: by the time any node
 * runs, the call already arrived over a specific carrier.
 *
 * NumberProvisioningController is @ConditionalOnProperty, so this 404s unless
 * agent.telephony-provisioning.enabled=true. Callers should treat that as "unknown", not an error.
 */
export function listPhoneNumbers(tenantId: string): Promise<TenantPhoneNumberDto[]> {
  return request(`/api/v1/tenants/${encodeURIComponent(tenantId)}/phone-numbers`);
}

// --- In-editor test call: com.holos.agent.FlowTestSessionController ---
// CONVERSATION_FLOW only — a SINGLE_PROMPT version has no execution path outside the live
// realtime-voice pipeline today (see FlowTestSessionService's own javadoc). Not tied to a real
// call: no phone number, no carrier, and nothing here reaches the tenant's Call History.

/** What one test turn actually did on the server; mirrors com.holos.agent.FlowTurnTrace. Slots are
 * named, never valued. `latencyMs` is server-side run time for the node only. */
export interface FlowTurnTraceDto {
  turn: number;
  nodeId: string;
  nodeLabel: string;
  nodeKind: "workflow" | "tool";
  toolName: string | null;
  status: string;
  nextNodeId: string | null;
  flowComplete: boolean;
  latencyMs: number;
  messageOverridden: boolean;
  slotNames: string[];
}

export interface FlowTestTurnResultDto {
  message: string;
  status: string;
  flowComplete: boolean;
  trace: FlowTurnTraceDto | null;
}

export function startFlowTestSession(
  tenantId: string,
  agentId: string,
  versionId: string,
): Promise<{ testSessionId: string }> {
  return request(
    `/api/v1/tenants/${encodeURIComponent(tenantId)}/agents/${encodeURIComponent(agentId)}/versions/${encodeURIComponent(versionId)}/test-sessions`,
    { method: "POST" },
  );
}

export function sendFlowTestTurn(
  tenantId: string,
  testSessionId: string,
  text: string,
): Promise<FlowTestTurnResultDto> {
  return request(
    `/api/v1/tenants/${encodeURIComponent(tenantId)}/test-sessions/${encodeURIComponent(testSessionId)}/turns`,
    { method: "POST", body: JSON.stringify({ text }) },
  );
}

/** Fire-and-forget from the caller's perspective — ending an unknown or already-ended session is a
 * 204 no-op server-side, so a component unmounting mid-request has nothing to catch here. */
export function endFlowTestSession(tenantId: string, testSessionId: string): Promise<void> {
  return request(
    `/api/v1/tenants/${encodeURIComponent(tenantId)}/test-sessions/${encodeURIComponent(testSessionId)}`,
    { method: "DELETE" },
  );
}

// --- Durable simulation and batch testing ---

export interface SimulationPersonaDto {
  personaId: string;
  tenantId: string;
  name: string;
  description: string | null;
  objective: string | null;
  variables: Record<string, string>;
  createdAt: string;
  updatedAt: string;
}

export interface SimulationTurnSpecDto {
  input: string;
  expectedStatus?: string | null;
  mustContain?: string[];
  mustNotContain?: string[];
}

export interface SimulationTestCaseDto {
  testCaseId: string;
  tenantId: string;
  agentId: string;
  name: string;
  description: string | null;
  personaId: string | null;
  turns: SimulationTurnSpecDto[];
  createdAt: string;
  updatedAt: string;
}

export type SimulationRunStatus = "RUNNING" | "COMPLETED" | "FAILED";

export interface SimulationRunDto {
  runId: string;
  tenantId: string;
  agentId: string;
  candidateVersionId: string;
  baselineVersionId: string | null;
  status: SimulationRunStatus;
  totalCases: number;
  passedCases: number;
  failedCases: number;
  failureMessage: string | null;
  startedAt: string;
  completedAt: string | null;
}

export interface SimulationTranscriptLineDto {
  speaker: "customer" | "agent" | "system";
  text: string;
  status: string | null;
  turn: number;
  latencyMs: number;
}

export interface SimulationResultDto {
  resultId: string;
  runId: string;
  testCaseId: string;
  candidateVersionId: string;
  baselineVersionId: string | null;
  passed: boolean;
  baselinePassed: boolean | null;
  regression: boolean;
  expectedStatus: string | null;
  actualStatus: string | null;
  failureReason: string | null;
  transcript: SimulationTranscriptLineDto[];
  baselineTranscript: SimulationTranscriptLineDto[];
  durationMs: number;
  createdAt: string;
}

export interface SimulationRegressionDto {
  runId: string;
  candidateVersionId: string;
  baselineVersionId: string | null;
  regressions: number;
  results: Array<{
    resultId: string;
    testCaseId: string;
    candidatePassed: boolean;
    baselinePassed: boolean | null;
    regression: boolean;
    failureReason: string | null;
  }>;
}

export function listSimulationPersonas(tenantId: string): Promise<SimulationPersonaDto[]> {
  return request(`/api/v1/tenants/${encodeURIComponent(tenantId)}/simulation/personas`);
}

export function createSimulationPersona(
  tenantId: string,
  payload: { name: string; description?: string; objective?: string; variables?: Record<string, string> },
): Promise<SimulationPersonaDto> {
  return request(`/api/v1/tenants/${encodeURIComponent(tenantId)}/simulation/personas`, {
    method: "POST",
    body: JSON.stringify(payload),
  });
}

export function listSimulationTestCases(tenantId: string, agentId: string): Promise<SimulationTestCaseDto[]> {
  return request(
    `/api/v1/tenants/${encodeURIComponent(tenantId)}/simulation/test-cases?agentId=${encodeURIComponent(agentId)}`,
  );
}

export function createSimulationTestCase(
  tenantId: string,
  payload: {
    agentId: string;
    name: string;
    description?: string;
    personaId?: string | null;
    turns: SimulationTurnSpecDto[];
  },
): Promise<SimulationTestCaseDto> {
  return request(`/api/v1/tenants/${encodeURIComponent(tenantId)}/simulation/test-cases`, {
    method: "POST",
    body: JSON.stringify(payload),
  });
}

export function runSimulationBatch(
  tenantId: string,
  payload: { agentId: string; candidateVersionId: string; baselineVersionId?: string | null; testCaseIds: string[] },
): Promise<SimulationRunDto> {
  return request(`/api/v1/tenants/${encodeURIComponent(tenantId)}/simulation/runs`, {
    method: "POST",
    body: JSON.stringify(payload),
  });
}

export function listSimulationRuns(tenantId: string): Promise<SimulationRunDto[]> {
  return request(`/api/v1/tenants/${encodeURIComponent(tenantId)}/simulation/runs`);
}

export function listSimulationResults(tenantId: string, runId: string): Promise<SimulationResultDto[]> {
  return request(
    `/api/v1/tenants/${encodeURIComponent(tenantId)}/simulation/runs/${encodeURIComponent(runId)}/results`,
  );
}

export function getSimulationRegression(tenantId: string, runId: string): Promise<SimulationRegressionDto> {
  return request(
    `/api/v1/tenants/${encodeURIComponent(tenantId)}/simulation/runs/${encodeURIComponent(runId)}/regression`,
  );
}

export type ReviewDecision = "APPROVED" | "CHANGES_REQUESTED";

export interface VersionReviewDto {
  reviewId: string;
  versionId: string;
  reviewer: string;
  decision: ReviewDecision;
  note: string | null;
  createdAt: string;
  /** False when the draft changed after this review was written. */
  appliesToCurrentContent: boolean;
}

export interface ReviewStatusDto {
  required: boolean;
  distinctReviewer: boolean;
  approved: boolean;
  blockedReason: string | null;
  reviews: VersionReviewDto[];
}

export interface ReleaseEventDto {
  versionId: string;
  versionNumber: number | null;
  type: "PROMOTED" | "ROLLED_BACK_TO" | "ROLLED_OFF";
  fromStatus: AgentVersionStatus | null;
  toStatus: AgentVersionStatus | null;
  actor: string;
  note: string | null;
  createdAt: string;
}

export interface RollbackTargetDto {
  versionId: string;
  versionNumber: number;
  lastLiveAt: string;
}

export interface ReleaseHistoryDto {
  events: ReleaseEventDto[];
  rollbackTargets: RollbackTargetDto[];
}

export interface RollbackResultDto {
  restored: AgentVersionDto;
  retiredVersionIds: string[];
}

const versionPath = (tenantId: string, agentId: string, versionId: string) =>
  `/api/v1/tenants/${encodeURIComponent(tenantId)}/agents/${encodeURIComponent(agentId)}/versions/${encodeURIComponent(versionId)}`;

export function getVersionReviews(tenantId: string, agentId: string, versionId: string): Promise<ReviewStatusDto> {
  return request(`${versionPath(tenantId, agentId, versionId)}/reviews`);
}

export function submitVersionReview(
  tenantId: string, agentId: string, versionId: string, decision: ReviewDecision, note: string,
): Promise<ReviewStatusDto> {
  return request(`${versionPath(tenantId, agentId, versionId)}/reviews`, {
    method: "POST",
    body: JSON.stringify({ decision, note: note.trim() || null }),
  });
}

export function rollbackVersion(
  tenantId: string, agentId: string, versionId: string, reason: string,
): Promise<RollbackResultDto> {
  return request(`${versionPath(tenantId, agentId, versionId)}/rollback`, {
    method: "POST",
    body: JSON.stringify({ reason }),
  });
}

export function getReleaseHistory(tenantId: string, agentId: string): Promise<ReleaseHistoryDto> {
  return request(`/api/v1/tenants/${encodeURIComponent(tenantId)}/agents/${encodeURIComponent(agentId)}/release-history`);
}

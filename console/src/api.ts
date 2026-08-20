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

export interface FlowNodeDto {
  id: string;
  phase: WorkflowPhase;
  workflowKey: string;
  /** Canvas position, persisted server-side so a layout survives a save/load round trip. Null on
   * graphs authored before positions existed, or by API rather than by canvas. */
  x?: number | null;
  y?: number | null;
}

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
}

export interface AgentDefinitionDto {
  agentId: string;
  tenantId: string;
  name: string;
  industry: string;
  createdAt: string;
}

export type AgentVersionStatus = "DRAFT" | "STAGING" | "PRODUCTION" | "ARCHIVED";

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
  createdAt: string;
  promotedAt: string | null;
  promotedBy: string | null;
}

export interface AgentVoiceConfigDto {
  voiceId?: string | null;
  languageCode?: string | null;
  llmModel?: string | null;
}

export class ApiError extends Error {
  constructor(message: string) {
    super(message);
  }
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
    throw new ApiError(problem?.detail ?? `Request failed with status ${response.status}`);
  }
  if (response.status === 204) {
    return undefined as T;
  }
  return (await response.json()) as T;
}

export function listAgents(tenantId: string): Promise<AgentDefinitionDto[]> {
  return request(`/api/v1/tenants/${encodeURIComponent(tenantId)}/agents`);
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
): Promise<AgentVersionDto> {
  return request(`/api/v1/tenants/${encodeURIComponent(tenantId)}/agents/${encodeURIComponent(agentId)}/versions`, {
    method: "POST",
    body: JSON.stringify({
      agentType: "CONVERSATION_FLOW",
      graph,
      voiceId: voiceConfig?.voiceId || null,
      languageCode: voiceConfig?.languageCode || null,
      llmModel: voiceConfig?.llmModel || null,
    }),
  });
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

export interface FlowTestTurnResultDto {
  message: string;
  status: string;
  flowComplete: boolean;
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

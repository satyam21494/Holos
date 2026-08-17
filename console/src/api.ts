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
}

export interface FlowEdgeDto {
  from: string;
  to: string;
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

export interface AgentVersionDto {
  versionId: string;
  agentId: string;
  versionNumber: number;
  status: "DRAFT" | "STAGING" | "PRODUCTION" | "ARCHIVED";
  agentType: "SINGLE_PROMPT" | "CONVERSATION_FLOW";
  promptText: string | null;
  graph: FlowGraphDto | null;
  createdAt: string;
  promotedAt: string | null;
  promotedBy: string | null;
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
): Promise<AgentVersionDto> {
  return request(`/api/v1/tenants/${encodeURIComponent(tenantId)}/agents/${encodeURIComponent(agentId)}/versions`, {
    method: "POST",
    body: JSON.stringify({ agentType: "CONVERSATION_FLOW", graph }),
  });
}

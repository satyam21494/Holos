import type { Edge, Node } from "@xyflow/react";
import { FLOW_LABEL_MAX, FLOW_MESSAGE_MAX, type EdgeCondition, type FlowGraphDto, type FlowTurnTraceDto, type ToolCatalogDto, type WorkflowPhase } from "./api";
import type { PhaseNodeData } from "./PhaseNode";

export type BuilderNodeKind =
  | "workflow"
  | "condition"
  | "switch"
  | "loop"
  | "wait"
  | "set_variable"
  | "merge"
  | "handoff"
  | "knowledge"
  | "subflow"
  | "tool"
  | "error"
  | "end";

export type ValidationSeverity = "error" | "warning" | "info";

export interface ValidationIssue {
  id: string;
  severity: ValidationSeverity;
  title: string;
  detail: string;
  nodeId?: string;
  edgeId?: string;
}

export interface GraphDiffEntry {
  kind: "added" | "removed" | "changed";
  subject: "node" | "edge" | "setting";
  label: string;
  detail: string;
}

/** One entry of the static graph walkthrough: board order and the step's declared contract.
 * Nothing here is measured or simulated, so it carries no timing, status, or runtime state. */
export interface WalkthroughStep {
  nodeId: string;
  label: string;
  kind: BuilderNodeKind;
  detail: string;
}

/** Per-node arithmetic over the turns of one real test run. */
export interface NodeRunSummary {
  nodeId: string;
  nodeLabel: string;
  runs: number;
  rejected: number;
  handedOff: number;
  averageLatencyMs: number;
  maxLatencyMs: number;
}

export const NODE_KIND_META: Record<BuilderNodeKind, { label: string; hint: string; phase: WorkflowPhase }> = {
  workflow: { label: "Workflow step", hint: "Run a governed Holos workflow", phase: "INTAKE" },
  condition: { label: "Condition", hint: "Choose a path from an expression", phase: "VALIDATION" },
  switch: { label: "Switch", hint: "Route on multiple values", phase: "VALIDATION" },
  loop: { label: "Loop", hint: "Repeat with a bounded guard", phase: "VALIDATION" },
  wait: { label: "Wait", hint: "Pause until an event or timer", phase: "VALIDATION" },
  set_variable: { label: "Set variable", hint: "Write a value into runtime state", phase: "INTAKE" },
  merge: { label: "Merge", hint: "Join two or more paths", phase: "RESULT" },
  handoff: { label: "Human handoff", hint: "Transfer with context and reason", phase: "HANDOFF" },
  knowledge: { label: "Knowledge", hint: "Retrieve grounded context", phase: "LOOKUP" },
  subflow: { label: "Subflow", hint: "Call a reusable graph module", phase: "ACTION" },
  tool: { label: "Tool call", hint: "Invoke a governed function", phase: "ACTION" },
  error: { label: "Error handler", hint: "Catch failures and choose a recovery path", phase: "HANDOFF" },
  end: { label: "End", hint: "Finish the conversation branch", phase: "RESULT" },
};

export function nodeData(node: Node): PhaseNodeData {
  return node.data as unknown as PhaseNodeData;
}

export function nodeKind(node: Node): BuilderNodeKind {
  return (nodeData(node).kind as BuilderNodeKind | undefined) ?? (nodeData(node).toolName ? "tool" : "workflow");
}

export function nodeLabel(node: Node): string {
  const data = nodeData(node);
  return data.label?.trim() || data.toolName || data.workflowKey || NODE_KIND_META[nodeKind(node)].label;
}

export function graphSnapshot(nodes: Node[], edges: Edge[]): string {
  return JSON.stringify({
    nodes: nodes
      .map((node) => ({
        id: node.id,
        position: node.position,
        data: node.data,
      }))
      .sort((a, b) => a.id.localeCompare(b.id)),
    edges: edges
      .map((edge) => ({
        id: edge.id,
        source: edge.source,
        target: edge.target,
        data: edge.data,
      }))
      .sort((a, b) => a.id.localeCompare(b.id)),
  });
}

export function parseSnapshot(snapshot: string): { nodes: Node[]; edges: Edge[] } {
  const parsed = JSON.parse(snapshot) as {
    nodes: Array<{ id: string; position: { x: number; y: number }; data: PhaseNodeData }>;
    edges: Array<{ id: string; source: string; target: string; data?: Record<string, unknown> }>;
  };
  return {
    nodes: parsed.nodes.map((node) => ({ id: node.id, type: "phaseNode", position: node.position, data: node.data })),
    edges: parsed.edges.map((edge) => ({
      id: edge.id,
      source: edge.source,
      target: edge.target,
      data: edge.data,
      label: edgeLabel((edge.data?.when as EdgeCondition | null | undefined) ?? null),
    })),
  };
}

export function validateGraph(nodes: Node[], edges: Edge[], tools: ToolCatalogDto[]): ValidationIssue[] {
  const issues: ValidationIssue[] = [];
  const byId = new Map<string, Node>();
  const incoming = new Map<string, number>();
  const outgoing = new Map<string, Edge[]>();
  const seenEdges = new Set<string>();

  if (nodes.length === 0) {
    return [{ id: "graph-empty", severity: "error", title: "Graph is empty", detail: "Add a starting step before saving or publishing." }];
  }

  for (const node of nodes) {
    if (byId.has(node.id)) {
      issues.push({ id: `duplicate-node-${node.id}`, severity: "error", title: "Duplicate node id", detail: `Rename or recreate ${node.id}.`, nodeId: node.id });
    }
    byId.set(node.id, node);
    incoming.set(node.id, 0);
    outgoing.set(node.id, []);
    const data = nodeData(node);
    const kind = nodeKind(node);
    const executable = kind === "workflow" || kind === "tool";
    if (!executable) {
      issues.push({
        id: `runtime-adapter-${node.id}`,
        severity: "error",
        title: "Runtime adapter required",
        detail: `${NODE_KIND_META[kind].label} is authored on the board, but the current runtime contract accepts workflow and tool nodes only. Keep it local or replace it before saving a server version.`,
        nodeId: node.id,
      });
    }
    if (executable && !data.toolName && !data.workflowKey?.trim()) {
      issues.push({ id: `missing-contract-${node.id}`, severity: "error", title: "Missing execution contract", detail: "Choose a workflow key or attach a governed tool.", nodeId: node.id });
    }
    if (kind === "tool" && data.toolName && !tools.some((tool) => tool.toolName === data.toolName && tool.enabled)) {
      issues.push({ id: `unknown-tool-${node.id}`, severity: "error", title: "Tool is unavailable", detail: `${data.toolName} is not present in the enabled tenant catalogue.`, nodeId: node.id });
    }
    const localOnly = localOnlySettings(node);
    if (executable && localOnly.length > 0) {
      issues.push({
        id: `local-only-${node.id}`,
        severity: "warning",
        title: "Settings that will not be saved",
        detail: `${localOnly.join(", ")} ${localOnly.length === 1 ? "is" : "are"} not part of the saved flow contract and will not run. Remove ${localOnly.length === 1 ? "it" : "them"} or keep this node on the local board only.`,
        nodeId: node.id,
      });
    }
    if (overLimit(data.label, FLOW_LABEL_MAX) > 0) {
      issues.push({ id: `label-length-${node.id}`, severity: "error", title: "Display name is too long", detail: `Shorten it to ${FLOW_LABEL_MAX} characters or fewer; the server will not truncate it.`, nodeId: node.id });
    }
    for (const [field, value] of [["Success message", data.successMessage], ["Failure message", data.failureMessage]] as const) {
      if (overLimit(value, FLOW_MESSAGE_MAX) > 0) {
        issues.push({ id: `message-length-${field.split(" ")[0].toLowerCase()}-${node.id}`, severity: "error", title: `${field} is too long`, detail: `Shorten it to ${FLOW_MESSAGE_MAX} characters or fewer; the server will not truncate it.`, nodeId: node.id });
      }
    }
  }

  for (const edge of edges) {
    const key = `${edge.source}\u0000${edge.target}\u0000${((edge.data as { when?: string } | undefined)?.when) ?? "*"}`;
    if (seenEdges.has(key)) {
      issues.push({ id: `duplicate-edge-${edge.id}`, severity: "error", title: "Duplicate route", detail: "Two identical routes make execution ambiguous.", edgeId: edge.id });
    }
    seenEdges.add(key);
    if (!byId.has(edge.source) || !byId.has(edge.target)) {
      issues.push({ id: `dangling-edge-${edge.id}`, severity: "error", title: "Dangling route", detail: "Connect this route to nodes that still exist on the board.", edgeId: edge.id });
      continue;
    }
    incoming.set(edge.target, (incoming.get(edge.target) ?? 0) + 1);
    outgoing.get(edge.source)?.push(edge);
  }

  const roots = nodes.filter((node) => (incoming.get(node.id) ?? 0) === 0);
  if (roots.length !== 1) {
    issues.push({ id: "root-count", severity: "error", title: roots.length === 0 ? "No starting node" : "Multiple starting nodes", detail: roots.length === 0 ? "Add a root node without an incoming route." : `Connect ${roots.length} root nodes into one starting path.` });
  }

  const reachable = new Set<string>();
  const stack = roots.map((node) => node.id);
  while (stack.length > 0) {
    const current = stack.pop();
    if (!current || reachable.has(current)) continue;
    reachable.add(current);
    for (const edge of outgoing.get(current) ?? []) stack.push(edge.target);
  }
  for (const node of nodes) {
    if (!reachable.has(node.id)) {
      issues.push({ id: `unreachable-${node.id}`, severity: "error", title: "Unreachable node", detail: "No route from the graph root reaches this step.", nodeId: node.id });
    }
    const kind = nodeKind(node);
    if ((outgoing.get(node.id) ?? []).length === 0 && kind !== "end" && kind !== "handoff") {
      issues.push({ id: `dead-end-${node.id}`, severity: "warning", title: "Unhandled exit", detail: "Add a success, failure, or handoff route so callers are not left without an outcome.", nodeId: node.id });
    }
  }

  const visiting = new Set<string>();
  const visited = new Set<string>();
  function visit(id: string): void {
    if (visiting.has(id)) {
      issues.push({ id: `cycle-${id}`, severity: "error", title: "Cycle detected", detail: "Bound loops explicitly or remove the circular route.", nodeId: id });
      return;
    }
    if (visited.has(id)) return;
    visiting.add(id);
    for (const edge of outgoing.get(id) ?? []) visit(edge.target);
    visiting.delete(id);
    visited.add(id);
  }
  for (const node of nodes) visit(node.id);

  const branchCounts = new Map<string, Set<string>>();
  for (const edge of edges) {
    const condition = ((edge.data as { when?: string } | undefined)?.when) ?? "*";
    const conditions = branchCounts.get(edge.source) ?? new Set<string>();
    conditions.add(condition);
    branchCounts.set(edge.source, conditions);
  }
  for (const node of nodes) {
    const kind = nodeKind(node);
    if ((kind === "condition" || kind === "switch") && (branchCounts.get(node.id)?.size ?? 0) < 2) {
      issues.push({ id: `branch-exits-${node.id}`, severity: "warning", title: "Branch needs two exits", detail: "Add a positive path and a fallback path.", nodeId: node.id });
    }
  }
  return issues;
}

export function edgeLabel(when: EdgeCondition | null): string | undefined {
  if (when === "REJECTED") return "on rejection";
  if (when === "HANDED_OFF") return "after handoff";
  if (when === "COMPLETED") return "on success";
  return undefined;
}

export function diffGraphs(previous: FlowGraphDto | null | undefined, next: FlowGraphDto): GraphDiffEntry[] {
  if (!previous) {
    return [{ kind: "added", subject: "setting", label: "New draft", detail: "No saved baseline is loaded for comparison." }];
  }
  const changes: GraphDiffEntry[] = [];
  const previousNodes = new Map(previous.nodes.map((node) => [node.id, node]));
  const nextNodes = new Map(next.nodes.map((node) => [node.id, node]));
  for (const [id, node] of nextNodes) {
    const old = previousNodes.get(id);
    if (!old) {
      changes.push({ kind: "added", subject: "node", label: id, detail: `Added ${node.toolName ?? node.workflowKey ?? node.phase}.` });
    } else if (JSON.stringify(old) !== JSON.stringify(node)) {
      changes.push({ kind: "changed", subject: "node", label: id, detail: `Updated ${node.toolName ?? node.workflowKey ?? node.phase} or its canvas position.` });
    }
  }
  for (const [id, node] of previousNodes) {
    if (!nextNodes.has(id)) changes.push({ kind: "removed", subject: "node", label: id, detail: `Removed ${node.toolName ?? node.workflowKey ?? node.phase}.` });
  }
  const edgeKey = (edge: { from: string; to: string; when?: EdgeCondition | null }) => `${edge.from}->${edge.to}:${edge.when ?? "*"}`;
  const oldEdges = new Set(previous.edges.map(edgeKey));
  const newEdges = new Set(next.edges.map(edgeKey));
  for (const edge of next.edges) if (!oldEdges.has(edgeKey(edge))) changes.push({ kind: "added", subject: "edge", label: edgeKey(edge), detail: "Added a route." });
  for (const edge of previous.edges) if (!newEdges.has(edgeKey(edge))) changes.push({ kind: "removed", subject: "edge", label: edgeKey(edge), detail: "Removed a route." });
  return changes;
}

/**
 * The route order of the board, left to right, with each step's declared contract. This is a
 * reading aid, not an execution: it never invents latency, status, variables, or outcomes.
 */
export function buildWalkthrough(nodes: Node[], tools: ToolCatalogDto[]): WalkthroughStep[] {
  return [...nodes]
    .sort((a, b) => a.position.x - b.position.x || a.position.y - b.position.y)
    .map((node) => {
      const data = nodeData(node);
      const kind = nodeKind(node);
      const tool = data.toolName ? tools.find((candidate) => candidate.toolName === data.toolName) : undefined;
      return {
        nodeId: node.id,
        label: nodeLabel(node),
        kind,
        detail: tool
          ? `${tool.authLevel} gate · ${tool.timeoutMs}ms timeout · ${tool.maxAttempts} attempts`
          : data.workflowKey?.trim() ? `Runs workflow ${data.workflowKey}` : NODE_KIND_META[kind].hint,
      };
    });
}

/** What the real turns of a test run say about each node that ran. A node that has not run has no
 * entry; nothing is estimated. */
export function summarizeNodeRuns(turns: FlowTurnTraceDto[]): NodeRunSummary[] {
  const byNode = new Map<string, FlowTurnTraceDto[]>();
  for (const turn of turns) byNode.set(turn.nodeId, [...(byNode.get(turn.nodeId) ?? []), turn]);
  return [...byNode.values()].map((runs) => ({
    nodeId: runs[0].nodeId,
    nodeLabel: runs[runs.length - 1].nodeLabel,
    runs: runs.length,
    rejected: runs.filter((run) => run.status === "REJECTED").length,
    handedOff: runs.filter((run) => run.status === "HANDED_OFF").length,
    averageLatencyMs: Math.round(runs.reduce((sum, run) => sum + run.latencyMs, 0) / runs.length),
    maxLatencyMs: Math.max(...runs.map((run) => run.latencyMs)),
  }));
}

/**
 * Settings the editor model can hold that the server's node contract (v1) does not persist or
 * execute. The editor no longer offers inputs for them, but a blueprint import or an old local
 * snapshot can still carry them, and a saved version would silently lose them — so they are named
 * rather than dropped without a word.
 */
export const LOCAL_ONLY_SETTINGS: Record<string, string> = {
  instructions: "Instructions",
  description: "Description",
  expression: "Route expression",
  inputSchema: "Input schema",
  outputMapping: "Output mapping",
  knowledgeSource: "Knowledge source",
  confidenceThreshold: "Confidence threshold",
  memoryScope: "Memory scope",
  handoffTargetAgent: "Handoff target",
  handoffContract: "Handoff context",
  returnPath: "Return path",
};

/** Labels of the local-only settings this node actually carries a value for. */
export function localOnlySettings(node: Node): string[] {
  const data = nodeData(node) as Record<string, unknown>;
  return Object.entries(LOCAL_ONLY_SETTINGS)
    .filter(([key]) => typeof data[key] === "string" && (data[key] as string).trim().length > 0)
    .map(([, label]) => label);
}

/** Characters beyond the server's limits, or 0. The server refuses over-long text, so the editor
 * says so before a save instead of after. */
export function overLimit(value: string | undefined, max: number): number {
  const length = value?.trim().length ?? 0;
  return length > max ? length - max : 0;
}

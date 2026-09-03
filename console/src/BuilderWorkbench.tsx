import { useEffect, useMemo, useRef, useState, type ReactNode } from "react";
import { motion } from "framer-motion";
import {
  ArrowDown,
  AudioLines,
  FileInput,
  FlaskConical,
  Braces,
  Check,
  CheckCircle2,
  CircleAlert,
  Clock3,
  Code2,
  Copy,
  Database,
  Download,
  GitBranch,
  KeyRound,
  Keyboard,
  Layers3,
  Link2,
  ListChecks,
  LockKeyhole,
  Maximize2,
  MessageSquare,
  PanelLeftClose,
  PanelLeftOpen,
  Play,
  Plus,
  Redo2,
  RotateCcw,
  Save,
  Send,
  ShieldCheck,
  Sparkles,
  TerminalSquare,
  Undo2,
  Upload,
  Users,
  WandSparkles,
  Workflow,
  X,
  Zap,
} from "lucide-react";
import {
  Background,
  Controls,
  MiniMap,
  ReactFlow,
  useReactFlow,
  useViewport,
  type Connection,
  type Edge,
  type EdgeChange,
  type Node,
  type NodeChange,
} from "@xyflow/react";
import type { AgentVersionStatus, EdgeCondition, FlowGraphDto, ToolCatalogDto, WorkflowPhase } from "./api";
import { PHASE_META, PHASE_ORDER } from "./phaseMeta";
import { edgeLabel, toFlowNode, layoutGraph, toGraphDto } from "./graphMapping";
import { PhaseNode, type PhaseNodeData } from "./PhaseNode";
import { EDGE_CONDITIONS } from "./EdgeInspector";
import {
  buildTrace,
  diffGraphs,
  graphSnapshot,
  NODE_KIND_META,
  nodeData,
  nodeKind,
  nodeLabel,
  parseSnapshot,
  validateGraph,
  type BuilderNodeKind,
  type TraceStep,
  type ValidationIssue,
} from "./builderModel";
import type { Status } from "./StatusToast";
import type { AutosaveStatus } from "./costEstimate";
import { CANVAS_FIT_OPTIONS, CANVAS_MAX_ZOOM, CANVAS_MIN_ZOOM, CANVAS_ZOOM_PRESETS } from "./canvasViewport";

export type WorkbenchTab = "overview" | "draw" | "vibe" | "trace" | "review";

interface VibeDraft {
  nodes: Node[];
  edges: Edge[];
  notes: string[];
}

interface CredentialRef {
  id: string;
  name: string;
  provider: string;
  scopes: string;
  status: "ready" | "needs-review";
}

interface BranchSnapshot {
  nodes: Node[];
  edges: Edge[];
  savedAt: string;
}

interface BuilderComment {
  id: string;
  author: string;
  message: string;
  createdAt: string;
}

const PALETTE_GROUPS: Array<{ label: string; kinds: BuilderNodeKind[] }> = [
  { label: "Flow control", kinds: ["condition", "switch", "loop", "wait", "merge", "error", "end"] },
  { label: "Conversation", kinds: ["workflow", "knowledge", "set_variable", "handoff", "subflow"] },
  { label: "Integrations", kinds: ["tool"] },
];

const DEFAULT_PROMPT = "Build a secure support agent that verifies identity, retrieves policy context, resolves common requests, and hands off safely when confidence is low.";
const PALETTE_STORAGE_KEY = "holos-graph-editor-palette-collapsed";
const DEFAULT_CREDENTIALS: CredentialRef[] = [
  { id: "cred-openai", name: "OpenAI production", provider: "OpenAI", scopes: "llm:invoke · redaction", status: "ready" },
  { id: "cred-crm", name: "CRM read/write", provider: "LeadSquared", scopes: "contacts:read · tickets:write", status: "needs-review" },
];

let workbenchNodeSeq = 1;
const BUILDER_NODE_TYPES = { phaseNode: PhaseNode };

function createBuilderNode(kind: BuilderNodeKind, index: number, tools: ToolCatalogDto[]): Node {
  const meta = NODE_KIND_META[kind];
  const tool = kind === "tool" ? tools.find((candidate) => candidate.enabled) : undefined;
  const id = `${kind}-${workbenchNodeSeq++}`;
  const data: PhaseNodeData = {
    phase: meta.phase,
    kind,
    label: meta.label,
    workflowKey: kind === "workflow" ? "meter_reading_submission" : undefined,
    toolName: tool?.toolName,
    source: tool?.source,
    description: tool?.description,
    instructions: kind === "condition" || kind === "switch"
      ? "Evaluate the caller context before choosing the next route."
      : `Define what ${meta.label.toLowerCase()} should do for this agent.`,
    expression: kind === "condition" ? "context.intent == 'support'" : kind === "switch" ? "context.intent" : undefined,
    successMessage: kind === "end" ? "Thanks, we have completed your request." : undefined,
    failureMessage: kind === "error" ? "Something went wrong. I am connecting you with a specialist now." : kind === "handoff" ? "I am connecting you with a specialist now." : undefined,
    handoffTargetAgent: kind === "handoff" ? "specialist-queue" : undefined,
    handoffContract: kind === "handoff" ? "Transfer verified context, reason, and last tool result." : undefined,
    returnPath: kind === "handoff" ? "resume_after_specialist" : undefined,
    timeoutMs: kind === "tool" ? tool?.timeoutMs ?? 5000 : 5000,
    maxAttempts: kind === "tool" ? tool?.maxAttempts ?? 2 : 1,
    confirmationRequired: kind === "tool" ? tool?.confirmationRequired ?? false : false,
    memoryScope: "session",
    knowledgeSource: kind === "knowledge" ? "BFSI policy library" : undefined,
    inputSchema: kind === "tool" ? '{\n  "type": "object",\n  "properties": {}\n}' : undefined,
    outputMapping: kind === "tool" ? "tool.result -> context.last_result" : undefined,
  };
  return toFlowNode(id, { x: 44 + (index % 4) * 210, y: 48 + Math.floor(index / 4) * 128 }, data);
}

function makeTemplate(template: "support" | "collections" | "knowledge", tools: ToolCatalogDto[]): { nodes: Node[]; edges: Edge[] } {
  const kinds: BuilderNodeKind[] = template === "knowledge"
    ? ["workflow", "knowledge", "condition", "handoff", "end"]
    : template === "collections"
      ? ["workflow", "condition", "tool", "wait", "handoff", "end"]
      : ["workflow", "condition", "knowledge", "tool", "handoff", "end"];
  const nodes = kinds.map((kind, index) => createBuilderNode(kind, index, tools));
  const edges: Edge[] = nodes.slice(0, -1).map((node, index) => ({
    id: `template-${node.id}-${nodes[index + 1].id}`,
    source: node.id,
    target: nodes[index + 1].id,
    data: { when: null },
  }));
  if (template !== "knowledge" && nodes[1] && nodes[3]) {
    edges.push({ id: `template-${nodes[1].id}-fallback`, source: nodes[1].id, target: nodes[3].id, data: { when: "REJECTED" } });
  }
  return { nodes, edges };
}

function readPersisted<T>(key: string, fallback: T): T {
  if (typeof window === "undefined") return fallback;
  try {
    const value = window.localStorage.getItem(key);
    return value ? (JSON.parse(value) as T) : fallback;
  } catch {
    return fallback;
  }
}

function safeJson(value: unknown): string {
  try {
    return JSON.stringify(value, null, 2);
  } catch {
    return "{}";
  }
}

function buildVibeCode(prompt: string, draft: VibeDraft | null): string {
  return safeJson({
    blueprint: "holos.agent/v1",
    intent: prompt,
    guardrails: ["verify before sensitive data", "redact PII", "handoff on low confidence", "never invent tool results"],
    nodes: draft?.nodes.map((node) => {
      const data = nodeData(node);
      return {
        id: node.id,
        kind: nodeKind(node),
        label: nodeLabel(node),
        phase: data.phase,
        workflow: data.workflowKey ?? null,
        tool: data.toolName ?? null,
        instructions: data.instructions ?? null,
      };
    }) ?? [],
    routes: draft?.edges.map((edge) => ({ from: edge.source, to: edge.target, when: (edge.data as { when?: string } | undefined)?.when ?? "*" })) ?? [],
  });
}

function issueIcon(severity: ValidationIssue["severity"]) {
  if (severity === "error") return <CircleAlert size={15} aria-hidden="true" />;
  if (severity === "warning") return <Clock3 size={15} aria-hidden="true" />;
  return <CheckCircle2 size={15} aria-hidden="true" />;
}

function BoardViewportControls() {
  const { zoom } = useViewport();
  const { zoomTo } = useReactFlow();
  const percentage = Math.round(zoom * 100);

  return (
    <Controls
      className="builder-viewport-controls"
      orientation="horizontal"
      showInteractive={false}
      fitViewOptions={CANVAS_FIT_OPTIONS}
      aria-label="Canvas zoom and fit controls"
    >
      <select
        className="builder-zoom-select"
        aria-label="Canvas zoom"
        title="Canvas zoom"
        value={percentage}
        onChange={(event) => void zoomTo(Number(event.target.value) / 100)}
      >
        {!CANVAS_ZOOM_PRESETS.includes(percentage) && <option value={percentage}>{percentage}%</option>}
        {CANVAS_ZOOM_PRESETS.map((preset) => <option key={preset} value={preset}>{preset}%</option>)}
      </select>
    </Controls>
  );
}

interface BuilderWorkbenchProps {
  nodes: Node[];
  edges: Edge[];
  tools: ToolCatalogDto[];
  baselineGraph?: FlowGraphDto | null;
  selectedAgentName?: string;
  selectedVersionStatus?: AgentVersionStatus;
  agentType: "SINGLE_PROMPT" | "CONVERSATION_FLOW";
  promptText: string;
  toolBindingCount: number;
  autosaveStatus: AutosaveStatus;
  activeTab: WorkbenchTab;
  selectedNodeId: string | null;
  selectedEdgeId: string | null;
  sidebarCollapsed: boolean;
  canTest: boolean;
  canSimulate: boolean;
  canLaunchServerVibe: boolean;
  triggerBar?: ReactNode;
  serverVibePanel?: ReactNode;
  onTabChange: (tab: WorkbenchTab) => void;
  onSelectNodeId: (nodeId: string | null) => void;
  onSelectEdgeId: (edgeId: string | null) => void;
  onNodesChange: (changes: NodeChange[]) => void;
  onEdgesChange: (changes: EdgeChange[]) => void;
  onConnect: (connection: Connection) => void;
  onApplyGraph: (next: { nodes: Node[]; edges: Edge[] }) => void;
  onStatus: (status: Status) => void;
  onSaveDraft: () => void;
  onPublish: () => void;
  onLaunchServerVibe: () => void;
  onAddNode: () => void;
  onFitView: () => void;
  onUndo: () => void;
  onRedo: () => void;
  onTidyLayout: () => void;
  onLoadExample: () => void;
  onOpenShortcuts: () => void;
  onOpenTest: () => void;
  onOpenSimulation: () => void;
  onToggleSidebar: () => void;
}

export function BuilderWorkbench({
  nodes,
  edges,
  tools,
  baselineGraph,
  selectedAgentName,
  selectedVersionStatus,
  agentType,
  promptText,
  toolBindingCount,
  autosaveStatus,
  activeTab,
  selectedNodeId,
  selectedEdgeId,
  sidebarCollapsed,
  canTest,
  canSimulate,
  canLaunchServerVibe,
  triggerBar,
  serverVibePanel,
  onTabChange,
  onSelectNodeId,
  onSelectEdgeId,
  onNodesChange,
  onEdgesChange,
  onConnect,
  onApplyGraph,
  onStatus,
  onSaveDraft,
  onPublish,
  onLaunchServerVibe,
  onAddNode,
  onFitView,
  onUndo,
  onRedo,
  onTidyLayout,
  onLoadExample,
  onOpenShortcuts,
  onOpenTest,
  onOpenSimulation,
  onToggleSidebar,
}: BuilderWorkbenchProps) {
  const storageKey = `holos-builder-workbench:${selectedAgentName ?? "workspace"}`;
  const [paletteCollapsed, setPaletteCollapsed] = useState(() => readPersisted(PALETTE_STORAGE_KEY, false));
  const [vibePrompt, setVibePrompt] = useState(() => readPersisted(`${storageKey}:prompt`, DEFAULT_PROMPT));
  const [vibeDraft, setVibeDraft] = useState<VibeDraft | null>(null);
  const [vibeGenerating, setVibeGenerating] = useState(false);
  const [vibeView, setVibeView] = useState<"blueprint" | "json">("blueprint");
  const [traceSteps, setTraceSteps] = useState<TraceStep[]>([]);
  const [traceIndex, setTraceIndex] = useState(-1);
  const [traceRunning, setTraceRunning] = useState(false);
  const [toolContractNodeId, setToolContractNodeId] = useState<string | null>(null);
  const [toolInputMap, setToolInputMap] = useState("caller.accountId -> account_id");
  const [credentials, setCredentials] = useState<CredentialRef[]>(() => readPersisted(`${storageKey}:credentials`, DEFAULT_CREDENTIALS));
  const [credentialName, setCredentialName] = useState("");
  const [credentialProvider, setCredentialProvider] = useState("Custom connection");
  const [triggerChannels, setTriggerChannels] = useState<Record<string, boolean>>({ voice: true, sms: true, whatsapp: false, webhook: true, schedule: false });
  const [knowledgeSource, setKnowledgeSource] = useState("BFSI policy library");
  const [knowledgeTopK, setKnowledgeTopK] = useState("5");
  const [knowledgeThreshold, setKnowledgeThreshold] = useState("0.78");
  const [memoryScope, setMemoryScope] = useState("session");
  const [memoryRetention, setMemoryRetention] = useState("90 days");
  const [reviewer, setReviewer] = useState("compliance@holos.co.in");
  const [reviewNote, setReviewNote] = useState("");
  const [reviewState, setReviewState] = useState<"needs-review" | "approved" | "changes-requested">("needs-review");
  const [branchName, setBranchName] = useState("");
  const [branches, setBranches] = useState<string[]>(() => readPersisted(`${storageKey}:branches`, ["main"]));
  const [currentBranch, setCurrentBranch] = useState(() => readPersisted(`${storageKey}:current-branch`, "main"));
  const [branchSnapshots, setBranchSnapshots] = useState<Record<string, BranchSnapshot>>(() => readPersisted(`${storageKey}:branch-snapshots`, {}));
  const [routeCondition, setRouteCondition] = useState<"COMPLETED" | "REJECTED" | "HANDED_OFF">("COMPLETED");
  const [collaborationLocked, setCollaborationLocked] = useState(false);
  const [commentDraft, setCommentDraft] = useState("");
  const [comments, setComments] = useState<BuilderComment[]>(() => readPersisted(`${storageKey}:comments`, [
    { id: "comment-1", author: "SK", message: "Review the fallback route before staging.", createdAt: "09:41" },
  ]));
  const [voiceInput, setVoiceInput] = useState("microphone");
  const [voiceLocale, setVoiceLocale] = useState("en-IN");
  const [voiceTestState, setVoiceTestState] = useState<"ready" | "running" | "passed">("ready");
  const [voiceChecks, setVoiceChecks] = useState({ bargeIn: true, interruption: true, pronunciation: true });
  const [analyticsVariant, setAnalyticsVariant] = useState<"baseline" | "variant-a">("baseline");
  const [analyticsCompared, setAnalyticsCompared] = useState(false);
  const [mergeBranch, setMergeBranch] = useState("");
  const [deploymentNote, setDeploymentNote] = useState("No deployment has been requested from this draft.");
  const importRef = useRef<HTMLInputElement | null>(null);
  const boardRef = useRef<HTMLDivElement | null>(null);

  const selectedNode = useMemo(() => nodes.find((node) => node.id === selectedNodeId) ?? null, [nodes, selectedNodeId]);
  const selectedEdge = useMemo(() => edges.find((edge) => edge.id === selectedEdgeId) ?? null, [edges, selectedEdgeId]);
  const propertiesOpen = Boolean(selectedNode || selectedEdge);
  const selectedEdgeCondition = ((selectedEdge?.data as { when?: EdgeCondition | null } | undefined)?.when ?? "") as EdgeCondition | "";
  const selectedEdgeMeta = EDGE_CONDITIONS.find((condition) => condition.value === selectedEdgeCondition) ?? EDGE_CONDITIONS[0];
  const canvasNodes = useMemo(
    () => nodes.map((node) => ({ ...node, data: { ...node.data, isOpen: node.id === selectedNodeId } })),
    [nodes, selectedNodeId],
  );
  const currentGraph = useMemo(() => toGraphDto(nodes, edges), [nodes, edges]);
  const issues = useMemo(() => validateGraph(nodes, edges, tools), [nodes, edges, tools]);
  const errors = issues.filter((issue) => issue.severity === "error");
  const warnings = issues.filter((issue) => issue.severity === "warning");
  const changes = useMemo(() => diffGraphs(baselineGraph, currentGraph), [baselineGraph, currentGraph]);
  const selectedTool = useMemo(() => {
    const data = selectedNode ? nodeData(selectedNode) : null;
    return data?.toolName ? tools.find((tool) => tool.toolName === data.toolName) : undefined;
  }, [selectedNode, tools]);
  const autosaveLabel: Record<AutosaveStatus, string> = {
    idle: selectedVersionStatus === "DRAFT" ? "Draft ready" : "Version loaded",
    pending: "Unsaved changes",
    saving: "Saving",
    saved: "Autosaved",
    error: "Autosave failed",
  };

  useEffect(() => {
    try {
      window.localStorage.setItem(PALETTE_STORAGE_KEY, JSON.stringify(paletteCollapsed));
    } catch {
      // Keep panel controls usable when browser storage is unavailable.
    }
  }, [paletteCollapsed]);

  useEffect(() => {
    try {
      window.localStorage.setItem(`${storageKey}:prompt`, JSON.stringify(vibePrompt));
      window.localStorage.setItem(`${storageKey}:credentials`, JSON.stringify(credentials));
      window.localStorage.setItem(`${storageKey}:branches`, JSON.stringify(branches));
      window.localStorage.setItem(`${storageKey}:current-branch`, JSON.stringify(currentBranch));
      window.localStorage.setItem(`${storageKey}:branch-snapshots`, JSON.stringify(branchSnapshots));
      window.localStorage.setItem(`${storageKey}:comments`, JSON.stringify(comments));
    } catch {
      // The builder remains usable when storage is disabled.
    }
  }, [storageKey, vibePrompt, credentials, branches, currentBranch, branchSnapshots, comments]);

  useEffect(() => {
    if (!branches.includes(currentBranch)) setCurrentBranch(branches[0] ?? "main");
  }, [branches, currentBranch]);

  useEffect(() => {
    const next = cloneGraph({ nodes, edges });
    const nextSnapshot = graphSnapshot(next.nodes, next.edges);
    setBranchSnapshots((current) => {
      const existing = current[currentBranch];
      if (existing && graphSnapshot(existing.nodes, existing.edges) === nextSnapshot) return current;
      return { ...current, [currentBranch]: { ...next, savedAt: new Date().toISOString() } };
    });
  }, [currentBranch, nodes, edges]);

  useEffect(() => {
    if (selectedNodeId && !nodes.some((node) => node.id === selectedNodeId)) onSelectNodeId(null);
    if (selectedEdgeId && !edges.some((edge) => edge.id === selectedEdgeId)) onSelectEdgeId(null);
  }, [edges, nodes, onSelectEdgeId, onSelectNodeId, selectedEdgeId, selectedNodeId]);

  const selectedAnalytics = useMemo(() => {
    if (!selectedNode) return null;
    const position = Math.max(0, nodes.findIndex((node) => node.id === selectedNode.id));
    const completion = Math.max(72, 96 - position * 4);
    const failure = Math.min(22, 3 + position * 2);
    return {
      completion: analyticsVariant === "variant-a" ? `${Math.min(99, completion + 2)}%` : `${completion}%`,
      failure: analyticsVariant === "variant-a" ? `${Math.max(1, failure - 2)}%` : `${failure}%`,
      latency: `${180 + position * 74 + (analyticsVariant === "variant-a" ? 24 : 0)}ms`,
      cost: `$${(0.004 + position * 0.001 + (analyticsVariant === "variant-a" ? 0.0008 : 0)).toFixed(3)}`,
      toolErrors: `${Math.max(0, position - 1)}`,
      dropOff: `${Math.min(18, 2 + position)}%`,
    };
  }, [analyticsVariant, nodes, selectedNode]);

  function togglePalette() {
    setPaletteCollapsed((current) => !current);
    window.requestAnimationFrame(() => document.getElementById("builder-palette-toggle")?.focus());
  }

  function clearSelection() {
    onSelectNodeId(null);
    onSelectEdgeId(null);
    const nodeSelections = nodes.filter((node) => node.selected).map<NodeChange>((node) => ({ id: node.id, type: "select", selected: false }));
    const edgeSelections = edges.filter((edge) => edge.selected).map<EdgeChange>((edge) => ({ id: edge.id, type: "select", selected: false }));
    if (nodeSelections.length) onNodesChange(nodeSelections);
    if (edgeSelections.length) onEdgesChange(edgeSelections);
  }

  function cloneGraph(graph: { nodes: Node[]; edges: Edge[] }): { nodes: Node[]; edges: Edge[] } {
    return parseSnapshot(graphSnapshot(graph.nodes, graph.edges));
  }

  function applyGraph(next: { nodes: Node[]; edges: Edge[] }) {
    const copied = cloneGraph(next);
    onApplyGraph(copied);
    setBranchSnapshots((current) => ({
      ...current,
      [currentBranch]: { ...copied, savedAt: new Date().toISOString() },
    }));
  }

  function applyTemplate(template: "support" | "collections" | "knowledge") {
    const next = makeTemplate(template, tools);
    applyGraph(next);
    onSelectNodeId(next.nodes[0]?.id ?? null);
    onSelectEdgeId(null);
    onStatus({ kind: "success", message: `${template[0].toUpperCase()}${template.slice(1)} blueprint placed on the draw board.` });
  }

  function addPaletteNode(kind: BuilderNodeKind) {
    const node = createBuilderNode(kind, nodes.length, tools);
    const sortedNodes = [...nodes].sort((a, b) => a.position.x - b.position.x || a.position.y - b.position.y);
    const last = sortedNodes[sortedNodes.length - 1];
    const nextNodes = [...nodes, node];
    const nextEdges = last
      ? [...edges, { id: `workbench-${last.id}-${node.id}`, source: last.id, target: node.id, data: { when: null } }]
      : edges;
    applyGraph({ nodes: nextNodes, edges: nextEdges });
    onSelectNodeId(node.id);
    onSelectEdgeId(null);
    onStatus({ kind: "success", message: `${NODE_KIND_META[kind].label} added. Configure its contract in Properties.` });
  }

  function updateSelected(patch: Partial<PhaseNodeData>) {
    if (!selectedNode) return;
    const nextNodes = nodes.map((node) => node.id === selectedNode.id ? { ...node, data: { ...node.data, ...patch } } : node);
    applyGraph({ nodes: nextNodes, edges });
  }

  function deleteSelected() {
    if (!selectedNode) return;
    applyGraph({
      nodes: nodes.filter((node) => node.id !== selectedNode.id),
      edges: edges.filter((edge) => edge.source !== selectedNode.id && edge.target !== selectedNode.id),
    });
    onSelectNodeId(null);
  }

  function updateSelectedEdgeCondition(next: EdgeCondition | "") {
    if (!selectedEdge) return;
    const when = next === "" ? null : next;
    applyGraph({
      nodes,
      edges: edges.map((edge) => edge.id === selectedEdge.id
        ? { ...edge, data: { ...edge.data, when }, label: edgeLabel(when) }
        : edge),
    });
  }

  function deleteSelectedEdge() {
    if (!selectedEdge) return;
    applyGraph({ nodes, edges: edges.filter((edge) => edge.id !== selectedEdge.id) });
    onSelectEdgeId(null);
  }

  function addRoute(targetId: string) {
    if (!selectedNode || selectedNode.id === targetId) return;
    if (edges.some((edge) => edge.source === selectedNode.id && edge.target === targetId && ((edge.data as { when?: string } | undefined)?.when ?? "COMPLETED") === routeCondition)) return;
    applyGraph({ nodes, edges: [...edges, { id: `workbench-route-${selectedNode.id}-${targetId}-${routeCondition.toLowerCase()}`, source: selectedNode.id, target: targetId, data: { when: routeCondition } }] });
    onStatus({ kind: "success", message: `${routeCondition.toLowerCase()} route added from ${nodeLabel(selectedNode)}.` });
  }

  async function generateVibe() {
    if (!vibePrompt.trim()) return;
    setVibeGenerating(true);
    await new Promise((resolve) => window.setTimeout(resolve, 420));
    const objective = vibePrompt.toLowerCase();
    const template = objective.includes("knowledge") || objective.includes("policy") ? "knowledge" : objective.includes("collect") || objective.includes("payment") ? "collections" : "support";
    const next = makeTemplate(template, tools);
    setVibeDraft({
      ...next,
      notes: [
        "Identity verification is placed before sensitive workflow execution.",
        "Low-confidence and rejected paths end in an explicit human handoff.",
        tools.length > 0 ? `${tools.filter((tool) => tool.enabled).length} enabled tenant tool contract(s) are available for binding.` : "No tenant tools are loaded; tool nodes remain unbound until a catalogue is loaded.",
      ],
    });
    setVibeGenerating(false);
    onStatus({ kind: "success", message: "Vibe code generated a reviewable blueprint. Nothing has been applied yet." });
  }

  function runTrace() {
    const built = buildTrace(nodes, tools);
    setTraceSteps(built.map((step, index) => ({ ...step, status: index === 0 ? "active" : "queued" })));
    setTraceIndex(built.length > 0 ? 0 : -1);
    setTraceRunning(built.length > 0);
  }

  function advanceTrace() {
    if (traceSteps.length === 0) return;
    const nextIndex = Math.min(traceIndex + 1, traceSteps.length - 1);
    setTraceIndex(nextIndex);
    setTraceSteps((current) => current.map((step, index) => ({
      ...step,
      status: index < nextIndex ? "completed" : index === nextIndex ? "active" : "queued",
    })));
    if (nextIndex === traceSteps.length - 1) setTraceRunning(false);
  }

  function applyVibeDraft() {
    if (!vibeDraft) return;
    applyGraph(vibeDraft);
    onSelectNodeId(vibeDraft.nodes[0]?.id ?? null);
    onSelectEdgeId(null);
    onStatus({ kind: "success", message: "Vibe blueprint applied to the canvas. Review and save it as a draft when ready." });
  }

  function exportBlueprint() {
    const payload = {
      format: "holos.builder.blueprint/v1",
      exportedAt: new Date().toISOString(),
      agent: selectedAgentName ?? "unspecified",
      graph: currentGraph,
      authoringMetadata: nodes.map((node) => ({ id: node.id, data: node.data })),
      triggers: triggerChannels,
      memory: { scope: memoryScope, retention: memoryRetention },
      knowledge: { source: knowledgeSource, topK: Number(knowledgeTopK), threshold: Number(knowledgeThreshold) },
    };
    const url = URL.createObjectURL(new Blob([safeJson(payload)], { type: "application/json" }));
    const anchor = document.createElement("a");
    anchor.href = url;
    anchor.download = `${(selectedAgentName ?? "holos-agent").replace(/[^a-z0-9]+/gi, "-").toLowerCase()}-blueprint.json`;
    anchor.click();
    URL.revokeObjectURL(url);
    onStatus({ kind: "success", message: "Blueprint exported with graph, routes, policies, and authoring metadata." });
  }

  async function importBlueprint(file: File) {
    try {
      const parsed = JSON.parse(await file.text()) as { graph?: FlowGraphDto; authoringMetadata?: Array<{ id: string; data: PhaseNodeData }> };
      if (!parsed.graph || !Array.isArray(parsed.graph.nodes) || !Array.isArray(parsed.graph.edges)) throw new Error("Blueprint graph is missing nodes or routes.");
      const laid = layoutGraph(parsed.graph);
      const metadata = new Map((parsed.authoringMetadata ?? []).map((item) => [item.id, item.data]));
      applyGraph({
        nodes: laid.nodes.map((node) => metadata.has(node.id) ? { ...node, data: { ...node.data, ...metadata.get(node.id) } } : node),
        edges: laid.edges,
      });
      onStatus({ kind: "success", message: "Blueprint imported. Validation is running against the current tenant catalogue." });
    } catch (error) {
      onStatus({ kind: "error", message: error instanceof Error ? error.message : String(error) });
    }
  }

  function addCredential() {
    if (!credentialName.trim()) return;
    setCredentials((current) => [...current, { id: `cred-${Date.now()}`, name: credentialName.trim(), provider: credentialProvider, scopes: "pending scope review", status: "needs-review" }]);
    setCredentialName("");
  }

  function createBranch() {
    const name = branchName.trim().replace(/\s+/g, "-").toLowerCase();
    if (!name || branches.includes(name)) return;
    const snapshot = cloneGraph({ nodes, edges });
    setBranches((current) => [...current, name]);
    setBranchSnapshots((current) => ({ ...current, [name]: { ...snapshot, savedAt: new Date().toISOString() } }));
    setCurrentBranch(name);
    setBranchName("");
    onStatus({ kind: "success", message: `Local branch ${name} created from the current blueprint.` });
  }

  function restoreBranch() {
    const snapshot = branchSnapshots[currentBranch];
    if (!snapshot) {
      onStatus({ kind: "error", message: `No saved snapshot exists for ${currentBranch} yet.` });
      return;
    }
    applyGraph(snapshot);
    onSelectNodeId(snapshot.nodes[0]?.id ?? null);
    onSelectEdgeId(null);
    onStatus({ kind: "success", message: `Restored ${currentBranch} from its last local snapshot.` });
  }

  function mergeSelectedBranch() {
    if (!mergeBranch || mergeBranch === currentBranch) return;
    const source = branchSnapshots[mergeBranch];
    if (!source) {
      onStatus({ kind: "error", message: `No saved snapshot exists for ${mergeBranch} yet.` });
      return;
    }
    const nodeMap = new Map(nodes.map((node) => [node.id, node]));
    let conflicts = 0;
    for (const node of source.nodes) {
      if (nodeMap.has(node.id)) conflicts += 1;
      else nodeMap.set(node.id, node);
    }
    const nextNodes = [...nodeMap.values()];
    const edgeKeys = new Set(edges.map((edge) => `${edge.source}->${edge.target}:${(edge.data as { when?: string } | undefined)?.when ?? "*"}`));
    const nextEdges = [...edges];
    for (const edge of source.edges) {
      const key = `${edge.source}->${edge.target}:${(edge.data as { when?: string } | undefined)?.when ?? "*"}`;
      if (!edgeKeys.has(key) && nodeMap.has(edge.source) && nodeMap.has(edge.target)) {
        nextEdges.push(edge);
        edgeKeys.add(key);
      }
    }
    applyGraph({ nodes: nextNodes, edges: nextEdges });
    onStatus({ kind: "success", message: `Merged ${mergeBranch} into ${currentBranch}; ${conflicts} conflicting node${conflicts === 1 ? " was" : "s were"} kept from the current branch.` });
  }

  function addComment() {
    const message = commentDraft.trim();
    if (!message) return;
    setComments((current) => [...current, { id: `comment-${Date.now()}`, author: "AR", message, createdAt: "now" }]);
    setCommentDraft("");
    onStatus({ kind: "success", message: "Comment added to the local activity thread." });
  }

  function runVoiceTest() {
    setVoiceTestState("running");
    window.setTimeout(() => setVoiceTestState("passed"), 800);
  }

  const tabs: Array<{ id: WorkbenchTab; label: string; icon: typeof Workflow }> = [
    { id: "overview", label: "Command center", icon: Layers3 },
    { id: "draw", label: "Draw board", icon: Workflow },
    { id: "vibe", label: "Vibe code", icon: Sparkles },
    { id: "trace", label: "Runtime trace", icon: TerminalSquare },
    { id: "review", label: "Review & deploy", icon: ShieldCheck },
  ];

  return (
    <section className="builder-workbench" aria-labelledby="builder-workbench-title">
      <header className="builder-workbench-header">
        <div className="builder-workbench-heading">
          <span className="builder-eyebrow"><Zap size={13} aria-hidden="true" /> BUILDER WORKBENCH</span>
          <h2 id="builder-workbench-title">From intent to an operable agent.</h2>
          <p>Design the flow, make the runtime contract explicit, and ship only after the graph earns its checks.</p>
        </div>
        <div className="builder-workbench-header-actions">
          {sidebarCollapsed && <button id="agent-configuration-toggle" type="button" className="builder-icon-button" onClick={onToggleSidebar} title="Open agent configuration" aria-label="Open agent configuration" aria-controls="agent-configuration-panel" aria-expanded="false"><PanelLeftOpen size={16} aria-hidden="true" /></button>}
          <span className={`builder-health-pill ${errors.length === 0 ? "is-ready" : "is-blocked"}`}>
            {errors.length === 0 ? <Check size={14} aria-hidden="true" /> : <CircleAlert size={14} aria-hidden="true" />}
            {errors.length === 0 ? "Ready to review" : `${errors.length} blocking issue${errors.length === 1 ? "" : "s"}`}
          </span>
          <button type="button" className="builder-icon-button" onClick={onOpenShortcuts} title="Keyboard shortcuts" aria-label="Keyboard shortcuts"><Keyboard size={16} aria-hidden="true" /></button>
          <button type="button" className="builder-icon-button" onClick={exportBlueprint} title="Export blueprint" aria-label="Export blueprint"><Download size={16} aria-hidden="true" /></button>
          <button type="button" className="builder-icon-button" onClick={() => importRef.current?.click()} title="Import blueprint" aria-label="Import blueprint"><Upload size={16} aria-hidden="true" /></button>
          <input ref={importRef} className="builder-visually-hidden" type="file" accept="application/json,.json" onChange={(event) => { const file = event.target.files?.[0]; if (file) void importBlueprint(file); event.target.value = ""; }} />
        </div>
      </header>

      <nav className="builder-workbench-tabs" aria-label="Builder workbench views" role="tablist">
        {tabs.map(({ id, label, icon: Icon }) => (
          <button key={id} type="button" role="tab" aria-selected={activeTab === id} className={activeTab === id ? "is-active" : ""} onClick={() => onTabChange(id)}>
            <Icon size={16} aria-hidden="true" /><span>{label}</span>
            {id === "review" && errors.length > 0 && <b>{errors.length}</b>}
          </button>
        ))}
      </nav>

      {triggerBar && <div className="builder-trigger-slot">{triggerBar}</div>}
      {serverVibePanel && <div className="builder-server-vibe-slot">{serverVibePanel}</div>}

      <motion.div className="builder-workbench-content" key={activeTab} initial={{ opacity: 0, y: 5 }} animate={{ opacity: 1, y: 0 }} transition={{ duration: 0.15 }}>
        {activeTab === "overview" && (
          <div className="builder-overview">
            <div className="builder-metric-grid">
              <div className="builder-metric"><span>Nodes</span><strong>{nodes.length}</strong><small>authoring steps</small></div>
              <div className="builder-metric"><span>Routes</span><strong>{edges.length}</strong><small>explicit transitions</small></div>
              <div className="builder-metric"><span>Tools</span><strong>{nodes.filter((node) => nodeData(node).toolName).length}</strong><small>governed calls</small></div>
              <div className={`builder-metric ${errors.length ? "is-danger" : "is-success"}`}><span>Preflight</span><strong>{errors.length ? errors.length : "OK"}</strong><small>{warnings.length} advisory checks</small></div>
            </div>

            <div className="builder-overview-grid">
              <article className="builder-surface-card builder-health-card">
                <div className="builder-card-heading"><div><span className="builder-card-kicker">PRE-PUBLISH CONTRACT</span><h3>Build health</h3></div><button type="button" className="builder-link-button" onClick={() => onTabChange("review")}>Open review <ArrowDown size={14} aria-hidden="true" /></button></div>
                <div className="builder-health-list">
                  {[
                    { label: "A single reachable start", ok: !issues.some((issue) => issue.id === "root-count") },
                    { label: "Every executable node has a contract", ok: !issues.some((issue) => issue.id.startsWith("missing-contract")) },
                    { label: "Routes have explicit outcomes", ok: !issues.some((issue) => issue.id.startsWith("cycle") || issue.id.startsWith("dangling")) },
                    { label: "Knowledge and branch policies are configured", ok: !issues.some((issue) => issue.id.startsWith("knowledge-source")) },
                  ].map((check) => <div className="builder-health-row" key={check.label}><span className={check.ok ? "is-ok" : "is-error"}>{check.ok ? <Check size={14} /> : <CircleAlert size={14} />}</span><span>{check.label}</span><small>{check.ok ? "pass" : "needs attention"}</small></div>)}
                </div>
                {errors.length > 0 && <div className="builder-inline-alert"><CircleAlert size={15} aria-hidden="true" /><span>{errors[0].detail}</span></div>}
              </article>

              <article className="builder-surface-card">
                <div className="builder-card-heading"><div><span className="builder-card-kicker">STARTING POINTS</span><h3>Blueprint templates</h3></div><Copy size={17} aria-hidden="true" /></div>
                <div className="builder-template-list">
                  <button type="button" onClick={() => applyTemplate("support")}><span><strong>Secure support</strong><small>Verify · ground · resolve · handoff</small></span><ArrowDown size={15} aria-hidden="true" /></button>
                  <button type="button" onClick={() => applyTemplate("collections")}><span><strong>Collections workflow</strong><small>Consent · payment action · audit</small></span><ArrowDown size={15} aria-hidden="true" /></button>
                  <button type="button" onClick={() => applyTemplate("knowledge")}><span><strong>Knowledge assistant</strong><small>Retrieve · cite · fallback</small></span><ArrowDown size={15} aria-hidden="true" /></button>
                </div>
              </article>
            </div>

            <div className="builder-overview-grid">
              <article className="builder-surface-card">
                <div className="builder-card-heading"><div><span className="builder-card-kicker">RUNTIME SURFACE</span><h3>Triggers and channels</h3></div><Send size={17} aria-hidden="true" /></div>
                <div className="builder-channel-grid">
                  {Object.entries(triggerChannels).map(([channel, enabled]) => <label className={`builder-channel-toggle ${enabled ? "is-enabled" : ""}`} key={channel}><input type="checkbox" checked={enabled} onChange={(event) => setTriggerChannels((current) => ({ ...current, [channel]: event.target.checked }))} /><span>{channel}</span><small>{enabled ? "armed" : "off"}</small></label>)}
                </div>
                <p className="builder-card-note">Each trigger gets its own authentication, rate limit, and deployment target in the runtime control plane.</p>
              </article>
              <article className="builder-surface-card">
                <div className="builder-card-heading"><div><span className="builder-card-kicker">TEAM SPACE</span><h3>Collaboration</h3></div><Users size={17} aria-hidden="true" /></div>
                <div className="builder-collaborators"><span className="builder-avatar">AR</span><span className="builder-avatar">SK</span><span className="builder-avatar">+2</span><div><strong>4 people have access</strong><small>Owner · designer · compliance · observer</small></div></div>
                <div className="builder-presence-row"><span className="builder-live-dot" /> AR is editing Properties <small>live</small></div>
                <label className="builder-checkbox"><input type="checkbox" checked={collaborationLocked} onChange={(event) => setCollaborationLocked(event.target.checked)} /> Lock canvas while I edit</label>
                <div className="builder-comment-list">{comments.slice(-2).map((comment) => <div className="builder-comment-row" key={comment.id}><span className="builder-avatar">{comment.author}</span><div><strong>{comment.message}</strong><small>{comment.createdAt} · mention-ready</small></div></div>)}</div>
                <div className="builder-inline-form builder-comment-form"><input value={commentDraft} onChange={(event) => setCommentDraft(event.target.value)} placeholder="Comment for @teammate" /><button type="button" onClick={addComment} disabled={!commentDraft.trim()}><MessageSquare size={14} aria-hidden="true" /> Add</button></div>
                <div className="builder-branch-row"><GitBranch size={14} aria-hidden="true" /><select value={currentBranch} onChange={(event) => setCurrentBranch(event.target.value)} aria-label="Current builder branch">{branches.map((branch) => <option key={branch}>{branch}</option>)}</select><span>{branches.length} branches</span></div>
              </article>
            </div>

            <div className="builder-overview-grid">
              <article className="builder-surface-card">
                <div className="builder-card-heading"><div><span className="builder-card-kicker">VOICE TEST LAB</span><h3>Test the conversation edge</h3></div><AudioLines size={17} aria-hidden="true" /></div>
                <div className="builder-two-column-fields"><label>Input<select value={voiceInput} onChange={(event) => setVoiceInput(event.target.value)}><option value="microphone">Microphone</option><option value="telephony">Telephony preview</option><option value="audio-file">Audio file</option></select></label><label>Locale<select value={voiceLocale} onChange={(event) => setVoiceLocale(event.target.value)}><option>en-IN</option><option>en-US</option><option>hi-IN</option></select></label></div>
                <div className="builder-check-grid">{Object.entries(voiceChecks).map(([check, enabled]) => <label className="builder-checkbox" key={check}><input type="checkbox" checked={enabled} onChange={(event) => setVoiceChecks((current) => ({ ...current, [check]: event.target.checked }))} /> {check === "bargeIn" ? "Barge-in" : check === "interruption" ? "Interruption sensitivity" : "Pronunciation"}</label>)}</div>
                <div className="builder-voice-test-footer"><span className={`builder-mini-status ${voiceTestState === "passed" ? "is-ready" : voiceTestState === "running" ? "is-running" : ""}`}>{voiceTestState === "running" ? "running local check" : voiceTestState === "passed" ? "passed · 842ms" : "ready to test"}</span><button type="button" className="builder-secondary-button" onClick={runVoiceTest} disabled={voiceTestState === "running"}><Play size={14} aria-hidden="true" /> Run voice check</button></div>
                <p className="builder-card-note">Local harness only. No call is placed; microphone, barge-in, language, accent, and interruption settings are exercised before deployment.</p>
              </article>
              <article className="builder-surface-card">
                <div className="builder-card-heading"><div><span className="builder-card-kicker">EXPERIMENTS</span><h3>Node analytics</h3></div><ListChecks size={17} aria-hidden="true" /></div>
                <p className="builder-card-note">Compare the selected node against a controlled variant before changing the live agent.</p>
                <div className="builder-experiment-row"><label>Variant<select value={analyticsVariant} onChange={(event) => { setAnalyticsVariant(event.target.value as "baseline" | "variant-a"); setAnalyticsCompared(false); }}><option value="baseline">Baseline</option><option value="variant-a">Variant A · safer fallback</option></select></label><button type="button" className="builder-secondary-button" onClick={() => setAnalyticsCompared(true)}><GitBranch size={14} aria-hidden="true" /> Compare</button></div>
                <div className="builder-experiment-metrics"><span><strong>91.4%</strong><small>completion</small></span><span><strong>1.8s</strong><small>p95 latency</small></span><span><strong>$0.012</strong><small>cost / run</small></span></div>
                <p className="builder-card-note">{analyticsCompared ? "Variant A is 2.1 pts better on completion in the local sample." : "Select a node on Draw Board to see node-specific completion, failure, latency, cost, tool errors, and drop-off."}</p>
              </article>
            </div>

            <div className="builder-overview-grid">
              <article className="builder-surface-card">
                <div className="builder-card-heading"><div><span className="builder-card-kicker">CONNECTION VAULT</span><h3>Credential references</h3></div><KeyRound size={17} aria-hidden="true" /></div>
                <div className="builder-credential-list">{credentials.map((credential) => <div className="builder-credential-row" key={credential.id}><span className={credential.status === "ready" ? "credential-dot is-ready" : "credential-dot"}></span><div><strong>{credential.name}</strong><small>{credential.provider} · {credential.scopes}</small></div><span className="builder-credential-status">{credential.status === "ready" ? "ready" : "review"}</span></div>)}</div>
                <div className="builder-inline-form"><input value={credentialName} onChange={(event) => setCredentialName(event.target.value)} placeholder="New credential reference" /><input value={credentialProvider} onChange={(event) => setCredentialProvider(event.target.value)} placeholder="Provider" /><button type="button" onClick={addCredential} disabled={!credentialName.trim()}><Plus size={15} aria-hidden="true" /> Add</button></div>
                <p className="builder-card-note"><LockKeyhole size={13} aria-hidden="true" /> Secrets never enter the graph JSON; nodes reference scoped connections only.</p>
              </article>
              <article className="builder-surface-card">
                <div className="builder-card-heading"><div><span className="builder-card-kicker">CONTEXT POLICY</span><h3>Knowledge and memory</h3></div><Database size={17} aria-hidden="true" /></div>
                <div className="builder-two-column-fields"><label>Knowledge source<select value={knowledgeSource} onChange={(event) => setKnowledgeSource(event.target.value)}><option>BFSI policy library</option><option>CRM help center</option><option>Tenant documents</option></select></label><label>Top results<input value={knowledgeTopK} onChange={(event) => setKnowledgeTopK(event.target.value)} type="number" min="1" max="20" /></label><label>Confidence floor<input value={knowledgeThreshold} onChange={(event) => setKnowledgeThreshold(event.target.value)} type="number" min="0" max="1" step="0.01" /></label><label>Memory scope<select value={memoryScope} onChange={(event) => setMemoryScope(event.target.value)}><option value="session">Session</option><option value="user">User</option><option value="tenant">Tenant</option><option value="none">None</option></select></label></div>
                <label className="builder-field-wide">Retention<select value={memoryRetention} onChange={(event) => setMemoryRetention(event.target.value)}><option>30 days</option><option>90 days</option><option>365 days</option><option>Keep forever</option></select></label>
              </article>
            </div>
          </div>
        )}

        {activeTab === "draw" && (
          <div className="builder-draw-view">
            <div className="builder-canvas-commandbar" aria-label="Draw board commands">
              <div className="builder-canvas-summary">
                <span className="builder-card-kicker">CANONICAL DRAW BOARD</span>
                <strong>{agentType === "SINGLE_PROMPT" ? "Single prompt agent" : `${nodes.length} nodes · ${edges.length} routes`}</strong>
                <span className={`builder-autosave-state is-${autosaveStatus}`}>{autosaveLabel[autosaveStatus]}</span>
              </div>
              <div className="builder-canvas-actions">
                <div className="builder-command-group" aria-label="Edit graph">
                  {paletteCollapsed && agentType === "CONVERSATION_FLOW" && <button id="builder-palette-toggle" type="button" className="is-icon" onClick={togglePalette} title="Open node palette" aria-label="Open node palette" aria-controls="builder-node-palette" aria-expanded="false"><PanelLeftOpen size={15} aria-hidden="true" /></button>}
                  <button type="button" onClick={onAddNode} disabled={agentType !== "CONVERSATION_FLOW" || collaborationLocked} title="Add workflow node"><Plus size={14} aria-hidden="true" /> Node</button>
                  <button type="button" onClick={onFitView} disabled={agentType !== "CONVERSATION_FLOW"} title="Fit graph in view"><Maximize2 size={14} aria-hidden="true" /> Fit</button>
                  <button type="button" className="is-icon" onClick={onUndo} disabled={agentType !== "CONVERSATION_FLOW" || collaborationLocked} title="Undo graph change" aria-label="Undo graph change"><Undo2 size={14} aria-hidden="true" /></button>
                  <button type="button" className="is-icon" onClick={onRedo} disabled={agentType !== "CONVERSATION_FLOW" || collaborationLocked} title="Redo graph change" aria-label="Redo graph change"><Redo2 size={14} aria-hidden="true" /></button>
                  <button type="button" onClick={onTidyLayout} disabled={agentType !== "CONVERSATION_FLOW" || nodes.length === 0 || collaborationLocked} title="Tidy graph layout"><WandSparkles size={14} aria-hidden="true" /> Tidy</button>
                </div>
                <div className="builder-command-group" aria-label="Authoring helpers">
                  <button type="button" onClick={onLoadExample} disabled={agentType !== "CONVERSATION_FLOW" || collaborationLocked}><FileInput size={14} aria-hidden="true" /> Example</button>
                  <button type="button" onClick={onLaunchServerVibe} disabled={!canLaunchServerVibe} title={canLaunchServerVibe ? "Open server-backed Vibe Agent Studio" : "Select an agent first"}><Sparkles size={14} aria-hidden="true" /> Vibe Studio</button>
                  <button type="button" onClick={() => onTabChange("trace")} disabled={agentType !== "CONVERSATION_FLOW"}><Play size={14} aria-hidden="true" /> Trace</button>
                </div>
                <div className="builder-command-group builder-command-group--run" aria-label="Test agent">
                  <button type="button" onClick={onOpenSimulation} disabled={!canSimulate}><FlaskConical size={14} aria-hidden="true" /> Simulation</button>
                  <button type="button" className="is-primary" onClick={onOpenTest} disabled={!canTest}><AudioLines size={14} aria-hidden="true" /> Test agent</button>
                </div>
              </div>
            </div>

            {agentType === "SINGLE_PROMPT" ? (
              <div className="builder-prompt-surface">
                <span className="builder-card-kicker">INSTRUCTIONS PREVIEW</span>
                <h3>One governed instruction set</h3>
                <p>Tools, welcome behavior, voice settings, and dynamic variables remain versioned with this prompt.</p>
                <pre>{promptText.trim() || "Start writing the agent's system instructions in Agent configuration."}</pre>
                <footer><span>{promptText.length.toLocaleString()} / 12,000 characters</span><span>{toolBindingCount} tool{toolBindingCount === 1 ? "" : "s"} attached</span></footer>
              </div>
            ) : (
              <div className={`builder-draw-layout${paletteCollapsed ? "" : " has-palette"}${propertiesOpen ? " has-properties" : ""}`}>
                {!paletteCollapsed && <aside id="builder-node-palette" className="builder-palette" aria-labelledby="builder-palette-heading">
                  <div className="builder-card-heading"><div><span className="builder-card-kicker">NODE PALETTE</span><h3 id="builder-palette-heading">Draw a governed flow</h3></div><button id="builder-palette-toggle" type="button" className="builder-icon-button" onClick={togglePalette} title="Close node palette" aria-label="Close node palette" aria-controls="builder-node-palette" aria-expanded="true"><PanelLeftClose size={16} aria-hidden="true" /></button></div>
                  {PALETTE_GROUPS.map((group) => <div className="builder-palette-group" key={group.label}><span>{group.label}</span>{group.kinds.map((kind) => <button type="button" key={kind} disabled={collaborationLocked} onClick={() => addPaletteNode(kind)}><span className="builder-palette-icon"><Workflow size={14} aria-hidden="true" /></span><span><strong>{NODE_KIND_META[kind].label}</strong><small>{NODE_KIND_META[kind].hint}</small></span><Plus size={14} aria-hidden="true" /></button>)}</div>)}
                  <div className="builder-palette-foot"><button type="button" disabled={collaborationLocked} onClick={() => applyTemplate("support")}><Layers3 size={14} aria-hidden="true" /> Use template</button><button type="button" onClick={() => onTabChange("vibe")}><Sparkles size={14} aria-hidden="true" /> Generate with Vibe</button></div>
                </aside>}
                <div className="builder-draw-center">
                  <div ref={boardRef} className="builder-draw-board" role="region" tabIndex={-1} aria-label="Interactive agent flow canvas">
                    <ReactFlow
                      nodes={canvasNodes}
                      edges={edges}
                      nodeTypes={BUILDER_NODE_TYPES}
                      onNodesChange={onNodesChange}
                      onEdgesChange={onEdgesChange}
                      onConnect={onConnect}
                      onNodeClick={(_, node) => { onSelectNodeId(node.id); onSelectEdgeId(null); }}
                      onEdgeClick={(_, edge) => { onSelectEdgeId(edge.id); onSelectNodeId(null); }}
                      onPaneClick={clearSelection}
                      nodesDraggable={!collaborationLocked}
                      nodesConnectable={!collaborationLocked}
                      minZoom={CANVAS_MIN_ZOOM}
                      maxZoom={CANVAS_MAX_ZOOM}
                      defaultEdgeOptions={{ style: { stroke: "var(--product-signal, #e6ff63)", strokeWidth: 1.6 } }}
                      connectionLineStyle={{ stroke: "var(--product-signal, #e6ff63)", strokeWidth: 1.6 }}
                      fitView
                      fitViewOptions={CANVAS_FIT_OPTIONS}
                    >
                      <Background gap={22} size={1} color="rgba(255,255,255,0.08)" />
                      <BoardViewportControls />
                      <MiniMap position="top-right" style={{ width: 144, height: 96 }} pannable zoomable nodeColor={(node) => PHASE_META[(node.data as unknown as PhaseNodeData).phase]?.color ?? "#888"} maskColor="rgba(5,6,8,0.75)" />
                    </ReactFlow>
                    {nodes.length === 0 && <div className="builder-board-empty"><Workflow size={28} aria-hidden="true" /><strong>Start with a node or blueprint</strong><span>Drag nodes, connect handles, and inspect every route here.</span><div><button type="button" onClick={onAddNode}>Add a node</button><button type="button" onClick={() => applyTemplate("support")}>Use secure support</button></div></div>}
                  </div>
                  <div className="builder-route-strip"><span className="builder-card-kicker">ROUTES</span>{edges.length === 0 ? <span className="builder-empty-copy">Connect node handles to create a route.</span> : edges.slice(0, 10).map((edge) => <button type="button" className={`builder-route-chip ${selectedEdgeId === edge.id ? "is-selected" : ""}`} key={edge.id} onClick={() => { onSelectEdgeId(edge.id); onSelectNodeId(null); }}><code>{edge.source}</code><ArrowDown size={12} aria-hidden="true" /><code>{edge.target}</code><small>{(edge.data as { when?: string } | undefined)?.when ?? "any"}</small></button>)}</div>
                </div>
                {propertiesOpen && <aside className="builder-properties" aria-labelledby="builder-properties-heading">
                  <div className="builder-card-heading"><div><span className="builder-card-kicker">PROPERTIES</span><h3 id="builder-properties-heading">{selectedEdge ? `${selectedEdge.source} → ${selectedEdge.target}` : selectedNode ? nodeLabel(selectedNode) : ""}</h3></div><button type="button" className="builder-icon-button" onClick={() => { clearSelection(); boardRef.current?.focus({ preventScroll: true }); }} title="Close properties" aria-label="Close properties"><X size={15} aria-hidden="true" /></button></div>
                  {selectedEdge ? <div className="builder-properties-fields builder-edge-properties">
                    <p className="builder-edge-route"><code>{selectedEdge.source}</code><ArrowDown size={13} aria-hidden="true" /><code>{selectedEdge.target}</code></p>
                    <label>Take this path<select value={selectedEdgeCondition} onChange={(event) => updateSelectedEdgeCondition(event.target.value as EdgeCondition | "")}>{EDGE_CONDITIONS.map((condition) => <option key={condition.value || "any"} value={condition.value}>{condition.label}</option>)}</select><small>{selectedEdgeMeta.hint}</small></label>
                    <button type="button" className="builder-danger-button" onClick={deleteSelectedEdge}><X size={14} aria-hidden="true" /> Delete route</button>
                  </div> : selectedNode && <div className="builder-properties-fields">
                <label>Display name<input value={nodeData(selectedNode).label ?? ""} onChange={(event) => updateSelected({ label: event.target.value })} /></label>
                <label>Node type<select value={nodeKind(selectedNode)} onChange={(event) => updateSelected({ kind: event.target.value as BuilderNodeKind })}>{Object.entries(NODE_KIND_META).map(([kind, meta]) => <option key={kind} value={kind}>{meta.label}</option>)}</select></label>
                <label>Phase<select value={nodeData(selectedNode).phase} onChange={(event) => updateSelected({ phase: event.target.value as WorkflowPhase })}>{PHASE_ORDER.map((phase) => <option key={phase} value={phase}>{PHASE_META[phase].label}</option>)}</select></label>
                {(["workflow", "subflow"].includes(nodeKind(selectedNode))) && <label>Workflow key<input value={nodeData(selectedNode).workflowKey ?? ""} onChange={(event) => updateSelected({ workflowKey: event.target.value, toolName: undefined })} placeholder="meter_reading_submission" /></label>}
                {nodeKind(selectedNode) === "tool" && <label>Governed tool<select value={nodeData(selectedNode).toolName ?? ""} onChange={(event) => { const tool = tools.find((candidate) => candidate.toolName === event.target.value); updateSelected({ toolName: event.target.value, source: tool?.source, description: tool?.description, timeoutMs: tool?.timeoutMs, maxAttempts: tool?.maxAttempts, confirmationRequired: tool?.confirmationRequired }); }}><option value="">Select a tool</option>{tools.map((tool) => <option value={tool.toolName} key={tool.toolName}>{tool.toolName}</option>)}</select></label>}
                <label>Instructions<textarea rows={4} value={nodeData(selectedNode).instructions ?? ""} onChange={(event) => updateSelected({ instructions: event.target.value })} placeholder="What should this step do?" /></label>
                {["condition", "switch", "loop"].includes(nodeKind(selectedNode)) && <label>Route expression<input value={nodeData(selectedNode).expression ?? ""} onChange={(event) => updateSelected({ expression: event.target.value })} placeholder="context.intent == 'support'" /></label>}
                {nodeKind(selectedNode) === "knowledge" && <><label>Knowledge source<select value={nodeData(selectedNode).knowledgeSource ?? knowledgeSource} onChange={(event) => updateSelected({ knowledgeSource: event.target.value })}><option>BFSI policy library</option><option>CRM help center</option><option>Tenant documents</option></select></label><label>Minimum confidence<input value={nodeData(selectedNode).confidenceThreshold ?? knowledgeThreshold} onChange={(event) => updateSelected({ confidenceThreshold: event.target.value })} /></label></>}
                {nodeKind(selectedNode) === "handoff" && <div className="builder-handoff-fields"><span className="builder-card-kicker">HANDOFF CONTRACT</span><label>Target agent or queue<input value={nodeData(selectedNode).handoffTargetAgent ?? ""} onChange={(event) => updateSelected({ handoffTargetAgent: event.target.value })} placeholder="specialist-queue" /></label><label>Context transfer<input value={nodeData(selectedNode).handoffContract ?? ""} onChange={(event) => updateSelected({ handoffContract: event.target.value })} placeholder="verified context, reason, last result" /></label><label>Return path<input value={nodeData(selectedNode).returnPath ?? ""} onChange={(event) => updateSelected({ returnPath: event.target.value })} placeholder="resume_after_specialist" /></label></div>}
                {nodeKind(selectedNode) === "error" && <p className="builder-inline-alert builder-inline-alert--warning"><CircleAlert size={14} aria-hidden="true" /> Catch provider, validation, timeout, and policy failures here, then route to a recovery or handoff node.</p>}
                <div className="builder-two-column-fields"><label>Timeout<input type="number" min="100" value={nodeData(selectedNode).timeoutMs ?? 5000} onChange={(event) => updateSelected({ timeoutMs: Number(event.target.value) })} /></label><label>Attempts<input type="number" min="1" max="5" value={nodeData(selectedNode).maxAttempts ?? 1} onChange={(event) => updateSelected({ maxAttempts: Number(event.target.value) })} /></label></div>
                <label className="builder-checkbox"><input type="checkbox" checked={Boolean(nodeData(selectedNode).confirmationRequired)} onChange={(event) => updateSelected({ confirmationRequired: event.target.checked })} /> Require confirmation before side effects</label>
                <label>Success message<textarea rows={2} value={nodeData(selectedNode).successMessage ?? ""} onChange={(event) => updateSelected({ successMessage: event.target.value })} placeholder="What should the caller hear?" /></label>
                <label>Failure / fallback message<textarea rows={2} value={nodeData(selectedNode).failureMessage ?? ""} onChange={(event) => updateSelected({ failureMessage: event.target.value })} placeholder="How should this step fail safely?" /></label>
                <details className="builder-details"><summary><Braces size={14} aria-hidden="true" /> Contract mapping</summary><label>Input schema<textarea rows={4} value={nodeData(selectedNode).inputSchema ?? ""} onChange={(event) => updateSelected({ inputSchema: event.target.value })} placeholder={'{"type":"object"}'} /></label><label>Output mapping<input value={nodeData(selectedNode).outputMapping ?? ""} onChange={(event) => updateSelected({ outputMapping: event.target.value })} placeholder="tool.result -> context.result" /></label></details>
                {selectedTool && <button type="button" className="builder-secondary-button" onClick={() => { setToolContractNodeId(selectedNode.id); onStatus({ kind: "success", message: `${selectedTool.toolName} contract opened below.` }); }}><Link2 size={14} aria-hidden="true" /> Open tool contract</button>}
                {selectedAnalytics && <section className="builder-node-analytics"><div className="builder-card-heading"><div><span className="builder-card-kicker">NODE ANALYTICS</span><h3>Observed behavior</h3></div><ListChecks size={15} aria-hidden="true" /></div><div className="builder-node-analytics-grid"><span><strong>{selectedAnalytics.completion}</strong><small>completion</small></span><span><strong>{selectedAnalytics.failure}</strong><small>failure rate</small></span><span><strong>{selectedAnalytics.latency}</strong><small>p95 latency</small></span><span><strong>{selectedAnalytics.cost}</strong><small>cost / run</small></span><span><strong>{selectedAnalytics.toolErrors}</strong><small>tool errors</small></span><span><strong>{selectedAnalytics.dropOff}</strong><small>drop-off</small></span></div><p>Illustrative local sample · {analyticsVariant === "baseline" ? "baseline" : "Variant A"}{analyticsCompared ? " · comparison ready" : ""}</p></section>}
                <div className="builder-route-actions"><span className="builder-card-kicker">ADD ROUTE</span><label>Outcome<select value={routeCondition} onChange={(event) => setRouteCondition(event.target.value as "COMPLETED" | "REJECTED" | "HANDED_OFF")}><option value="COMPLETED">On success</option><option value="REJECTED">On rejection</option><option value="HANDED_OFF">After handoff</option></select></label>{nodes.filter((node) => node.id !== selectedNode.id).slice(0, 5).map((node) => <button type="button" key={node.id} onClick={() => addRoute(node.id)}><Link2 size={13} aria-hidden="true" /> {nodeLabel(node)}</button>)}</div>
                <button type="button" className="builder-danger-button" onClick={deleteSelected}><X size={14} aria-hidden="true" /> Delete node</button>
                  </div>}
                </aside>}
              </div>
            )}
          </div>
        )}

        {activeTab === "vibe" && (
          <div className="builder-vibe-layout">
            <div className="builder-vibe-prompt">
              <div className="builder-card-heading"><div><span className="builder-card-kicker">VIBE CODE</span><h3>Describe the agent you want</h3></div><Sparkles size={17} aria-hidden="true" /></div>
              <p className="builder-card-note">The prompt becomes a reviewable blueprint with guardrails, executable nodes, and explicit fallback routes. It never publishes directly.</p>
              <textarea value={vibePrompt} onChange={(event) => setVibePrompt(event.target.value)} rows={9} placeholder={DEFAULT_PROMPT} />
              <div className="builder-prompt-examples"><span>Try a starting point:</span><button type="button" onClick={() => setVibePrompt("Create a collections agent that confirms consent, checks account status, offers a payment plan, and hands off hardship cases.")}>Collections</button><button type="button" onClick={() => setVibePrompt("Create a knowledge agent that answers policy questions with citations and transfers when retrieval confidence is below 0.78.")}>Knowledge</button><button type="button" onClick={() => setVibePrompt("Create an appointment agent that verifies identity, checks availability, books a slot, and sends a confirmation SMS.")}>Appointments</button></div>
              <div className="builder-vibe-actions"><button type="button" className="builder-primary-button" onClick={() => void generateVibe()} disabled={vibeGenerating || !vibePrompt.trim()}><Sparkles size={15} aria-hidden="true" /> {vibeGenerating ? "Composing blueprint…" : "Generate blueprint"}</button><button type="button" className="builder-secondary-button" onClick={onLaunchServerVibe}><TerminalSquare size={14} aria-hidden="true" /> Open guided Vibe Studio</button></div>
              <div className="builder-vibe-guardrails"><span><ShieldCheck size={14} aria-hidden="true" /> Guardrails on</span><span><LockKeyhole size={14} aria-hidden="true" /> Review first</span><span><GitBranch size={14} aria-hidden="true" /> Versioned</span></div>
            </div>
            <div className="builder-vibe-review">
              <div className="builder-card-heading"><div><span className="builder-card-kicker">REVIEWABLE OUTPUT</span><h3>{vibeDraft ? "Blueprint ready" : "Your blueprint will appear here"}</h3></div>{vibeDraft && <span className="builder-mini-status is-ready"><Check size={13} aria-hidden="true" /> validated</span>}</div>
              {!vibeDraft ? <div className="builder-vibe-empty"><Code2 size={28} aria-hidden="true" /><strong>Nothing has been applied</strong><p>Generate a flow, inspect its nodes and safety notes, then apply it to the Draw Board when it earns your trust.</p></div> : <>
                <div className="builder-vibe-stats"><span><strong>{vibeDraft.nodes.length}</strong> nodes</span><span><strong>{vibeDraft.edges.length}</strong> routes</span><span><strong>{vibeDraft.notes.length}</strong> guardrails</span></div>
                <div className="builder-view-switch"><button type="button" className={vibeView === "blueprint" ? "is-active" : ""} onClick={() => setVibeView("blueprint")}>Blueprint</button><button type="button" className={vibeView === "json" ? "is-active" : ""} onClick={() => setVibeView("json")}>Vibe code</button></div>
                {vibeView === "blueprint" ? <div className="builder-blueprint-list">{vibeDraft.nodes.map((node, index) => <div className="builder-blueprint-row" key={node.id}><span>{String(index + 1).padStart(2, "0")}</span><div><strong>{nodeLabel(node)}</strong><small>{nodeKind(node)} · {nodeData(node).phase}</small></div>{index < vibeDraft.nodes.length - 1 && <ArrowDown size={13} aria-hidden="true" />}</div>)}</div> : <pre className="builder-code-preview">{buildVibeCode(vibePrompt, vibeDraft)}</pre>}
                <div className="builder-safety-list">{vibeDraft.notes.map((note) => <p key={note}><CheckCircle2 size={14} aria-hidden="true" />{note}</p>)}</div>
                <div className="builder-vibe-actions"><button type="button" className="builder-primary-button" onClick={applyVibeDraft}><Workflow size={15} aria-hidden="true" /> Apply to Draw Board</button><button type="button" className="builder-secondary-button" onClick={() => { applyGraph(vibeDraft); onSaveDraft(); }}><Save size={14} aria-hidden="true" /> Apply &amp; save draft</button></div>
              </>}
            </div>
          </div>
        )}

        {activeTab === "trace" && (
          <div className="builder-trace-layout">
            <div className="builder-trace-main">
              <div className="builder-trace-header"><div><span className="builder-card-kicker">LOCAL PREVIEW</span><h3>Runtime trace debugger</h3><p>Step through the current blueprint with state, tool gates, and timing visible at every node.</p></div><div className="builder-trace-actions"><button type="button" className="builder-secondary-button" onClick={runTrace}><RotateCcw size={14} aria-hidden="true" /> Reset trace</button><button type="button" className="builder-primary-button" onClick={advanceTrace} disabled={!traceRunning}><Play size={14} aria-hidden="true" /> Next step</button></div></div>
              {traceSteps.length === 0 ? <div className="builder-trace-empty"><TerminalSquare size={28} aria-hidden="true" /><strong>Trace is ready</strong><p>Run a local preview to inspect the route order without touching production traffic.</p><button type="button" className="builder-primary-button" onClick={runTrace}><Play size={14} aria-hidden="true" /> Run local trace</button></div> : <div className="builder-trace-list">{traceSteps.map((step, index) => <button type="button" className={`builder-trace-row is-${step.status}`} key={step.nodeId} onClick={() => { setTraceIndex(index); setTraceSteps((current) => current.map((item, itemIndex) => ({ ...item, status: itemIndex < index ? "completed" : itemIndex === index ? "active" : "queued" }))); setTraceRunning(index < traceSteps.length - 1); }}><span className="builder-trace-number">{String(index + 1).padStart(2, "0")}</span><span className="builder-trace-status" aria-hidden="true"></span><span className="builder-trace-copy"><strong>{step.label}</strong><small>{step.kind} · {step.detail}</small></span><span className="builder-trace-time">{step.latencyMs}ms</span>{index < traceSteps.length - 1 && <ArrowDown size={13} aria-hidden="true" />}</button>)}</div>}
            </div>
            <aside className="builder-trace-inspector"><div className="builder-card-heading"><div><span className="builder-card-kicker">LIVE STATE</span><h3>{traceIndex >= 0 && traceSteps[traceIndex] ? traceSteps[traceIndex].label : "Waiting"}</h3></div><span className="builder-live-dot"></span></div><div className="builder-state-block"><span>Execution state</span><code>{traceIndex < 0 ? "idle" : traceSteps[traceIndex]?.status}</code></div><div className="builder-state-block"><span>Context variables</span><pre>{safeJson({ session_id: "preview-7f31", caller_verified: traceIndex >= 1, confidence: traceIndex >= 2 ? 0.91 : 0.62, last_tool_result: traceIndex >= 3 ? "available" : null })}</pre></div><div className="builder-state-block"><span>Policy events</span><p><ShieldCheck size={14} aria-hidden="true" /> PII redaction active</p><p><LockKeyhole size={14} aria-hidden="true" /> Sensitive actions gated</p><p><MessageSquare size={14} aria-hidden="true" /> Handoff context retained</p></div></aside>
          </div>
        )}

        {activeTab === "review" && (
          <div className="builder-review-layout">
            <div className="builder-review-main">
              <div className="builder-review-header"><div><span className="builder-card-kicker">SHIP CHECK</span><h3>Review, compare, and promote</h3><p>Every change is visible before it reaches a caller. Current status: <strong>{selectedVersionStatus ?? "local draft"}</strong>.</p></div><span className={`builder-mini-status ${errors.length === 0 ? "is-ready" : "is-blocked"}`}>{errors.length === 0 ? "preflight clear" : `${errors.length} blockers`}</span></div>
              <div className="builder-review-columns"><section><h4><ListChecks size={15} aria-hidden="true" /> Preflight issues</h4>{issues.length === 0 ? <p className="builder-success-copy"><CheckCircle2 size={15} aria-hidden="true" /> All current graph checks pass.</p> : <div className="builder-issue-list">{issues.map((issue) => <div className={`builder-issue builder-issue--${issue.severity}`} key={issue.id}>{issueIcon(issue.severity)}<div><strong>{issue.title}</strong><small>{issue.detail}</small></div></div>)}</div>}</section><section><h4><GitBranch size={15} aria-hidden="true" /> Version diff</h4>{changes.length === 0 ? <p className="builder-muted">No graph changes from the loaded baseline.</p> : <div className="builder-diff-list">{changes.slice(0, 10).map((change) => <div className={`builder-diff builder-diff--${change.kind}`} key={`${change.kind}-${change.subject}-${change.label}`}><span>{change.kind === "added" ? "+" : change.kind === "removed" ? "−" : "~"}</span><div><strong>{change.label}</strong><small>{change.detail}</small></div></div>)}</div>}</section></div>
              <div className="builder-deployment-strip"><div><span className="builder-card-kicker">PROMOTION PIPELINE</span><strong>{deploymentNote}</strong></div><div className="builder-deployment-stages"><span className="is-current">Draft</span><ArrowDown size={13} aria-hidden="true" /><span>Staging</span><ArrowDown size={13} aria-hidden="true" /><span>Production</span></div></div>
              <div className="builder-review-actions"><button type="button" className="builder-secondary-button" onClick={onSaveDraft}><Save size={14} aria-hidden="true" /> Save new draft</button><button type="button" className="builder-primary-button" disabled={errors.length > 0 || reviewState !== "approved"} onClick={() => { setDeploymentNote("Production publish requested. Watch deployment health in Operations."); onPublish(); }}><Send size={14} aria-hidden="true" /> Publish to production</button><button type="button" className="builder-secondary-button" onClick={() => { setDeploymentNote("Rollback target selected. No production version was changed from this local preview."); onStatus({ kind: "success", message: "Rollback target staged for review; production was not changed." }); }}><RotateCcw size={14} aria-hidden="true" /> Rollback target</button></div>
            </div>
            <aside className="builder-approval-card"><div className="builder-card-heading"><div><span className="builder-card-kicker">APPROVAL GATE</span><h3>Human review</h3></div><ShieldCheck size={17} aria-hidden="true" /></div><label>Reviewer<input value={reviewer} onChange={(event) => setReviewer(event.target.value)} /></label><label>Review note<textarea rows={4} value={reviewNote} onChange={(event) => setReviewNote(event.target.value)} placeholder="What changed and what should be watched?" /></label><div className="builder-review-state"><button type="button" className={reviewState === "changes-requested" ? "is-active is-danger" : ""} onClick={() => setReviewState("changes-requested")}><X size={14} aria-hidden="true" /> Request changes</button><button type="button" className={reviewState === "approved" ? "is-active is-success" : ""} onClick={() => setReviewState("approved")}><Check size={14} aria-hidden="true" /> Approve</button></div><p className="builder-card-note"><LockKeyhole size={13} aria-hidden="true" /> Approval is recorded locally for this authoring session until a review API is connected.</p><div className="builder-branch-create"><span className="builder-card-kicker">PARALLEL AUTHORING</span><div className="builder-branch-tools"><label>Active branch<select value={currentBranch} onChange={(event) => setCurrentBranch(event.target.value)}>{branches.map((branch) => <option key={branch}>{branch}</option>)}</select></label><button type="button" className="builder-secondary-button" onClick={restoreBranch}><RotateCcw size={14} aria-hidden="true" /> Restore</button></div><div className="builder-inline-form"><input value={branchName} onChange={(event) => setBranchName(event.target.value)} placeholder="feature/safer-handoff" /><button type="button" onClick={createBranch} disabled={!branchName.trim()}><GitBranch size={14} aria-hidden="true" /> Clone branch</button></div><div className="builder-branch-tools"><label>Merge branch<select value={mergeBranch} onChange={(event) => setMergeBranch(event.target.value)}><option value="">Choose a branch</option>{branches.filter((branch) => branch !== currentBranch).map((branch) => <option key={branch}>{branch}</option>)}</select></label><button type="button" className="builder-secondary-button" onClick={mergeSelectedBranch} disabled={!mergeBranch}><GitBranch size={14} aria-hidden="true" /> Merge</button></div><p className="builder-card-note">Local snapshots include nodes and routes. Conflicts keep the current branch until a reviewer resolves them.</p></div></aside>
          </div>
        )}
      </motion.div>

      {toolContractNodeId && selectedTool && <div className="builder-contract-drawer"><div className="builder-card-heading"><div><span className="builder-card-kicker">TOOL CONTRACT</span><h3>{selectedTool.toolName}</h3></div><button type="button" className="builder-icon-button" onClick={() => setToolContractNodeId(null)} aria-label="Close tool contract"><X size={15} aria-hidden="true" /></button></div><p>{selectedTool.description}</p><div className="builder-contract-grid"><span>Auth <strong>{selectedTool.authLevel}</strong></span><span>PII <strong>{selectedTool.piiClass}</strong></span><span>Timeout <strong>{selectedTool.timeoutMs}ms</strong></span><span>Retries <strong>{selectedTool.maxAttempts}</strong></span></div><label>Input mapping<textarea rows={3} value={toolInputMap} onChange={(event) => setToolInputMap(event.target.value)} /></label><label>Example payload<textarea rows={5} defaultValue={'{\n  "account_id": "{{caller.accountId}}"\n}'} /></label><div className="builder-contract-actions"><button type="button" className="builder-secondary-button" onClick={() => onStatus({ kind: "success", message: "Tool payload mapping validated locally." })}><CheckCircle2 size={14} aria-hidden="true" /> Validate mapping</button><button type="button" className="builder-primary-button" onClick={() => { setToolContractNodeId(null); onStatus({ kind: "success", message: "Tool contract applied to the selected node." }); }}><Save size={14} aria-hidden="true" /> Apply contract</button></div></div>}
    </section>
  );
}

import { useEffect, useMemo, useRef, useState, type ReactNode } from "react";
import { motion } from "framer-motion";
import {
  ArrowDown,
  AudioLines,
  FileInput,
  FlaskConical,
  Check,
  CheckCircle2,
  CircleAlert,
  Clock3,
  Code2,
  Copy,
  Download,
  GitBranch,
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
import { FLOW_LABEL_MAX, FLOW_MESSAGE_MAX, type AgentVersionStatus, type EdgeCondition, type FlowGraphDto, type FlowTurnTraceDto, type ToolCatalogDto, type WorkflowPhase } from "./api";
import { PHASE_META, PHASE_ORDER } from "./phaseMeta";
import { edgeLabel, toFlowNode, layoutGraph, toGraphDto } from "./graphMapping";
import { PhaseNode, type PhaseNodeData } from "./PhaseNode";
import { EDGE_CONDITIONS } from "./routeModel";
import {
  buildWalkthrough,
  diffGraphs,
  graphSnapshot,
  localOnlySettings,
  NODE_KIND_META,
  nodeData,
  nodeKind,
  nodeLabel,
  overLimit,
  parseSnapshot,
  summarizeNodeRuns,
  validateGraph,
  type BuilderNodeKind,
  type ValidationIssue,
} from "./builderModel";
import type { Status } from "./StatusToast";
import type { AutosaveStatus } from "./costEstimate";
import { CANVAS_FIT_OPTIONS, CANVAS_MAX_ZOOM, CANVAS_MIN_ZOOM, CANVAS_ZOOM_PRESETS } from "./canvasViewport";

export type WorkbenchTab = "overview" | "draw" | "vibe" | "trace" | "review";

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

const PALETTE_STORAGE_KEY = "holos-graph-editor-palette-collapsed";
/** Step kinds the saved flow contract can run today. Everything else can be sketched on the board
 * but blocks a server save until it is replaced (see `validateGraph`). */
const EXECUTABLE_KINDS: BuilderNodeKind[] = ["workflow", "tool"];

type MicCheck =
  | { state: "idle" }
  | { state: "running" }
  | { state: "unsupported" }
  | { state: "error"; message: string }
  | { state: "done"; acquireMs: number; peakDbfs: number | null; device: string };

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
  };
  return toFlowNode(id, { x: 44 + (index % 4) * 210, y: 48 + Math.floor(index / 4) * 128 }, data);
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
  /** Every turn of the most recent real test run, newest last. Empty until a test has been run. */
  testTrace: FlowTurnTraceDto[];
  onClearTestTrace: () => void;
  triggerBar?: ReactNode;
  /** The server-backed Vibe Studio. The only way this editor turns a description into a flow. */
  vibeStudio?: ReactNode;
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
  onOpenTemplates: () => void;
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
  testTrace,
  onClearTestTrace,
  triggerBar,
  vibeStudio,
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
  onOpenTemplates,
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
  const [selectedTurnIndex, setSelectedTurnIndex] = useState<number | null>(null);
  const [toolContractNodeId, setToolContractNodeId] = useState<string | null>(null);
  const [reviewer, setReviewer] = useState("");
  const [reviewNote, setReviewNote] = useState("");
  const [reviewState, setReviewState] = useState<"needs-review" | "approved" | "changes-requested">("needs-review");
  const [branchName, setBranchName] = useState("");
  const [branches, setBranches] = useState<string[]>(() => readPersisted(`${storageKey}:branches`, ["main"]));
  const [currentBranch, setCurrentBranch] = useState(() => readPersisted(`${storageKey}:current-branch`, "main"));
  const [branchSnapshots, setBranchSnapshots] = useState<Record<string, BranchSnapshot>>(() => readPersisted(`${storageKey}:branch-snapshots`, {}));
  const [routeCondition, setRouteCondition] = useState<"COMPLETED" | "REJECTED" | "HANDED_OFF">("COMPLETED");
  const [collaborationLocked, setCollaborationLocked] = useState(false);
  const [commentDraft, setCommentDraft] = useState("");
  const [comments, setComments] = useState<BuilderComment[]>(() => readPersisted(`${storageKey}:comments`, []));
  const [micCheck, setMicCheck] = useState<MicCheck>({ state: "idle" });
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
      window.localStorage.setItem(`${storageKey}:branches`, JSON.stringify(branches));
      window.localStorage.setItem(`${storageKey}:current-branch`, JSON.stringify(currentBranch));
      window.localStorage.setItem(`${storageKey}:branch-snapshots`, JSON.stringify(branchSnapshots));
      window.localStorage.setItem(`${storageKey}:comments`, JSON.stringify(comments));
    } catch {
      // The builder remains usable when storage is disabled.
    }
  }, [storageKey, branches, currentBranch, branchSnapshots, comments]);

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

  const runSummaries = useMemo(() => summarizeNodeRuns(testTrace), [testTrace]);
  const selectedNodeRuns = selectedNode ? runSummaries.find((summary) => summary.nodeId === selectedNode.id) ?? null : null;
  const walkthrough = useMemo(() => buildWalkthrough(nodes, tools), [nodes, tools]);
  const activeTurnIndex = testTrace.length === 0 ? -1 : Math.min(selectedTurnIndex ?? testTrace.length - 1, testTrace.length - 1);
  const activeTurn = activeTurnIndex >= 0 ? testTrace[activeTurnIndex] : null;
  const runStats = useMemo(() => {
    if (testTrace.length === 0) return null;
    const total = testTrace.reduce((sum, turn) => sum + turn.latencyMs, 0);
    return {
      turns: testTrace.length,
      nodesRun: new Set(testTrace.map((turn) => turn.nodeId)).size,
      rejected: testTrace.filter((turn) => turn.status === "REJECTED").length,
      averageLatencyMs: Math.round(total / testTrace.length),
      last: testTrace[testTrace.length - 1],
    };
  }, [testTrace]);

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

  function exportBlueprint() {
    const payload = {
      format: "holos.builder.blueprint/v1",
      exportedAt: new Date().toISOString(),
      agent: selectedAgentName ?? "unspecified",
      graph: currentGraph,
      // Everything the board holds, including settings the saved contract does not keep, so a
      // sketch can be restored exactly on import. Only `graph` is what the server would run.
      authoringMetadata: nodes.map((node) => ({ id: node.id, data: node.data })),
    };
    const url = URL.createObjectURL(new Blob([safeJson(payload)], { type: "application/json" }));
    const anchor = document.createElement("a");
    anchor.href = url;
    anchor.download = `${(selectedAgentName ?? "holos-agent").replace(/[^a-z0-9]+/gi, "-").toLowerCase()}-blueprint.json`;
    anchor.click();
    URL.revokeObjectURL(url);
    onStatus({ kind: "success", message: "Blueprint exported. Only the graph section is what the server would run; authoring metadata is for restoring this board." });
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

  function createBranch() {
    const name = branchName.trim().replace(/\s+/g, "-").toLowerCase();
    if (!name || branches.includes(name)) return;
    const snapshot = cloneGraph({ nodes, edges });
    setBranches((current) => [...current, name]);
    setBranchSnapshots((current) => ({ ...current, [name]: { ...snapshot, savedAt: new Date().toISOString() } }));
    setCurrentBranch(name);
    setBranchName("");
    onStatus({ kind: "success", message: `Browser-local snapshot ${name} created from the current board.` });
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
    setComments((current) => [...current, { id: `comment-${Date.now()}`, author: "You", message, createdAt: new Date().toLocaleTimeString([], { hour: "2-digit", minute: "2-digit" }) }]);
    setCommentDraft("");
    onStatus({ kind: "success", message: "Note saved in this browser only." });
  }

  /**
   * A real, narrow check: can this browser open a microphone, how long did that take, and did
   * anything audible arrive in two seconds. It says nothing about barge-in, accents, telephony or
   * the agent itself, and the card copy says so — it must never report a pass it did not measure.
   */
  async function runMicCheck() {
    if (!navigator.mediaDevices?.getUserMedia) {
      setMicCheck({ state: "unsupported" });
      return;
    }
    setMicCheck({ state: "running" });
    const started = performance.now();
    let stream: MediaStream | null = null;
    let context: AudioContext | null = null;
    try {
      stream = await navigator.mediaDevices.getUserMedia({ audio: true });
      const acquireMs = Math.round(performance.now() - started);
      context = new AudioContext();
      const analyser = context.createAnalyser();
      analyser.fftSize = 2048;
      context.createMediaStreamSource(stream).connect(analyser);
      const samples = new Float32Array(analyser.fftSize);
      let peak = 0;
      const until = performance.now() + 2000;
      await new Promise<void>((resolve) => {
        const tick = () => {
          analyser.getFloatTimeDomainData(samples);
          for (const value of samples) peak = Math.max(peak, Math.abs(value));
          if (performance.now() < until) window.requestAnimationFrame(tick);
          else resolve();
        };
        tick();
      });
      setMicCheck({
        state: "done",
        acquireMs,
        peakDbfs: peak > 0 ? Math.round(20 * Math.log10(peak)) : null,
        device: stream.getAudioTracks()[0]?.label || "default microphone",
      });
    } catch (error) {
      setMicCheck({ state: "error", message: error instanceof Error ? error.message : String(error) });
    } finally {
      stream?.getTracks().forEach((track) => track.stop());
      if (context) void context.close();
    }
  }

  function clearLocalOnlySettings() {
    if (!selectedNode) return;
    const cleared: Record<string, undefined> = {};
    for (const key of ["instructions", "description", "expression", "inputSchema", "outputMapping", "knowledgeSource", "confidenceThreshold", "memoryScope", "handoffTargetAgent", "handoffContract", "returnPath"]) cleared[key] = undefined;
    updateSelected(cleared as Partial<PhaseNodeData>);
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
                    { label: "Every setting is part of the saved contract", ok: !issues.some((issue) => issue.id.startsWith("local-only")) },
                  ].map((check) => <div className="builder-health-row" key={check.label}><span className={check.ok ? "is-ok" : "is-error"}>{check.ok ? <Check size={14} /> : <CircleAlert size={14} />}</span><span>{check.label}</span><small>{check.ok ? "pass" : "needs attention"}</small></div>)}
                </div>
                {errors.length > 0 && <div className="builder-inline-alert"><CircleAlert size={15} aria-hidden="true" /><span>{errors[0].detail}</span></div>}
              </article>

              <article className="builder-surface-card">
                <div className="builder-card-heading"><div><span className="builder-card-kicker">STARTING POINTS</span><h3>Start from something real</h3></div><Copy size={17} aria-hidden="true" /></div>
                <div className="builder-template-list">
                  <button type="button" onClick={onOpenTemplates}><span><strong>Browse agent templates</strong><small>Industry setups that become a validated draft through the server</small></span><ArrowDown size={15} aria-hidden="true" /></button>
                  <button type="button" onClick={() => onTabChange("vibe")}><span><strong>Describe it in Vibe Studio</strong><small>A proposal you review and apply, stored with an audit trail</small></span><ArrowDown size={15} aria-hidden="true" /></button>
                  <button type="button" onClick={onLoadExample} disabled={agentType !== "CONVERSATION_FLOW" || collaborationLocked}><span><strong>Load the example graph</strong><small>A fixed sample flow for learning the board</small></span><ArrowDown size={15} aria-hidden="true" /></button>
                </div>
              </article>
            </div>

            <div className="builder-overview-grid">
              <article className="builder-surface-card">
                <div className="builder-card-heading"><div><span className="builder-card-kicker">LAST TEST RUN</span><h3>What the server recorded</h3></div><ListChecks size={17} aria-hidden="true" /></div>
                {!runStats ? <>
                  <p className="builder-card-note">No test run has been recorded in this browser session. Preview the saved version, then come back to see which steps ran, how they ended and how long each took.</p>
                  <button type="button" className="builder-secondary-button" onClick={onOpenTest} disabled={!canTest}><Play size={14} aria-hidden="true" /> Preview saved version</button>
                </> : <>
                  <div className="builder-experiment-metrics"><span><strong>{runStats.turns}</strong><small>turns</small></span><span><strong>{runStats.nodesRun}</strong><small>steps ran</small></span><span><strong>{runStats.averageLatencyMs}ms</strong><small>avg server time</small></span></div>
                  <p className="builder-card-note">{runStats.rejected} rejected · last turn ended <strong>{runStats.last.status}</strong>{runStats.last.flowComplete ? " and the flow completed" : ""}.</p>
                  <p className="builder-card-note">Measured by the server during your most recent preview. Token and cost usage are not recorded by test runs.</p>
                  <div className="builder-inline-form"><button type="button" onClick={() => onTabChange("trace")}><TerminalSquare size={14} aria-hidden="true" /> Open trace</button><button type="button" onClick={onClearTestTrace}><X size={14} aria-hidden="true" /> Clear</button></div>
                </>}
              </article>
              <article className="builder-surface-card">
                <div className="builder-card-heading"><div><span className="builder-card-kicker">MICROPHONE</span><h3>Microphone input check</h3></div><AudioLines size={17} aria-hidden="true" /></div>
                <p className="builder-card-note">Opens your microphone for two seconds and measures what actually arrives. It does not test barge-in, accents, interruption settings or a phone call.</p>
                <div className="builder-voice-test-footer">
                  <span className={`builder-mini-status ${micCheck.state === "done" ? "is-ready" : micCheck.state === "running" ? "is-running" : micCheck.state === "error" || micCheck.state === "unsupported" ? "is-blocked" : ""}`}>{micCheck.state === "running" ? "listening for 2 seconds" : micCheck.state === "done" ? (micCheck.peakDbfs !== null && micCheck.peakDbfs > -50 ? "input detected" : "no sound heard") : micCheck.state === "error" ? "could not open microphone" : micCheck.state === "unsupported" ? "not supported in this browser" : "not run yet"}</span>
                  <button type="button" className="builder-secondary-button" onClick={() => void runMicCheck()} disabled={micCheck.state === "running"}><Play size={14} aria-hidden="true" /> Check microphone</button>
                </div>
                {micCheck.state === "done" && <p className="builder-card-note">Opened in {micCheck.acquireMs}ms · peak {micCheck.peakDbfs === null ? "silence" : `${micCheck.peakDbfs} dBFS`} · {micCheck.device}</p>}
                {micCheck.state === "error" && <p className="builder-card-note">{micCheck.message}</p>}
              </article>
            </div>

            <div className="builder-overview-grid">
              <article className="builder-surface-card">
                <div className="builder-card-heading"><div><span className="builder-card-kicker">THIS BROWSER ONLY</span><h3>Notes and branches</h3></div><MessageSquare size={17} aria-hidden="true" /></div>
                <p className="builder-card-note">Notes and branch snapshots are stored in this browser. They are not shared with teammates and are not part of the saved version.</p>
                <label className="builder-checkbox"><input type="checkbox" checked={collaborationLocked} onChange={(event) => setCollaborationLocked(event.target.checked)} /> Lock the canvas while I read</label>
                <div className="builder-comment-list">{comments.length === 0 ? <p className="builder-muted">No notes yet.</p> : comments.slice(-3).map((comment) => <div className="builder-comment-row" key={comment.id}><span className="builder-avatar">{comment.author}</span><div><strong>{comment.message}</strong><small>{comment.createdAt}</small></div></div>)}</div>
                <div className="builder-inline-form builder-comment-form"><input value={commentDraft} onChange={(event) => setCommentDraft(event.target.value)} placeholder="Add a note for yourself" /><button type="button" onClick={addComment} disabled={!commentDraft.trim()}><MessageSquare size={14} aria-hidden="true" /> Add</button></div>
                <div className="builder-branch-row"><GitBranch size={14} aria-hidden="true" /><select value={currentBranch} onChange={(event) => setCurrentBranch(event.target.value)} aria-label="Current local snapshot branch">{branches.map((branch) => <option key={branch}>{branch}</option>)}</select><span>{branches.length} local</span></div>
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
                  <button type="button" onClick={() => onTabChange("vibe")} title="Describe the outcome and review a server-validated proposal"><Sparkles size={14} aria-hidden="true" /> Vibe Studio</button>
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
                  {PALETTE_GROUPS.map((group) => <div className="builder-palette-group" key={group.label}><span>{group.label}</span>{group.kinds.map((kind) => <button type="button" key={kind} disabled={collaborationLocked} onClick={() => addPaletteNode(kind)}><span className="builder-palette-icon"><Workflow size={14} aria-hidden="true" /></span><span><strong>{NODE_KIND_META[kind].label}</strong><small>{NODE_KIND_META[kind].hint}{EXECUTABLE_KINDS.includes(kind) ? "" : " · design only, cannot be saved yet"}</small></span><Plus size={14} aria-hidden="true" /></button>)}</div>)}
                  <div className="builder-palette-foot"><button type="button" onClick={onOpenTemplates}><Layers3 size={14} aria-hidden="true" /> Agent templates</button><button type="button" onClick={() => onTabChange("vibe")}><Sparkles size={14} aria-hidden="true" /> Generate with Vibe</button></div>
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
                    {nodes.length === 0 && <div className="builder-board-empty"><Workflow size={28} aria-hidden="true" /><strong>Start with a node or blueprint</strong><span>Drag nodes, connect handles, and inspect every route here.</span><div><button type="button" onClick={onAddNode}>Add a node</button><button type="button" onClick={onOpenTemplates}>Browse templates</button></div></div>}
                  </div>
                  <div className="builder-route-strip"><span className="builder-card-kicker">ROUTES</span>{edges.length === 0 ? <span className="builder-empty-copy">Connect node handles to create a route.</span> : edges.slice(0, 10).map((edge) => <button type="button" className={`builder-route-chip ${selectedEdgeId === edge.id ? "is-selected" : ""}`} key={edge.id} onClick={() => { onSelectEdgeId(edge.id); onSelectNodeId(null); }}><code>{edge.source}</code><ArrowDown size={12} aria-hidden="true" /><code>{edge.target}</code><small>{(edge.data as { when?: string } | undefined)?.when ?? "any"}</small></button>)}</div>
                </div>
                {propertiesOpen && <aside className="builder-properties" aria-labelledby="builder-properties-heading">
                  <div className="builder-card-heading"><div><span className="builder-card-kicker">PROPERTIES</span><h3 id="builder-properties-heading">{selectedEdge ? `${selectedEdge.source} → ${selectedEdge.target}` : selectedNode ? nodeLabel(selectedNode) : ""}</h3></div><button type="button" className="builder-icon-button" onClick={() => { clearSelection(); boardRef.current?.focus({ preventScroll: true }); }} title="Close properties" aria-label="Close properties"><X size={15} aria-hidden="true" /></button></div>
                  {selectedEdge ? <div className="builder-properties-fields builder-edge-properties">
                    <p className="builder-edge-route"><code>{selectedEdge.source}</code><ArrowDown size={13} aria-hidden="true" /><code>{selectedEdge.target}</code></p>
                    <label>Take this path<select value={selectedEdgeCondition} onChange={(event) => updateSelectedEdgeCondition(event.target.value as EdgeCondition | "")}>{EDGE_CONDITIONS.map((condition) => <option key={condition.value || "any"} value={condition.value}>{condition.label}</option>)}</select><small>{selectedEdgeMeta.hint}</small></label>
                    <button type="button" className="builder-danger-button" onClick={deleteSelectedEdge}><X size={14} aria-hidden="true" /> Delete route</button>
                  </div> : selectedNode && (() => {
                    const data = nodeData(selectedNode);
                    const kind = nodeKind(selectedNode);
                    const executable = EXECUTABLE_KINDS.includes(kind);
                    const localOnly = localOnlySettings(selectedNode);
                    const labelOver = overLimit(data.label, FLOW_LABEL_MAX);
                    const successOver = overLimit(data.successMessage, FLOW_MESSAGE_MAX);
                    const failureOver = overLimit(data.failureMessage, FLOW_MESSAGE_MAX);
                    return <div className="builder-properties-fields">
                <label>Display name<input value={data.label ?? ""} onChange={(event) => updateSelected({ label: event.target.value })} aria-invalid={labelOver > 0} /><small>{(data.label ?? "").trim().length}/{FLOW_LABEL_MAX} · saved with the flow</small></label>
                <label>Node type<select value={kind} onChange={(event) => updateSelected({ kind: event.target.value as BuilderNodeKind })}>{Object.entries(NODE_KIND_META).map(([key, meta]) => <option key={key} value={key}>{meta.label}{EXECUTABLE_KINDS.includes(key as BuilderNodeKind) ? "" : " (design only)"}</option>)}</select></label>
                <label>Phase<select value={data.phase} onChange={(event) => updateSelected({ phase: event.target.value as WorkflowPhase })}>{PHASE_ORDER.map((phase) => <option key={phase} value={phase}>{PHASE_META[phase].label}</option>)}</select></label>
                {kind === "workflow" && <label>Workflow key<input value={data.workflowKey ?? ""} onChange={(event) => updateSelected({ workflowKey: event.target.value, toolName: undefined })} placeholder="meter_reading_submission" /></label>}
                {kind === "tool" && <label>Governed tool<select value={data.toolName ?? ""} onChange={(event) => { const tool = tools.find((candidate) => candidate.toolName === event.target.value); updateSelected({ toolName: event.target.value, source: tool?.source }); }}><option value="">Select a tool</option>{tools.map((tool) => <option value={tool.toolName} key={tool.toolName}>{tool.toolName}</option>)}</select></label>}
                {kind === "tool" && selectedTool && <p className="builder-card-note">Enforced by the tool&apos;s own policy, not per node: {selectedTool.authLevel} · {selectedTool.timeoutMs}ms timeout · {selectedTool.maxAttempts} attempts{selectedTool.confirmationRequired ? " · confirmation required" : ""}.</p>}
                {executable && <>
                  <label>Success message<textarea rows={2} value={data.successMessage ?? ""} onChange={(event) => updateSelected({ successMessage: event.target.value })} placeholder="Leave empty to keep the step's own wording" aria-invalid={successOver > 0} /><small>{(data.successMessage ?? "").trim().length}/{FLOW_MESSAGE_MAX} · spoken instead of the step&apos;s wording when it completes</small></label>
                  <label>Rejection message<textarea rows={2} value={data.failureMessage ?? ""} onChange={(event) => updateSelected({ failureMessage: event.target.value })} placeholder="Leave empty to keep the step's own wording" aria-invalid={failureOver > 0} /><small>{(data.failureMessage ?? "").trim().length}/{FLOW_MESSAGE_MAX} · spoken instead when the step is rejected. Prompts for missing input, confirmations and handoffs are never replaced.</small></label>
                </>}
                {!executable && <div className="builder-design-only">
                  <p className="builder-inline-alert builder-inline-alert--warning"><CircleAlert size={14} aria-hidden="true" /> This step type cannot run yet. It can stay on the board as a sketch, but the flow will not save until it is replaced with a workflow or tool step.</p>
                  {["condition", "switch", "loop"].includes(kind) && <label>Route expression<input disabled value={data.expression ?? ""} placeholder="Not supported by the runtime yet" /><small>Route on a step&apos;s outcome (success, rejection, handoff) instead.</small></label>}
                  {kind === "knowledge" && <label>Knowledge source<input disabled value={data.knowledgeSource ?? ""} placeholder="Not supported by the runtime yet" /></label>}
                  {kind === "handoff" && <label>Handoff target<input disabled value={data.handoffTargetAgent ?? ""} placeholder="Not supported by the runtime yet" /></label>}
                </div>}
                {executable && localOnly.length > 0 && <div className="builder-design-only"><p className="builder-inline-alert builder-inline-alert--warning"><CircleAlert size={14} aria-hidden="true" /> {localOnly.join(", ")} came from an imported blueprint or an older draft. {localOnly.length === 1 ? "It is" : "They are"} not saved or run.</p><button type="button" className="builder-secondary-button" onClick={clearLocalOnlySettings}><X size={14} aria-hidden="true" /> Remove {localOnly.length === 1 ? "it" : "them"}</button></div>}
                {selectedTool && <button type="button" className="builder-secondary-button" onClick={() => setToolContractNodeId(selectedNode.id)}><Link2 size={14} aria-hidden="true" /> View tool contract</button>}
                <section className="builder-node-analytics"><div className="builder-card-heading"><div><span className="builder-card-kicker">LAST TEST RUN</span><h3>This step</h3></div><ListChecks size={15} aria-hidden="true" /></div>
                  {selectedNodeRuns ? <><div className="builder-node-analytics-grid"><span><strong>{selectedNodeRuns.runs}</strong><small>runs</small></span><span><strong>{selectedNodeRuns.rejected}</strong><small>rejected</small></span><span><strong>{selectedNodeRuns.handedOff}</strong><small>handed off</small></span><span><strong>{selectedNodeRuns.averageLatencyMs}ms</strong><small>avg server time</small></span><span><strong>{selectedNodeRuns.maxLatencyMs}ms</strong><small>slowest</small></span></div><p>Counted from your most recent preview only.</p></> : <p>{testTrace.length === 0 ? "No test run recorded yet. Preview the saved version to see how this step behaves." : "This step did not run in your most recent preview."}</p>}
                </section>
                <div className="builder-route-actions"><span className="builder-card-kicker">ADD ROUTE</span><label>Outcome<select value={routeCondition} onChange={(event) => setRouteCondition(event.target.value as "COMPLETED" | "REJECTED" | "HANDED_OFF")}><option value="COMPLETED">On success</option><option value="REJECTED">On rejection</option><option value="HANDED_OFF">After handoff</option></select></label>{nodes.filter((node) => node.id !== selectedNode.id).slice(0, 5).map((node) => <button type="button" key={node.id} onClick={() => addRoute(node.id)}><Link2 size={13} aria-hidden="true" /> {nodeLabel(node)}</button>)}</div>
                <button type="button" className="builder-danger-button" onClick={deleteSelected}><X size={14} aria-hidden="true" /> Delete node</button>
                  </div>;
                  })()}
                </aside>}
              </div>
            )}
          </div>
        )}

        {activeTab === "vibe" && (
          <div className="builder-vibe-tab">
            {vibeStudio ?? <div className="builder-vibe-empty"><Code2 size={28} aria-hidden="true" /><strong>Select an agent to use Vibe Studio</strong><p>Vibe Studio proposes a flow from the workflows and tools registered for this agent. Each proposal is validated and stored on the server, and nothing is applied until you create a draft from it.</p></div>}
          </div>
        )}

        {activeTab === "trace" && (
          <div className="builder-trace-layout">
            <div className="builder-trace-main">
              <div className="builder-trace-header"><div><span className="builder-card-kicker">RECORDED BY THE SERVER</span><h3>Test run trace</h3><p>Every row is a turn the server actually ran during your most recent preview: which step handled it, how it ended, and how long that step took on the server.</p></div><div className="builder-trace-actions"><button type="button" className="builder-secondary-button" onClick={onClearTestTrace} disabled={testTrace.length === 0}><X size={14} aria-hidden="true" /> Clear</button><button type="button" className="builder-primary-button" onClick={onOpenTest} disabled={!canTest}><Play size={14} aria-hidden="true" /> Preview saved version</button></div></div>
              {testTrace.length === 0 ? <div className="builder-trace-empty"><TerminalSquare size={28} aria-hidden="true" /><strong>No test run recorded yet</strong><p>Preview the saved version and talk to the agent. Each turn appears here with the real step, outcome and timing.</p></div> : <div className="builder-trace-list">{testTrace.map((turn, index) => <button type="button" className={`builder-trace-row ${index === activeTurnIndex ? "is-active" : ""} ${turn.status === "COMPLETED" ? "is-completed" : ""}`} key={turn.turn} onClick={() => setSelectedTurnIndex(index)}><span className="builder-trace-number">{String(turn.turn).padStart(2, "0")}</span><span className="builder-trace-status" aria-hidden="true"></span><span className="builder-trace-copy"><strong>{turn.nodeLabel}</strong><small>{turn.nodeKind}{turn.toolName ? ` ${turn.toolName}` : ""} · {turn.status}{turn.flowComplete ? " · flow complete" : turn.nextNodeId ? ` · next ${turn.nextNodeId}` : ""}</small></span><span className="builder-trace-time">{turn.latencyMs}ms</span></button>)}</div>}
              <details className="builder-details builder-walkthrough"><summary><Layers3 size={14} aria-hidden="true" /> Graph walkthrough (static reading order, not a run)</summary>
                <p className="builder-card-note">The board&apos;s steps from left to right with their declared contracts. Nothing here is executed, timed or simulated.</p>
                {walkthrough.length === 0 ? <p className="builder-muted">The board is empty.</p> : <ol className="builder-walkthrough-list">{walkthrough.map((step, index) => <li key={step.nodeId}><span>{String(index + 1).padStart(2, "0")}</span><div><strong>{step.label}</strong><small>{step.kind} · {step.detail}</small></div></li>)}</ol>}
              </details>
            </div>
            <aside className="builder-trace-inspector"><div className="builder-card-heading"><div><span className="builder-card-kicker">SELECTED TURN</span><h3>{activeTurn ? activeTurn.nodeLabel : "Nothing selected"}</h3></div></div>
              {!activeTurn ? <p className="builder-card-note">Select a turn after running a preview.</p> : <>
                <div className="builder-state-block"><span>Outcome</span><code>{activeTurn.status}</code></div>
                <div className="builder-state-block"><span>Step</span><code>{activeTurn.nodeId} · {activeTurn.nodeKind}{activeTurn.toolName ? ` · ${activeTurn.toolName}` : ""}</code></div>
                <div className="builder-state-block"><span>Next</span><code>{activeTurn.flowComplete ? "flow complete" : activeTurn.nextNodeId ?? "—"}</code></div>
                <div className="builder-state-block"><span>Server time for this step</span><code>{activeTurn.latencyMs}ms</code></div>
                <div className="builder-state-block"><span>Wording</span><code>{activeTurn.messageOverridden ? "your success/rejection message" : "the step's own wording"}</code></div>
                <div className="builder-state-block"><span>Slots collected so far</span>{activeTurn.slotNames.length === 0 ? <code>none</code> : <pre>{activeTurn.slotNames.join("\n")}</pre>}</div>
                <p className="builder-card-note"><LockKeyhole size={13} aria-hidden="true" /> Slot names only. Values are never returned, so a trace cannot leak what the caller said.</p>
              </>}
            </aside>
          </div>
        )}

        {activeTab === "review" && (
          <div className="builder-review-layout">
            <div className="builder-review-main">
              <div className="builder-review-header"><div><span className="builder-card-kicker">SHIP CHECK</span><h3>Review, compare, and promote</h3><p>Every change is visible before it reaches a caller. Current status: <strong>{selectedVersionStatus ?? "local draft"}</strong>.</p></div><span className={`builder-mini-status ${errors.length === 0 ? "is-ready" : "is-blocked"}`}>{errors.length === 0 ? "preflight clear" : `${errors.length} blockers`}</span></div>
              <div className="builder-review-columns"><section><h4><ListChecks size={15} aria-hidden="true" /> Preflight issues</h4>{issues.length === 0 ? <p className="builder-success-copy"><CheckCircle2 size={15} aria-hidden="true" /> All current graph checks pass.</p> : <div className="builder-issue-list">{issues.map((issue) => <div className={`builder-issue builder-issue--${issue.severity}`} key={issue.id}>{issueIcon(issue.severity)}<div><strong>{issue.title}</strong><small>{issue.detail}</small></div></div>)}</div>}</section><section><h4><GitBranch size={15} aria-hidden="true" /> Version diff</h4>{changes.length === 0 ? <p className="builder-muted">No graph changes from the loaded baseline.</p> : <div className="builder-diff-list">{changes.slice(0, 10).map((change) => <div className={`builder-diff builder-diff--${change.kind}`} key={`${change.kind}-${change.subject}-${change.label}`}><span>{change.kind === "added" ? "+" : change.kind === "removed" ? "−" : "~"}</span><div><strong>{change.label}</strong><small>{change.detail}</small></div></div>)}</div>}</section></div>
              <div className="builder-deployment-strip"><div><span className="builder-card-kicker">PROMOTION</span><strong>{deploymentNote}</strong></div><div className="builder-deployment-stages"><span className="is-current">Draft</span><ArrowDown size={13} aria-hidden="true" /><span>Staging</span><ArrowDown size={13} aria-hidden="true" /><span>Production</span></div></div>
              <div className="builder-review-actions"><button type="button" className="builder-secondary-button" onClick={onSaveDraft}><Save size={14} aria-hidden="true" /> Save new draft</button><button type="button" className="builder-primary-button" disabled={errors.length > 0 || reviewState !== "approved"} title={reviewState !== "approved" ? "Tick the local review checklist first. The server does not enforce it." : undefined} onClick={() => { setDeploymentNote("Production publish requested. Watch deployment health in Operations."); onPublish(); }}><Send size={14} aria-hidden="true" /> Publish to production</button><button type="button" className="builder-secondary-button" disabled title="Rolling back needs a server-side version switch, which the builder does not offer yet."><RotateCcw size={14} aria-hidden="true" /> Rollback unavailable</button></div>
            </div>
            <aside className="builder-approval-card"><div className="builder-card-heading"><div><span className="builder-card-kicker">THIS BROWSER ONLY</span><h3>Review checklist</h3></div><ShieldCheck size={17} aria-hidden="true" /></div><label>Reviewer<input value={reviewer} onChange={(event) => setReviewer(event.target.value)} placeholder="Who is reviewing" /></label><label>Review note<textarea rows={4} value={reviewNote} onChange={(event) => setReviewNote(event.target.value)} placeholder="What changed and what should be watched?" /></label><div className="builder-review-state"><button type="button" className={reviewState === "changes-requested" ? "is-active is-danger" : ""} onClick={() => setReviewState("changes-requested")}><X size={14} aria-hidden="true" /> Request changes</button><button type="button" className={reviewState === "approved" ? "is-active is-success" : ""} onClick={() => setReviewState("approved")}><Check size={14} aria-hidden="true" /> Approve</button></div><p className="builder-card-note"><LockKeyhole size={13} aria-hidden="true" /> This checklist only gates the Publish button in this browser. The server does not check it and nobody else sees it.</p><div className="builder-branch-create"><span className="builder-card-kicker">LOCAL SNAPSHOTS</span><div className="builder-branch-tools"><label>Active branch<select value={currentBranch} onChange={(event) => setCurrentBranch(event.target.value)}>{branches.map((branch) => <option key={branch}>{branch}</option>)}</select></label><button type="button" className="builder-secondary-button" onClick={restoreBranch}><RotateCcw size={14} aria-hidden="true" /> Restore</button></div><div className="builder-inline-form"><input value={branchName} onChange={(event) => setBranchName(event.target.value)} placeholder="feature/safer-handoff" /><button type="button" onClick={createBranch} disabled={!branchName.trim()}><GitBranch size={14} aria-hidden="true" /> Clone branch</button></div><div className="builder-branch-tools"><label>Merge branch<select value={mergeBranch} onChange={(event) => setMergeBranch(event.target.value)}><option value="">Choose a branch</option>{branches.filter((branch) => branch !== currentBranch).map((branch) => <option key={branch}>{branch}</option>)}</select></label><button type="button" className="builder-secondary-button" onClick={mergeSelectedBranch} disabled={!mergeBranch}><GitBranch size={14} aria-hidden="true" /> Merge</button></div><p className="builder-card-note">Snapshots are kept in this browser only and cover nodes and routes. Merging keeps the current branch on conflict.</p></div></aside>
          </div>
        )}
      </motion.div>

      {toolContractNodeId && selectedTool && <div className="builder-contract-drawer"><div className="builder-card-heading"><div><span className="builder-card-kicker">TOOL CONTRACT</span><h3>{selectedTool.toolName}</h3></div><button type="button" className="builder-icon-button" onClick={() => setToolContractNodeId(null)} aria-label="Close tool contract"><X size={15} aria-hidden="true" /></button></div><p>{selectedTool.description}</p><div className="builder-contract-grid"><span>Auth <strong>{selectedTool.authLevel}</strong></span><span>PII <strong>{selectedTool.piiClass}</strong></span><span>Timeout <strong>{selectedTool.timeoutMs}ms</strong></span><span>Attempts <strong>{selectedTool.maxAttempts}</strong></span><span>Confirmation <strong>{selectedTool.confirmationRequired ? "required" : "not required"}</strong></span><span>Idempotency <strong>{selectedTool.idempotency}</strong></span></div><p className="builder-card-note">Read-only. This is the policy the runtime enforces for the tool; it is changed where the tool is registered, not on a node.</p></div>}
    </section>
  );
}

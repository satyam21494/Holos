import { useCallback, useEffect, useMemo, useRef, useState } from "react";
import {
  Background,
  Controls,
  MiniMap,
  ReactFlow,
  ReactFlowProvider,
  addEdge,
  applyEdgeChanges,
  applyNodeChanges,
  useReactFlow,
  type Connection,
  type Edge,
  type EdgeChange,
  type Node,
  type NodeChange,
} from "@xyflow/react";
import { AnimatePresence } from "framer-motion";
import {
  AudioLines,
  FileInput,
  FlaskConical,
  Keyboard,
  Maximize2,
  MoreHorizontal,
  PanelLeftClose,
  PanelLeftOpen,
  Plus,
  Sparkles,
  WandSparkles,
} from "lucide-react";
import {
  ApiError,
  createCustomTool,
  createAgent,
  createConversationFlowVersion,
  createSinglePromptVersion,
  fetchModelCatalog,
  getVersion,
  listAgentTools,
  listAgents,
  listTools,
  listVersions,
  publishVersion,
  promoteVersion,
  updateDraftVersion,
  type AgentDefinitionDto,
  type AgentToolDto,
  type AgentVersionDto,
  type AgentVersionStatus,
  type CustomToolCreateRequest,
  type DataRetentionPolicy,
  type EdgeCondition,
  type ModelCatalogEntryDto,
  type PiiHandling,
  type ToolCatalogDto,
  type WhoSpeaksFirst,
  type WorkflowPhase,
} from "./api";
import { PhaseNode, type PhaseNodeData } from "./PhaseNode";
import { edgeLabel, layoutGraph, toFlowNode, toGraphDto } from "./graphMapping";
import { EdgeInspector } from "./EdgeInspector";
import { TriggerBar } from "./TriggerBar";
import { PHASE_META } from "./phaseMeta";
import { EXAMPLE_GRAPH } from "./exampleGraph";
import { AgentSidebar, type DynamicVariableRow } from "./AgentSidebar";
import { NodeInspector } from "./NodeInspector";
import { TestPanel } from "./TestPanel";
import { SimulationPanel } from "./SimulationPanel";
import { StatusToast, type Status } from "./StatusToast";
import { OnboardingOverlay } from "./OnboardingOverlay";
import { ShortcutsModal } from "./ShortcutsModal";
import { VibeStudioPanel } from "./VibeStudioPanel";
import type { AutosaveStatus } from "./costEstimate";

const ONBOARDING_KEY = "holos-graph-editor-onboarded";
const SIDEBAR_STORAGE_KEY = "holos-graph-editor-sidebar-collapsed";
const NODE_TYPES = { phaseNode: PhaseNode };
const DEFAULT_PHASE: WorkflowPhase = "INTAKE";

let nextNodeSeq = 1;

/**
 * Stage 5's graph editor. "Save" always creates a new draft version — {@code AgentVersion} has no
 * in-place edit, by design, so there is no "save this version" action, only "author a new one"
 * (see {@code AgentController}'s own javadoc). Node layout now IS persisted — {@code FlowNode}
 * carries x/y — so an arrangement survives a save/load round trip instead of being re-laid left to
 * right and discarded. "Tidy layout" remains as an explicit action for when you want that reset.
 * Edges carry a {@code when} condition, so a node can fan out by result status.
 */
function GraphEditorAppInner() {
  const [nodes, setNodes] = useState<Node[]>([]);
  const [edges, setEdges] = useState<Edge[]>([]);
  // Which node's inspector is open — deliberately its own state, not driven by XyFlow's native
  // Node.selected. XyFlow treats any click outside the pane (a toolbar button, for instance) as
  // a deselect that fires right after React re-renders, so a node marked `selected: true` by
  // addNode() got silently unselected the instant that click's native event bubbled to
  // document — confirmed live, not a hypothetical. See PhaseNodeData.isOpen's own comment.
  const [inspectorNodeId, setInspectorNodeId] = useState<string | null>(null);
  // Same reasoning as inspectorNodeId: XyFlow's own selection is cleared by any click outside the
  // pane, so which edge is being edited needs state a toolbar click cannot wipe.
  const [inspectorEdgeId, setInspectorEdgeId] = useState<string | null>(null);

  const [tenantId, setTenantId] = useState("");
  const [agents, setAgents] = useState<AgentDefinitionDto[]>([]);
  const [agentId, setAgentId] = useState("");
  const [versions, setVersions] = useState<AgentVersionDto[]>([]);
  const [versionId, setVersionId] = useState("");
  const [agentType, setAgentType] = useState<"SINGLE_PROMPT" | "CONVERSATION_FLOW">("CONVERSATION_FLOW");
  const [promptText, setPromptText] = useState("");
  const [availableTools, setAvailableTools] = useState<AgentToolDto[]>([]);
  const [tools, setTools] = useState<ToolCatalogDto[]>([]);
  // Not tenant-scoped, so fetched once on mount below rather than alongside per-tenant loads like
  // `tools` above. Null (not []) while unresolved -- ModelSelect tells that apart from "loaded, empty".
  const [modelCatalog, setModelCatalog] = useState<ModelCatalogEntryDto[] | null>(null);
  const [toolBindings, setToolBindings] = useState<string[]>([]);

  const [customToolForm, setCustomToolForm] = useState<CustomToolCreateRequest>({
    toolName: "",
    description: "",
    industries: [],
    endpointUrl: "https://api.example.com/holos/tool",
    requestSchemaJson: '{"type":"object","properties":{}}',
    authLevel: "VERIFIED",
    piiClass: "NONE",
    idempotency: "READ_ONLY",
    confirmationRequired: false,
    timeoutMs: 5000,
    maxAttempts: 2,
  });

  const [newAgentName, setNewAgentName] = useState("");
  const [newAgentIndustry, setNewAgentIndustry] = useState("");

  // Authored on the version, not edited in place — a new draft is what changing any of these
  // means, the same as changing the graph itself. Blank = platform default for the tenant's
  // market; see AgentVoiceConfig.UNSET.
  const [voiceId, setVoiceId] = useState("");
  const [languageCode, setLanguageCode] = useState("");
  const [llmModel, setLlmModel] = useState("");

  // Behavior/compliance config — same "blank/unset = workspace default" convention as the voice
  // fields above. Unlike voice, these autosave onto the loaded DRAFT rather than requiring an
  // explicit "save as new draft" click; see the autosave effect below.
  const [welcomeMessage, setWelcomeMessage] = useState("");
  const [whoSpeaksFirst, setWhoSpeaksFirst] = useState<WhoSpeaksFirst | "">("");
  const [pauseBeforeSpeakingMs, setPauseBeforeSpeakingMs] = useState("");
  const [interruptionSensitivity, setInterruptionSensitivity] = useState("");
  const [reminderIntervalSeconds, setReminderIntervalSeconds] = useState("");
  const [reminderCount, setReminderCount] = useState("");
  const [voicemailDetectionEnabled, setVoicemailDetectionEnabled] = useState(false);
  const [ivrHangupEnabled, setIvrHangupEnabled] = useState(false);
  const [dataRetentionPolicy, setDataRetentionPolicy] = useState<DataRetentionPolicy | "">("");
  const [piiHandling, setPiiHandling] = useState<PiiHandling | "">("");
  const [dynamicVariables, setDynamicVariables] = useState<DynamicVariableRow[]>([]);
  const [autosaveStatus, setAutosaveStatus] = useState<AutosaveStatus>("idle");
  // Autosave is disarmed until a version has actually been loaded — otherwise the initial (empty)
  // state of every field above would itself register as a "change" the instant a version loads.
  const autosaveArmed = useRef(false);

  const [promoteTarget, setPromoteTarget] = useState<AgentVersionStatus>("STAGING");
  const [promotedBy, setPromotedBy] = useState("");

  const [sidebarCollapsed, setSidebarCollapsed] = useState(
    () => typeof window !== "undefined" && window.localStorage.getItem(SIDEBAR_STORAGE_KEY) === "1",
  );
  const [showShortcuts, setShowShortcuts] = useState(false);
  const [showTestPanel, setShowTestPanel] = useState(false);
  const [showSimulationPanel, setShowSimulationPanel] = useState(false);
  const [showVibeStudio, setShowVibeStudio] = useState(false);
  const [showOnboarding, setShowOnboarding] = useState(
    () => typeof window !== "undefined" && window.localStorage.getItem(ONBOARDING_KEY) !== "1",
  );

  const [status, setStatus] = useState<Status>({ kind: "idle", message: "" });

  const { fitView } = useReactFlow();
  const canvasRef = useRef<HTMLDivElement | null>(null);

  useEffect(() => {
    window.localStorage.setItem(SIDEBAR_STORAGE_KEY, sidebarCollapsed ? "1" : "0");
  }, [sidebarCollapsed]);

  const selectedAgent = useMemo(() => agents.find((a) => a.agentId === agentId), [agents, agentId]);
  const selectedVersion = useMemo(
    () => versions.find((v) => v.versionId === versionId),
    [versions, versionId],
  );
  const inspectorNode = useMemo(() => nodes.find((n) => n.id === inspectorNodeId) ?? null, [nodes, inspectorNodeId]);
  const inspectorEdge = useMemo(() => edges.find((e) => e.id === inspectorEdgeId) ?? null, [edges, inspectorEdgeId]);
  // The array actually handed to <ReactFlow>: isOpen is a render-time projection, not part of
  // the canonical node data saved to the server (handleSaveAsNewVersion reads phase/workflowKey
  // off the un-projected `nodes` state directly).
  const canvasNodes = useMemo(
    () => nodes.map((node) => ({ ...node, data: { ...node.data, isOpen: node.id === inspectorNodeId } })),
    [nodes, inspectorNodeId],
  );

  const behaviorConfigDto = useCallback(
    () => ({
      welcomeMessage: welcomeMessage.trim() || null,
      whoSpeaksFirst: whoSpeaksFirst || null,
      pauseBeforeSpeakingMs: pauseBeforeSpeakingMs.trim() === "" ? null : Number(pauseBeforeSpeakingMs),
      interruptionSensitivity: interruptionSensitivity.trim() === "" ? null : Number(interruptionSensitivity),
      reminderIntervalSeconds: reminderIntervalSeconds.trim() === "" ? null : Number(reminderIntervalSeconds),
      reminderCount: reminderCount.trim() === "" ? null : Number(reminderCount),
      voicemailDetectionEnabled,
      ivrHangupEnabled,
      dataRetentionPolicy: dataRetentionPolicy || null,
      piiHandling: piiHandling || null,
    }),
    [
      welcomeMessage,
      whoSpeaksFirst,
      pauseBeforeSpeakingMs,
      interruptionSensitivity,
      reminderIntervalSeconds,
      reminderCount,
      voicemailDetectionEnabled,
      ivrHangupEnabled,
      dataRetentionPolicy,
      piiHandling,
    ],
  );

  const dynamicVariablesRecord = useCallback((): Record<string, string> => {
    const record: Record<string, string> = {};
    for (const row of dynamicVariables) {
      if (row.key.trim()) {
        record[row.key.trim()] = row.value;
      }
    }
    return record;
  }, [dynamicVariables]);

  const dismissOnboarding = useCallback(() => {
    setShowOnboarding(false);
    try {
      window.localStorage.setItem(ONBOARDING_KEY, "1");
    } catch {
      // Private browsing / storage disabled — the overlay just reappears next visit, harmless.
    }
  }, []);

  const loadExample = useCallback(() => {
    const laid = layoutGraph(EXAMPLE_GRAPH);
    setNodes(laid.nodes);
    setEdges(laid.edges);
    setInspectorNodeId(null);
    setStatus({
      kind: "success",
      message: "Loaded the example graph — this is only on the canvas, nothing has been saved yet.",
    });
    dismissOnboarding();
  }, [dismissOnboarding]);

  const onNodesChange = useCallback(
    (changes: NodeChange[]) => setNodes((current) => applyNodeChanges(changes, current)),
    [],
  );
  const onEdgesChange = useCallback(
    (changes: EdgeChange[]) => setEdges((current) => applyEdgeChanges(changes, current)),
    [],
  );
  const onConnect = useCallback(
    (connection: Connection) =>
      setEdges((current) =>
        addEdge({ ...connection, data: { when: null }, label: undefined }, current),
      ),
    [],
  );

  const onEdgeClick = useCallback((_: unknown, edge: Edge) => {
    setInspectorEdgeId(edge.id);
    setInspectorNodeId(null);
  }, []);

  const updateInspectorEdgeCondition = useCallback(
    (next: EdgeCondition | "") => {
      const when = next === "" ? null : next;
      setEdges((current) =>
        current.map((edge) =>
          edge.id === inspectorEdgeId
            ? { ...edge, data: { ...edge.data, when }, label: edgeLabel(when) }
            : edge,
        ),
      );
    },
    [inspectorEdgeId],
  );

  const deleteInspectorEdge = useCallback(() => {
    if (!inspectorEdgeId) return;
    setEdges((current) => current.filter((edge) => edge.id !== inspectorEdgeId));
    setInspectorEdgeId(null);
  }, [inspectorEdgeId]);
  const addNode = useCallback(() => {
    const id = `node-${nextNodeSeq++}`;
    const index = nodes.length;
    const node = toFlowNode(id, { x: 40 + 260 * index, y: 80 }, { phase: DEFAULT_PHASE, workflowKey: "" });
    setNodes((current) => [...current, node]);
    setInspectorNodeId(id);
  }, [nodes.length]);

  const onNodeClick = useCallback((_: unknown, node: Node) => {
    setInspectorNodeId(node.id);
    setInspectorEdgeId(null);
  }, []);
  const onPaneClick = useCallback(() => {
    setInspectorNodeId(null);
    setInspectorEdgeId(null);
  }, []);

  const updateInspectorNodeData = useCallback(
    (next: PhaseNodeData) => {
      setNodes((current) =>
        current.map((node) => (node.id === inspectorNodeId ? { ...node, data: next } : node)),
      );
    },
    [inspectorNodeId],
  );

  const deleteInspectorNode = useCallback(() => {
    if (!inspectorNodeId) {
      return;
    }
    setNodes((current) => current.filter((node) => node.id !== inspectorNodeId));
    setEdges((current) => current.filter((edge) => edge.source !== inspectorNodeId && edge.target !== inspectorNodeId));
    setInspectorNodeId(null);
  }, [inspectorNodeId]);

  const addToolNode = useCallback((tool: ToolCatalogDto) => {
    const baseId = `tool-${tool.toolName.replace(/[^a-zA-Z0-9-_]/g, "-")}`;
    let id = baseId;
    let suffix = 2;
    while (nodes.some((node) => node.id === id)) {
      id = `${baseId}-${suffix++}`;
    }
    const index = nodes.length;
    setNodes((current) => [
      ...current,
      toFlowNode(id, { x: 40 + 260 * index, y: 80 }, {
        phase: tool.confirmationRequired ? "CONFIRMATION" : "ACTION",
        toolName: tool.toolName,
        source: tool.source,
        description: tool.description,
      }),
    ]);
    setInspectorNodeId(id);
    setStatus({ kind: "success", message: `${tool.toolName} added as a governed tool node.` });
  }, [nodes]);

  const closeInspector = useCallback(() => setInspectorNodeId(null), []);

  const tidyLayout = useCallback(() => {
    setNodes((current) => current.map((node, index) => ({ ...node, position: { x: 40 + 260 * index, y: 80 } })));
    window.requestAnimationFrame(() => fitView({ duration: 300 }));
  }, [fitView]);

  const handleListAgents = useCallback(async () => {
    if (!tenantId.trim()) {
      setStatus({ kind: "error", message: "Enter a tenant id first." });
      return;
    }
    setStatus({ kind: "busy", message: "Loading agents…" });
    try {
      const [result, availableTools] = await Promise.all([
        listAgents(tenantId.trim()),
        listTools(tenantId.trim()),
      ]);
      setAgents(result);
      setTools(availableTools);
      setAgentId("");
      setVersions([]);
      setVersionId("");
      setAvailableTools([]);
      setToolBindings([]);
      setStatus({ kind: "success", message: `Found ${result.length} agent(s) for ${tenantId.trim()}.` });
    } catch (error) {
      setStatus({ kind: "error", message: error instanceof ApiError ? error.message : String(error) });
    }
  }, [tenantId]);

  const handleRefreshTools = useCallback(async () => {
    if (!tenantId.trim()) {
      setStatus({ kind: "error", message: "Enter a tenant id before loading tools." });
      return;
    }
    setStatus({ kind: "busy", message: "Loading functions and custom tools…" });
    try {
      const result = await listTools(tenantId.trim());
      setTools(result);
      setStatus({ kind: "success", message: `Loaded ${result.length} governed tool(s).` });
    } catch (error) {
      setStatus({ kind: "error", message: error instanceof ApiError ? error.message : String(error) });
    }
  }, [tenantId]);

  const handleRegisterCustomTool = useCallback(async () => {
    if (!tenantId.trim()) {
      setStatus({ kind: "error", message: "Enter a tenant id before registering a custom tool." });
      return;
    }
    if (!customToolForm.toolName.trim() || !customToolForm.description.trim()) {
      setStatus({ kind: "error", message: "Custom tool name and description are required." });
      return;
    }
    setStatus({ kind: "busy", message: "Registering custom tool…" });
    try {
      const created = await createCustomTool(tenantId.trim(), {
        ...customToolForm,
        toolName: customToolForm.toolName.trim(),
        description: customToolForm.description.trim(),
        endpointUrl: customToolForm.endpointUrl.trim(),
      });
      setTools((current) => [...current, created].sort((a, b) => {
        const sourceOrder = a.source.localeCompare(b.source);
        return sourceOrder || a.toolName.localeCompare(b.toolName);
      }));
      setCustomToolForm((current) => ({ ...current, toolName: "", description: "" }));
      setStatus({ kind: "success", message: `${created.toolName} registered and ready to add to the graph.` });
    } catch (error) {
      setStatus({ kind: "error", message: error instanceof ApiError ? error.message : String(error) });
    }
  }, [tenantId, customToolForm]);

  const handleCreateAgent = useCallback(async () => {
    if (!tenantId.trim() || !newAgentName.trim() || !newAgentIndustry.trim()) {
      setStatus({ kind: "error", message: "Tenant id, agent name, and industry are all required." });
      return;
    }
    setStatus({ kind: "busy", message: "Creating agent…" });
    try {
      const created = await createAgent(tenantId.trim(), newAgentName.trim(), newAgentIndustry.trim());
      setAgents((current) => [...current, created]);
      setAgentId(created.agentId);
      setNewAgentName("");
      setNewAgentIndustry("");
      setStatus({ kind: "success", message: `Created agent ${created.agentId}.` });
    } catch (error) {
      setStatus({ kind: "error", message: error instanceof ApiError ? error.message : String(error) });
    }
  }, [tenantId, newAgentName, newAgentIndustry]);

  const handleSelectAgent = useCallback(
    async (selected: string) => {
      setAgentId(selected);
      setVersions([]);
      setVersionId("");
      setAvailableTools([]);
      setToolBindings([]);
      if (!selected) {
        return;
      }
      setStatus({ kind: "busy", message: "Loading versions and tools…" });
      try {
        const [result, tools] = await Promise.all([
          listVersions(tenantId.trim(), selected),
          listAgentTools(tenantId.trim(), selected),
        ]);
        setVersions(result);
        setAvailableTools(tools);
        setStatus({ kind: "success", message: `Found ${result.length} version(s) and ${tools.length} tool(s).` });
      } catch (error) {
        setStatus({ kind: "error", message: error instanceof ApiError ? error.message : String(error) });
      }
    },
    [tenantId],
  );

  const hydrateVersion = useCallback((version: AgentVersionDto) => {
    autosaveArmed.current = false;
    setAgentType(version.agentType);
    setPromptText(version.promptText ?? "");
    if (version.agentType === "CONVERSATION_FLOW" && version.graph) {
      const laid = layoutGraph(version.graph);
      setNodes(laid.nodes.map((node) => {
        const data = node.data as unknown as PhaseNodeData;
        if (!data.toolName) {
          return node;
        }
        const tool = tools.find((candidate) => candidate.toolName === data.toolName);
        return tool
          ? { ...node, data: { ...data, source: tool.source, description: tool.description } }
          : node;
      }));
      setEdges(laid.edges);
    } else {
      setNodes([]);
      setEdges([]);
    }
    setInspectorNodeId(null);
    setInspectorEdgeId(null);
    setVoiceId(version.voiceId ?? "");
    setLanguageCode(version.languageCode ?? "");
    setLlmModel(version.llmModel ?? "");
    setWelcomeMessage(version.welcomeMessage ?? "");
    setWhoSpeaksFirst(version.whoSpeaksFirst ?? "");
    setPauseBeforeSpeakingMs(version.pauseBeforeSpeakingMs != null ? String(version.pauseBeforeSpeakingMs) : "");
    setInterruptionSensitivity(version.interruptionSensitivity != null ? String(version.interruptionSensitivity) : "");
    setReminderIntervalSeconds(version.reminderIntervalSeconds != null ? String(version.reminderIntervalSeconds) : "");
    setReminderCount(version.reminderCount != null ? String(version.reminderCount) : "");
    setVoicemailDetectionEnabled(version.voicemailDetectionEnabled ?? false);
    setIvrHangupEnabled(version.ivrHangupEnabled ?? false);
    setDataRetentionPolicy(version.dataRetentionPolicy ?? "");
    setPiiHandling(version.piiHandling ?? "");
    setDynamicVariables(
      version.dynamicVariables
        ? Object.entries(version.dynamicVariables).map(([key, value]) => ({ key, value }))
        : [],
    );
    setToolBindings(version.toolBindings ?? []);
    setAutosaveStatus("idle");
    // Re-arm only after the loaded state has committed; it is never an autosaved user mutation.
    window.setTimeout(() => {
      autosaveArmed.current = true;
    }, 0);
  }, [tools]);

  const handleLoadVersion = useCallback(async () => {
    if (!versionId) {
      setStatus({ kind: "error", message: "Select a version to load first." });
      return;
    }
    setStatus({ kind: "busy", message: "Loading version…" });
    try {
      const version = await getVersion(tenantId.trim(), agentId, versionId);
      hydrateVersion(version);
      setStatus({
        kind: "success",
        message: `Loaded version ${version.versionNumber} (${version.status}) — ${version.agentType === "SINGLE_PROMPT" ? "prompt editor" : "canvas"} ready.`,
      });
    } catch (error) {
      setStatus({ kind: "error", message: error instanceof ApiError ? error.message : String(error) });
    }
  }, [tenantId, agentId, versionId, hydrateVersion]);

  const handleVibeApplied = useCallback((created: AgentVersionDto) => {
    setVersions((current) => [created, ...current.filter((version) => version.versionId !== created.versionId)]);
    setVersionId(created.versionId);
    hydrateVersion(created);
    setShowVibeStudio(false);
  }, [hydrateVersion]);

  const handleSaveAsNewVersion = useCallback(async () => {
    if (!tenantId.trim() || !agentId) {
      setStatus({ kind: "error", message: "Select (or create) an agent before saving." });
      return;
    }
    const graph = agentType === "CONVERSATION_FLOW" ? toGraphDto(nodes, edges) : null;
    setStatus({ kind: "busy", message: "Saving new draft version…" });
    try {
      const voiceConfig = { voiceId: voiceId.trim(), languageCode: languageCode.trim(), llmModel: llmModel.trim() };
      const behavior = behaviorConfigDto();
      const created = agentType === "SINGLE_PROMPT"
        ? await createSinglePromptVersion(
            tenantId.trim(),
            agentId,
            promptText.trim(),
            voiceConfig,
            behavior,
            dynamicVariablesRecord(),
            toolBindings,
          )
        : await createConversationFlowVersion(
            tenantId.trim(),
            agentId,
            graph!,
            voiceConfig,
            behavior,
            dynamicVariablesRecord(),
            toolBindings,
          );
      autosaveArmed.current = false;
      setVersions((current) => [created, ...current]);
      setVersionId(created.versionId);
      window.setTimeout(() => {
        autosaveArmed.current = true;
      }, 0);
      setStatus({
        kind: "success",
        message: `Saved ${created.agentType === "SINGLE_PROMPT" ? "prompt" : "flow"} as version ${created.versionNumber} (${created.status}) — versionId ${created.versionId}.`,
      });
    } catch (error) {
      // FlowGraphValidator's own rejection message (e.g. a backward phase edge, or an unknown
      // workflowKey) comes back through ApiError exactly as ApiExceptionHandler reported it —
      // shown here directly rather than translated, so the real validator message is what a
      // builder acts on. AgentVoiceConfig's own shape errors (a malformed language code) come back
      // the same way.
      setStatus({ kind: "error", message: error instanceof ApiError ? error.message : String(error) });
    }
  }, [
    tenantId,
    agentId,
    nodes,
    edges,
    agentType,
    promptText,
    voiceId,
    languageCode,
    llmModel,
    welcomeMessage,
    whoSpeaksFirst,
    pauseBeforeSpeakingMs,
    interruptionSensitivity,
    reminderIntervalSeconds,
    reminderCount,
    voicemailDetectionEnabled,
    ivrHangupEnabled,
    dataRetentionPolicy,
    piiHandling,
    dynamicVariables,
    toolBindings,
  ]);

  /**
   * Acts on the selected version directly, not on whatever happens to be on the canvas —
   * promoting and editing are unrelated operations (see AgentController's own javadoc: there is
   * no in-place edit at all, only create-and-promote). A disallowed transition (an archived
   * version, or promoting backward) comes back as a 409 through AgentVersionPromotionException;
   * its own message is shown directly rather than a generic client-side guess at why it failed.
   */
  const handlePromote = useCallback(async () => {
    if (!versionId) {
      setStatus({ kind: "error", message: "Select a version to promote first." });
      return;
    }
    if (!promotedBy.trim()) {
      setStatus({ kind: "error", message: "promotedBy is required to promote a version." });
      return;
    }
    setStatus({ kind: "busy", message: `Promoting to ${promoteTarget}…` });
    try {
      const promoted = await promoteVersion(tenantId.trim(), agentId, versionId, promoteTarget, promotedBy.trim());
      setVersions((current) => current.map((v) => (v.versionId === promoted.versionId ? promoted : v)));
      setStatus({
        kind: "success",
        message: `Version ${promoted.versionNumber} promoted to ${promoted.status} by ${promoted.promotedBy}.`,
      });
    } catch (error) {
      setStatus({ kind: "error", message: error instanceof ApiError ? error.message : String(error) });
    }
  }, [tenantId, agentId, versionId, promoteTarget, promotedBy]);

  const handlePublish = useCallback(async () => {
    if (!versionId) {
      setStatus({ kind: "error", message: "Select a version to publish first." });
      return;
    }
    if (selectedVersion?.status !== "DRAFT") {
      setStatus({ kind: "error", message: "Only a DRAFT version can be published." });
      return;
    }
    if (!promotedBy.trim()) {
      setStatus({ kind: "error", message: "Promoted by is required to publish a version." });
      return;
    }
    setStatus({ kind: "busy", message: "Publishing version…" });
    try {
      const published = await publishVersion(tenantId.trim(), agentId, versionId, promotedBy.trim());
      setVersions((current) => current.map((v) => (v.versionId === published.versionId ? published : v)));
      setStatus({ kind: "success", message: `Version ${published.versionNumber} is live in production.` });
    } catch (error) {
      setStatus({ kind: "error", message: error instanceof ApiError ? error.message : String(error) });
    }
  }, [tenantId, agentId, versionId, promotedBy, selectedVersion]);

  // Loaded once, not per-tenant -- the model catalog is the same for every workspace. A failed
  // fetch leaves modelCatalog null; ModelSelect falls back to a plain text input rather than
  // blocking the sidebar on it.
  useEffect(() => {
    let cancelled = false;
    fetchModelCatalog()
      .then((catalog) => {
        if (!cancelled) setModelCatalog(catalog.models);
      })
      .catch(() => {
        /* ModelSelect's null-catalog fallback covers this; no user-facing error needed for it. */
      });
    return () => {
      cancelled = true;
    };
  }, []);

  /**
   * Autosave: behavior/compliance/dynamic-variable edits (and graph/voice edits alongside them)
   * write onto the loaded DRAFT in place via PUT, debounced so every keystroke doesn't fire a
   * request. Deliberately does nothing for a version that isn't DRAFT — promoting freezes it, and
   * AgentVersionService.updateDraft would 400 anyway; the sidebar's own hint explains this. Also
   * handles both graph and single-prompt drafts; only the active content contract differs.
   */
  useEffect(() => {
    if (!autosaveArmed.current || !tenantId.trim() || !agentId || !versionId) {
      return;
    }
    if (!selectedVersion || selectedVersion.status !== "DRAFT") {
      return;
    }
    setAutosaveStatus("pending");
    const handle = window.setTimeout(async () => {
      setAutosaveStatus("saving");
      try {
        const graph = agentType === "CONVERSATION_FLOW" ? toGraphDto(nodes, edges) : null;
        const updated = await updateDraftVersion(
          tenantId.trim(),
          agentId,
          versionId,
          agentType === "SINGLE_PROMPT" ? promptText.trim() : null,
          graph,
          { voiceId: voiceId.trim(), languageCode: languageCode.trim(), llmModel: llmModel.trim() },
          behaviorConfigDto(),
          dynamicVariablesRecord(),
          toolBindings,
        );
        setVersions((current) => current.map((v) => (v.versionId === updated.versionId ? updated : v)));
        setAutosaveStatus("saved");
      } catch (error) {
        setAutosaveStatus("error");
        setStatus({ kind: "error", message: error instanceof ApiError ? error.message : String(error) });
      }
    }, 1200);
    return () => window.clearTimeout(handle);
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [
    nodes,
    edges,
    agentType,
    promptText,
    voiceId,
    languageCode,
    llmModel,
    welcomeMessage,
    whoSpeaksFirst,
    pauseBeforeSpeakingMs,
    interruptionSensitivity,
    reminderIntervalSeconds,
    reminderCount,
    voicemailDetectionEnabled,
    ivrHangupEnabled,
    dataRetentionPolicy,
    piiHandling,
    dynamicVariables,
    toolBindings,
  ]);

  useEffect(() => {
    function onKeyDown(event: KeyboardEvent) {
      const target = event.target as HTMLElement | null;
      const typing = target && (target.tagName === "INPUT" || target.tagName === "SELECT" || target.tagName === "TEXTAREA");

      if ((event.metaKey || event.ctrlKey) && event.key.toLowerCase() === "s") {
        event.preventDefault();
        void handleSaveAsNewVersion();
        return;
      }
      if (typing) {
        return;
      }
      if (event.key === "?") {
        setShowShortcuts((current) => !current);
      } else if (event.key.toLowerCase() === "n") {
        addNode();
      } else if (event.key.toLowerCase() === "f") {
        fitView({ duration: 300 });
      } else if (event.key.toLowerCase() === "t") {
        tidyLayout();
      }
    }
    window.addEventListener("keydown", onKeyDown);
    return () => window.removeEventListener("keydown", onKeyDown);
  }, [addNode, fitView, tidyLayout, handleSaveAsNewVersion]);

  return (
    <div className="graph-editor">
      <div className="graph-editor-shell">
        <AgentSidebar
          collapsed={sidebarCollapsed}
          onToggleCollapsed={() => setSidebarCollapsed((c) => !c)}
          tenantId={tenantId}
          onTenantIdChange={setTenantId}
          onListAgents={handleListAgents}
          agents={agents}
          agentId={agentId}
          onSelectAgent={handleSelectAgent}
          selectedAgentIndustry={selectedAgent?.industry}
          newAgentName={newAgentName}
          onNewAgentNameChange={setNewAgentName}
          newAgentIndustry={newAgentIndustry}
          onNewAgentIndustryChange={setNewAgentIndustry}
          onCreateAgent={handleCreateAgent}
          versions={versions}
          versionId={versionId}
          onVersionIdChange={setVersionId}
          onLoadVersion={handleLoadVersion}
          onSaveAsNewVersion={handleSaveAsNewVersion}
          selectedVersionStatus={selectedVersion?.status}
          agentType={agentType}
          onAgentTypeChange={setAgentType}
          promptText={promptText}
          onPromptTextChange={setPromptText}
          voiceId={voiceId}
          onVoiceIdChange={setVoiceId}
          languageCode={languageCode}
          onLanguageCodeChange={setLanguageCode}
          llmModel={llmModel}
          onLlmModelChange={setLlmModel}
          modelCatalog={modelCatalog}
          promoteTarget={promoteTarget}
          onPromoteTargetChange={setPromoteTarget}
          promotedBy={promotedBy}
          onPromotedByChange={setPromotedBy}
          onPromote={handlePromote}
          onPublish={handlePublish}
          welcomeMessage={welcomeMessage}
          onWelcomeMessageChange={setWelcomeMessage}
          whoSpeaksFirst={whoSpeaksFirst}
          onWhoSpeaksFirstChange={setWhoSpeaksFirst}
          pauseBeforeSpeakingMs={pauseBeforeSpeakingMs}
          onPauseBeforeSpeakingMsChange={setPauseBeforeSpeakingMs}
          interruptionSensitivity={interruptionSensitivity}
          onInterruptionSensitivityChange={setInterruptionSensitivity}
          reminderIntervalSeconds={reminderIntervalSeconds}
          onReminderIntervalSecondsChange={setReminderIntervalSeconds}
          reminderCount={reminderCount}
          onReminderCountChange={setReminderCount}
          voicemailDetectionEnabled={voicemailDetectionEnabled}
          onVoicemailDetectionEnabledChange={setVoicemailDetectionEnabled}
          ivrHangupEnabled={ivrHangupEnabled}
          onIvrHangupEnabledChange={setIvrHangupEnabled}
          dataRetentionPolicy={dataRetentionPolicy}
          onDataRetentionPolicyChange={setDataRetentionPolicy}
          piiHandling={piiHandling}
          onPiiHandlingChange={setPiiHandling}
          dynamicVariables={dynamicVariables}
          onDynamicVariablesChange={setDynamicVariables}
          availableTools={availableTools}
          toolBindings={toolBindings}
          onToolBindingsChange={setToolBindings}
          autosaveStatus={autosaveStatus}
        />

        <div className="graph-editor-main">
          <div className="graph-editor-toolbar" data-lg-toolbar="three-zone">
            <div className="graph-editor-toolbar-leading" data-lg-toolbar-zone="leading">
              <button
                type="button"
                className="graph-editor-toolbar-icon"
                onClick={() => setSidebarCollapsed((current) => !current)}
                aria-label={sidebarCollapsed ? "Expand agent configuration" : "Collapse agent configuration"}
                aria-pressed={!sidebarCollapsed}
                title={sidebarCollapsed ? "Expand agent configuration" : "Collapse agent configuration"}
              >
                {sidebarCollapsed ? <PanelLeftOpen aria-hidden="true" /> : <PanelLeftClose aria-hidden="true" />}
              </button>
              <div className="graph-editor-toolbar-title">
                <strong>Agent builder</strong>
                <span>{selectedAgent?.name ?? "Select an agent"}</span>
              </div>
            </div>

            <div className="graph-editor-toolbar-center" data-lg-toolbar-zone="center" aria-label="Canvas commands">
              <button className="toolbar-command toolbar-command--core" type="button" onClick={addNode} disabled={agentType !== "CONVERSATION_FLOW"}>
                <Plus aria-hidden="true" /> <span>Add node</span>
              </button>
              <button className="toolbar-command toolbar-command--core" type="button" onClick={() => fitView({ duration: 300 })}>
                <Maximize2 aria-hidden="true" /> <span>Fit view</span>
              </button>
              <button className="toolbar-command toolbar-command--core" type="button" onClick={tidyLayout} disabled={agentType !== "CONVERSATION_FLOW" || nodes.length === 0}>
                <WandSparkles aria-hidden="true" /> <span>Tidy</span>
              </button>
              <button type="button" onClick={loadExample} className="toolbar-command toolbar-command--secondary" disabled={agentType !== "CONVERSATION_FLOW"}>
                <FileInput aria-hidden="true" /> <span>Example</span>
              </button>
              <button
                type="button"
                className="toolbar-command toolbar-command--secondary"
                onClick={() => setShowVibeStudio((current) => !current)}
                disabled={!tenantId.trim() || !agentId}
                title={!tenantId.trim() || !agentId ? "Select an agent first" : "Open Vibe Agent Studio"}
              >
                <Sparkles aria-hidden="true" /> <span>Vibe Studio</span>
              </button>
              <details className="graph-editor-toolbar-overflow" data-lg-popover>
                <summary aria-label="More canvas commands" title="More canvas commands">
                  <MoreHorizontal aria-hidden="true" />
                </summary>
                <div className="graph-editor-toolbar-menu" role="menu" aria-label="Canvas commands">
                  <button role="menuitem" type="button" onClick={addNode} disabled={agentType !== "CONVERSATION_FLOW"}>
                    <Plus aria-hidden="true" /> Add node
                  </button>
                  <button role="menuitem" type="button" onClick={() => fitView({ duration: 300 })}>
                    <Maximize2 aria-hidden="true" /> Fit view
                  </button>
                  <button role="menuitem" type="button" onClick={tidyLayout} disabled={agentType !== "CONVERSATION_FLOW" || nodes.length === 0}>
                    <WandSparkles aria-hidden="true" /> Tidy layout
                  </button>
                  <button role="menuitem" type="button" onClick={loadExample} disabled={agentType !== "CONVERSATION_FLOW"}>
                    <FileInput aria-hidden="true" /> Load example
                  </button>
                  <button role="menuitem" type="button" onClick={() => setShowVibeStudio((current) => !current)} disabled={!tenantId.trim() || !agentId}>
                    <Sparkles aria-hidden="true" /> Vibe Studio
                  </button>
                </div>
              </details>
            </div>

            <div className="graph-editor-toolbar-trailing" data-lg-toolbar-zone="trailing">
              <button
                type="button"
                className="graph-editor-toolbar-icon"
                onClick={() => setShowShortcuts(true)}
                aria-label="Keyboard shortcuts"
                title="Keyboard shortcuts"
              >
                <Keyboard aria-hidden="true" />
              </button>
              <button
                type="button"
                onClick={() => setShowSimulationPanel(true)}
                disabled={!agentId || !versionId || agentType !== "CONVERSATION_FLOW"}
                title={!agentId || !versionId ? "Save a version first" : "Run persisted batch simulations"}
              >
                <FlaskConical aria-hidden="true" /> <span>Simulation</span>
              </button>
              <button
                type="button"
                className="graph-editor-toolbar-primary"
                data-lg-button-role="primary"
                data-lg-tint-priority="true"
                onClick={() => setShowTestPanel(true)}
                disabled={!agentId || !versionId}
                title={!agentId || !versionId ? "Save a version first" : "Test this saved version"}
              >
                <AudioLines aria-hidden="true" /> <span>Test agent</span>
              </button>
            </div>
          </div>

          <TriggerBar tenantId={tenantId.trim()} agentId={agentId} />

          <AnimatePresence initial={false}>
            {showVibeStudio && tenantId.trim() && agentId && (
              <VibeStudioPanel
                tenantId={tenantId.trim()}
                agentId={agentId}
                baseVersionId={versionId}
                availableTools={availableTools}
                currentToolBindings={toolBindings}
                onApplied={handleVibeApplied}
                onStatus={setStatus}
                onClose={() => setShowVibeStudio(false)}
              />
            )}
          </AnimatePresence>

          <div className="graph-editor-canvas" ref={canvasRef}>
            {agentType === "SINGLE_PROMPT" ? (
              <div className="prompt-editor-surface">
                <span className="prompt-editor-kicker">SINGLE PROMPT AGENT</span>
                <h2>Instructions preview</h2>
                <p className="prompt-editor-description">
                  This agent uses one governed instruction set. Tools, welcome behavior, and dynamic variables remain versioned alongside it.
                </p>
                <pre className="prompt-editor-preview">{promptText.trim() || "Start writing the agent's system instructions in the Prompt section."}</pre>
                <div className="prompt-editor-footer">
                  <span>{promptText.length.toLocaleString()} / 12,000 characters</span>
                  <span>{toolBindings.length} tool{toolBindings.length === 1 ? "" : "s"} attached</span>
                </div>
              </div>
            ) : (
              <>
                <ReactFlow
                  nodes={canvasNodes}
                  edges={edges}
                  nodeTypes={NODE_TYPES}
                  onNodesChange={onNodesChange}
                  onEdgesChange={onEdgesChange}
                  onConnect={onConnect}
                  onNodeClick={onNodeClick}
                  onEdgeClick={onEdgeClick}
                  onPaneClick={onPaneClick}
                  defaultEdgeOptions={{ style: { stroke: "var(--product-signal, #e6ff63)", strokeWidth: 1.6 } }}
                  connectionLineStyle={{ stroke: "var(--product-signal, #e6ff63)", strokeWidth: 1.6 }}
                  fitView
                >
                  <Background gap={22} size={1} color="rgba(255,255,255,0.08)" />
                  <Controls showInteractive={false} />
                  <MiniMap
                    pannable
                    zoomable
                    nodeColor={(node) => PHASE_META[(node.data as unknown as PhaseNodeData).phase]?.color ?? "#888"}
                    maskColor="rgba(5,6,8,0.75)"
                  />
                </ReactFlow>

                {nodes.length === 0 && !showOnboarding && (
                  <div className="canvas-empty-state">
                    <p>No nodes yet.</p>
                    <div className="canvas-empty-state-actions">
                      <button type="button" onClick={addNode}>Add a node</button>
                      <button type="button" onClick={loadExample} className="graph-editor-toolbar-ghost">
                        Load example
                      </button>
                    </div>
                  </div>
                )}
              </>
            )}
          </div>
        </div>

        <AnimatePresence>
          {inspectorEdge && (
            <EdgeInspector
              edgeId={inspectorEdge.id}
              source={inspectorEdge.source}
              target={inspectorEdge.target}
              condition={((inspectorEdge.data as { when?: EdgeCondition | null } | undefined)?.when) ?? ""}
              onChange={updateInspectorEdgeCondition}
              onDelete={deleteInspectorEdge}
              onClose={() => setInspectorEdgeId(null)}
            />
          )}
        </AnimatePresence>

        <AnimatePresence>
          {inspectorNode && (
            <NodeInspector
              nodeId={inspectorNode.id}
              data={inspectorNode.data as unknown as PhaseNodeData}
              onChange={updateInspectorNodeData}
              onDelete={deleteInspectorNode}
              onClose={closeInspector}
            />
          )}
        </AnimatePresence>

        <AnimatePresence>
          {showTestPanel && agentId && versionId && selectedVersion && (
            <TestPanel
              tenantId={tenantId.trim()}
              agentId={agentId}
              versionId={versionId}
              agentType={selectedVersion.agentType}
              onClose={() => setShowTestPanel(false)}
            />
          )}
        </AnimatePresence>
        <AnimatePresence>
          {showSimulationPanel && agentId && versionId && selectedVersion && (
            <SimulationPanel
              tenantId={tenantId.trim()}
              agentId={agentId}
              versionId={versionId}
              versions={versions}
              onClose={() => setShowSimulationPanel(false)}
            />
          )}
        </AnimatePresence>
      </div>

      <section className="graph-editor-tools-panel" aria-labelledby="graph-editor-tools-heading">
        <div className="graph-editor-tools-heading">
          <div>
            <span className="graph-editor-eyebrow">TOOLS / FUNCTIONS / MCP</span>
            <h2 id="graph-editor-tools-heading">Add a governed tool node</h2>
            <p>Every tool carries its auth level, confirmation rule, timeout, retry policy, and source.</p>
          </div>
          <button type="button" onClick={handleRefreshTools}>Refresh catalogue</button>
        </div>

        <div className="graph-editor-tool-grid">
          {tools.length === 0 ? (
            <div className="graph-editor-tool-empty">
              Enter a tenant id and load the catalogue to see functions and tenant custom tools.
            </div>
          ) : (
            tools.map((tool) => (
              <article className="graph-editor-tool-card" key={`${tool.source}-${tool.toolName}`}>
                <div className="graph-editor-tool-card-topline">
                  <span className={`graph-editor-tool-source graph-editor-tool-source--${tool.source.toLowerCase()}`}>
                    {tool.source === "CUSTOM" ? "CUSTOM WEBHOOK" : "FUNCTION"}
                  </span>
                  <span>{tool.protocol}</span>
                </div>
                <strong>{tool.toolName}</strong>
                <p>{tool.description}</p>
                <div className="graph-editor-tool-meta">
                  <span>{tool.authLevel}</span>
                  <span>{tool.confirmationRequired ? "confirmation" : "no confirmation"}</span>
                  <span>{tool.timeoutMs}ms</span>
                  <span>{tool.maxAttempts} attempt{tool.maxAttempts === 1 ? "" : "s"}</span>
                </div>
                <button type="button" onClick={() => addToolNode(tool)}>Add to graph</button>
              </article>
            ))
          )}
        </div>

        <div className="graph-editor-custom-tool-form">
          <div>
            <span className="graph-editor-eyebrow">TENANT FUNCTION</span>
            <h3>Register a custom tool</h3>
            <p>Use a public HTTPS webhook now; the same catalogue contract is ready for an MCP adapter.</p>
          </div>
          <div className="graph-editor-custom-tool-fields">
            <label>
              Name
              <input
                value={customToolForm.toolName}
                onChange={(event) => setCustomToolForm((current) => ({ ...current, toolName: event.target.value }))}
                placeholder="check_order_status"
              />
            </label>
            <label>
              Description
              <input
                value={customToolForm.description}
                onChange={(event) => setCustomToolForm((current) => ({ ...current, description: event.target.value }))}
                placeholder="Look up the order state."
              />
            </label>
            <label className="graph-editor-custom-tool-field-wide">
              Endpoint URL
              <input
                type="url"
                value={customToolForm.endpointUrl}
                onChange={(event) => setCustomToolForm((current) => ({ ...current, endpointUrl: event.target.value }))}
                placeholder="https://api.example.com/holos/order-status"
              />
            </label>
            <label className="graph-editor-custom-tool-field-wide">
              Request schema JSON
              <textarea
                value={customToolForm.requestSchemaJson}
                onChange={(event) => setCustomToolForm((current) => ({ ...current, requestSchemaJson: event.target.value }))}
                rows={2}
                spellCheck={false}
              />
            </label>
            <label>
              Auth level
              <select
                value={customToolForm.authLevel}
                onChange={(event) => setCustomToolForm((current) => ({ ...current, authLevel: event.target.value as CustomToolCreateRequest["authLevel"] }))}
              >
                <option value="NONE">NONE</option>
                <option value="IDENTIFIED">IDENTIFIED</option>
                <option value="VERIFIED">VERIFIED</option>
                <option value="STEP_UP">STEP_UP</option>
              </select>
            </label>
            <label>
              PII class
              <select
                value={customToolForm.piiClass}
                onChange={(event) => setCustomToolForm((current) => ({ ...current, piiClass: event.target.value as CustomToolCreateRequest["piiClass"] }))}
              >
                <option value="NONE">NONE</option>
                <option value="CONTACT">CONTACT</option>
                <option value="FINANCIAL">FINANCIAL</option>
                <option value="HEALTH">HEALTH</option>
                <option value="BIOMETRIC">BIOMETRIC</option>
              </select>
            </label>
            <label>
              Retry policy
              <select
                value={customToolForm.idempotency}
                onChange={(event) => setCustomToolForm((current) => ({ ...current, idempotency: event.target.value as CustomToolCreateRequest["idempotency"] }))}
              >
                <option value="READ_ONLY">READ_ONLY</option>
                <option value="IDEMPOTENT_KEYED">IDEMPOTENT_KEYED</option>
                <option value="NON_IDEMPOTENT">NON_IDEMPOTENT</option>
              </select>
            </label>
            <label>
              Timeout (ms)
              <input
                type="number"
                min={100}
                max={60000}
                value={customToolForm.timeoutMs}
                onChange={(event) => setCustomToolForm((current) => ({ ...current, timeoutMs: Number(event.target.value) }))}
              />
            </label>
            <label>
              Max attempts
              <input
                type="number"
                min={1}
                max={5}
                value={customToolForm.maxAttempts}
                onChange={(event) => setCustomToolForm((current) => ({ ...current, maxAttempts: Number(event.target.value) }))}
              />
            </label>
            <label className="graph-editor-checkbox-label">
              <input
                type="checkbox"
                checked={customToolForm.confirmationRequired}
                onChange={(event) => setCustomToolForm((current) => ({ ...current, confirmationRequired: event.target.checked }))}
              />
              Require caller confirmation
            </label>
          </div>
          <button type="button" onClick={handleRegisterCustomTool}>Register custom tool</button>
        </div>
      </section>

      <StatusToast status={status} onDismiss={() => setStatus({ kind: "idle", message: "" })} />

      <AnimatePresence>
        {showOnboarding && <OnboardingOverlay onLoadExample={loadExample} onDismiss={dismissOnboarding} />}
      </AnimatePresence>
      <AnimatePresence>
        {showShortcuts && <ShortcutsModal onDismiss={() => setShowShortcuts(false)} />}
      </AnimatePresence>
    </div>
  );
}

export function GraphEditorApp() {
  return (
    <ReactFlowProvider>
      <GraphEditorAppInner />
    </ReactFlowProvider>
  );
}

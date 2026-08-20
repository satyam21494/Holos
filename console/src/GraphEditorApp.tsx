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
  ApiError,
  createAgent,
  createConversationFlowVersion,
  getVersion,
  listAgents,
  listVersions,
  promoteVersion,
  type AgentDefinitionDto,
  type AgentVersionDto,
  type AgentVersionStatus,
  type FlowEdgeDto,
  type FlowGraphDto,
  type FlowNodeDto,
  type EdgeCondition,
  type WorkflowPhase,
} from "./api";
import { PhaseNode, type PhaseNodeData } from "./PhaseNode";
import { EdgeInspector } from "./EdgeInspector";
import { TriggerBar } from "./TriggerBar";
import { PHASE_META } from "./phaseMeta";
import { EXAMPLE_GRAPH } from "./exampleGraph";
import { AgentSidebar } from "./AgentSidebar";
import { NodeInspector } from "./NodeInspector";
import { StatusToast, type Status } from "./StatusToast";
import { OnboardingOverlay } from "./OnboardingOverlay";
import { ShortcutsModal } from "./ShortcutsModal";

const ONBOARDING_KEY = "holos-graph-editor-onboarded";
const NODE_TYPES = { phaseNode: PhaseNode };
const DEFAULT_PHASE: WorkflowPhase = "INTAKE";

let nextNodeSeq = 1;

function toFlowNode(id: string, position: { x: number; y: number }, data: PhaseNodeData): Node {
  return { id, type: "phaseNode", position, data };
}

function layoutGraph(graph: FlowGraphDto): { nodes: Node[]; edges: Edge[] } {
  // Use the stored position when the graph carries one; fall back to the original left-to-right
  // placement only for graphs authored before positions existed (or created over the API).
  const nodes = graph.nodes.map((node, index) =>
    toFlowNode(
      node.id,
      typeof node.x === "number" && typeof node.y === "number"
        ? { x: node.x, y: node.y }
        : { x: 40 + 260 * index, y: 80 },
      { phase: node.phase, workflowKey: node.workflowKey },
    ),
  );
  const edges: Edge[] = graph.edges.map((edge) => ({
    id: `e-${edge.from}-${edge.to}-${edge.when ?? "any"}`,
    source: edge.from,
    target: edge.to,
    label: edgeLabel(edge.when ?? null),
    data: { when: edge.when ?? null },
  }));
  return { nodes, edges };
}

/** Empty for an unconditional edge: labelling the ordinary path adds noise to every graph, while an
 * unlabelled branch would be genuinely ambiguous. */
function edgeLabel(when: EdgeCondition | null): string | undefined {
  if (when === "REJECTED") return "on rejection";
  if (when === "HANDED_OFF") return "after handoff";
  if (when === "COMPLETED") return "on success";
  return undefined;
}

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

  const [newAgentName, setNewAgentName] = useState("");
  const [newAgentIndustry, setNewAgentIndustry] = useState("");

  const [promoteTarget, setPromoteTarget] = useState<AgentVersionStatus>("STAGING");
  const [promotedBy, setPromotedBy] = useState("");

  const [sidebarCollapsed, setSidebarCollapsed] = useState(false);
  const [showShortcuts, setShowShortcuts] = useState(false);
  const [showOnboarding, setShowOnboarding] = useState(
    () => typeof window !== "undefined" && window.localStorage.getItem(ONBOARDING_KEY) !== "1",
  );

  const [status, setStatus] = useState<Status>({ kind: "idle", message: "" });

  const { fitView } = useReactFlow();
  const canvasRef = useRef<HTMLDivElement | null>(null);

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
      const result = await listAgents(tenantId.trim());
      setAgents(result);
      setAgentId("");
      setVersions([]);
      setVersionId("");
      setStatus({ kind: "success", message: `Found ${result.length} agent(s) for ${tenantId.trim()}.` });
    } catch (error) {
      setStatus({ kind: "error", message: error instanceof ApiError ? error.message : String(error) });
    }
  }, [tenantId]);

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
      if (!selected) {
        return;
      }
      setStatus({ kind: "busy", message: "Loading versions…" });
      try {
        const result = await listVersions(tenantId.trim(), selected);
        setVersions(result);
        setStatus({ kind: "success", message: `Found ${result.length} version(s).` });
      } catch (error) {
        setStatus({ kind: "error", message: error instanceof ApiError ? error.message : String(error) });
      }
    },
    [tenantId],
  );

  const handleLoadVersion = useCallback(async () => {
    if (!versionId) {
      setStatus({ kind: "error", message: "Select a version to load first." });
      return;
    }
    setStatus({ kind: "busy", message: "Loading graph…" });
    try {
      const version = await getVersion(tenantId.trim(), agentId, versionId);
      if (version.agentType !== "CONVERSATION_FLOW" || !version.graph) {
        setStatus({
          kind: "error",
          message: `Version ${version.versionNumber} is ${version.agentType} — it has no graph to load.`,
        });
        return;
      }
      const laid = layoutGraph(version.graph);
      setNodes(laid.nodes);
      setEdges(laid.edges);
      setInspectorNodeId(null);
      setStatus({
        kind: "success",
        message: `Loaded version ${version.versionNumber} (${version.status}) — layout is not stored server-side, so nodes are laid out fresh.`,
      });
    } catch (error) {
      setStatus({ kind: "error", message: error instanceof ApiError ? error.message : String(error) });
    }
  }, [tenantId, agentId, versionId]);

  const handleSaveAsNewVersion = useCallback(async () => {
    if (!tenantId.trim() || !agentId) {
      setStatus({ kind: "error", message: "Select (or create) an agent before saving." });
      return;
    }
    const graphNodes: FlowNodeDto[] = nodes.map((node) => {
      const data = node.data as unknown as PhaseNodeData;
      // Positions ride along so the next load restores this exact arrangement instead of
      // re-laying the graph left to right and discarding it.
      return {
        id: node.id,
        phase: data.phase,
        workflowKey: data.workflowKey,
        x: node.position.x,
        y: node.position.y,
      };
    });
    const graphEdges: FlowEdgeDto[] = edges.map((edge) => ({
      from: edge.source,
      to: edge.target,
      when: ((edge.data as { when?: EdgeCondition | null } | undefined)?.when) ?? null,
    }));
    setStatus({ kind: "busy", message: "Saving new draft version…" });
    try {
      const created = await createConversationFlowVersion(tenantId.trim(), agentId, {
        nodes: graphNodes,
        edges: graphEdges,
      });
      setVersions((current) => [created, ...current]);
      setVersionId(created.versionId);
      setStatus({
        kind: "success",
        message: `Saved as version ${created.versionNumber} (${created.status}) — versionId ${created.versionId}.`,
      });
    } catch (error) {
      // FlowGraphValidator's own rejection message (e.g. a backward phase edge, or an unknown
      // workflowKey) comes back through ApiError exactly as ApiExceptionHandler reported it —
      // shown here directly rather than translated, so the real validator message is what a
      // builder acts on.
      setStatus({ kind: "error", message: error instanceof ApiError ? error.message : String(error) });
    }
  }, [tenantId, agentId, nodes, edges]);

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
          promoteTarget={promoteTarget}
          onPromoteTargetChange={setPromoteTarget}
          promotedBy={promotedBy}
          onPromotedByChange={setPromotedBy}
          onPromote={handlePromote}
        />

        <div className="graph-editor-main">
          <div className="graph-editor-toolbar">
            <button type="button" onClick={addNode}>
              <span className="kbd-inline">N</span> Add node
            </button>
            <button type="button" onClick={() => fitView({ duration: 300 })}>
              <span className="kbd-inline">F</span> Fit view
            </button>
            <button type="button" onClick={tidyLayout} disabled={nodes.length === 0}>
              <span className="kbd-inline">T</span> Tidy layout
            </button>
            <button type="button" onClick={loadExample} className="graph-editor-toolbar-ghost">
              Load example
            </button>
            <div className="graph-editor-toolbar-spacer" />
            <button type="button" onClick={() => setShowShortcuts(true)} aria-label="Keyboard shortcuts" className="graph-editor-toolbar-ghost">
              ?
            </button>
          </div>

          <TriggerBar tenantId={tenantId.trim()} agentId={agentId} />

          <div className="graph-editor-canvas" ref={canvasRef}>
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
      </div>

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

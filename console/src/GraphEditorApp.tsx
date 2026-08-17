import { useCallback, useMemo, useState } from "react";
import {
  Background,
  Controls,
  MiniMap,
  ReactFlow,
  addEdge,
  applyEdgeChanges,
  applyNodeChanges,
  type Connection,
  type Edge,
  type EdgeChange,
  type Node,
  type NodeChange,
} from "@xyflow/react";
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
  type FlowNodeDto,
  type WorkflowPhase,
} from "./api";

// AgentVersion.promoteTo only ever moves forward; DRAFT is never a valid promotion target (a
// version is already created as DRAFT), so it's excluded here rather than left in for the server
// to reject with a 409 on every possible selection.
const PROMOTABLE_STATUSES: AgentVersionStatus[] = ["STAGING", "PRODUCTION", "ARCHIVED"];

// Mirrors com.holos.agent.FlowNode / WorkflowPhase — the same order the server enforces phases
// must only ever advance through (see FlowGraphValidator).
const PHASES: WorkflowPhase[] = [
  "INTAKE",
  "IDENTITY",
  "VALIDATION",
  "LOOKUP",
  "CONFIRMATION",
  "ACTION",
  "RESULT",
  "AUDIT",
  "HANDOFF",
];

type NodeData = { phase: WorkflowPhase; workflowKey: string };

let nextNodeSeq = 1;

function nodeLabel(data: NodeData): string {
  return `${data.phase}\n${data.workflowKey}`;
}

function toFlowNode(id: string, position: { x: number; y: number }, data: NodeData): Node {
  return { id, position, data: { ...data, label: nodeLabel(data) } };
}

/**
 * Stage 5's graph editor, second slice: wired to the real {@code agent_version.graph} API
 * ({@code AgentController}) built in the previous slice. "Save" always creates a new draft
 * version — {@code AgentVersion} has no in-place edit, by design, so there is no "save this
 * version" action, only "author a new one" (see {@code AgentController}'s own javadoc).
 *
 * <p>Two things this slice deliberately does not attempt: promoting a version (no UI for it yet —
 * the API exists, the workflow around who's allowed to promote what does not), and preserving node
 * layout across a save/load round trip ({@code FlowGraph} carries no position data server-side, so
 * a loaded graph is laid out fresh every time, left to right in array order).
 */
export function GraphEditorApp() {
  const [nodes, setNodes] = useState<Node[]>([]);
  const [edges, setEdges] = useState<Edge[]>([]);

  const [tenantId, setTenantId] = useState("");
  const [agents, setAgents] = useState<AgentDefinitionDto[]>([]);
  const [agentId, setAgentId] = useState("");
  const [versions, setVersions] = useState<AgentVersionDto[]>([]);
  const [versionId, setVersionId] = useState("");

  const [newAgentName, setNewAgentName] = useState("");
  const [newAgentIndustry, setNewAgentIndustry] = useState("");

  const [newNodeId, setNewNodeId] = useState("");
  const [newNodePhase, setNewNodePhase] = useState<WorkflowPhase>("INTAKE");
  const [newNodeWorkflowKey, setNewNodeWorkflowKey] = useState("");

  const [promoteTarget, setPromoteTarget] = useState<AgentVersionStatus>("STAGING");
  const [promotedBy, setPromotedBy] = useState("");

  const [status, setStatus] = useState<{ kind: "idle" | "busy" | "error" | "success"; message: string }>(
    { kind: "idle", message: "" },
  );

  const selectedAgent = useMemo(() => agents.find((a) => a.agentId === agentId), [agents, agentId]);
  const selectedVersion = useMemo(
    () => versions.find((v) => v.versionId === versionId),
    [versions, versionId],
  );

  const onNodesChange = useCallback(
    (changes: NodeChange[]) => setNodes((current) => applyNodeChanges(changes, current)),
    [],
  );
  const onEdgesChange = useCallback(
    (changes: EdgeChange[]) => setEdges((current) => applyEdgeChanges(changes, current)),
    [],
  );
  const onConnect = useCallback(
    (connection: Connection) => setEdges((current) => addEdge(connection, current)),
    [],
  );

  const addNode = useCallback(() => {
    const id = newNodeId.trim() || `node-${nextNodeSeq++}`;
    if (nodes.some((n) => n.id === id)) {
      setStatus({ kind: "error", message: `A node with id "${id}" already exists on the canvas.` });
      return;
    }
    if (!newNodeWorkflowKey.trim()) {
      setStatus({ kind: "error", message: "workflowKey is required to add a node." });
      return;
    }
    const index = nodes.length;
    setNodes((current) => [
      ...current,
      toFlowNode(
        id,
        { x: 40 + 260 * index, y: 80 },
        { phase: newNodePhase, workflowKey: newNodeWorkflowKey.trim() },
      ),
    ]);
    setNewNodeId("");
    setNewNodeWorkflowKey("");
    setStatus({ kind: "idle", message: "" });
  }, [nodes, newNodeId, newNodePhase, newNodeWorkflowKey]);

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
      const loadedNodes = version.graph.nodes.map((node, index) =>
        toFlowNode(node.id, { x: 40 + 260 * index, y: 80 }, { phase: node.phase, workflowKey: node.workflowKey }),
      );
      const loadedEdges: Edge[] = version.graph.edges.map((edge) => ({
        id: `e-${edge.from}-${edge.to}`,
        source: edge.from,
        target: edge.to,
      }));
      setNodes(loadedNodes);
      setEdges(loadedEdges);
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
      const data = node.data as unknown as NodeData;
      return { id: node.id, phase: data.phase, workflowKey: data.workflowKey };
    });
    const graphEdges: FlowEdgeDto[] = edges.map((edge) => ({ from: edge.source, to: edge.target }));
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
   * promoting and editing are unrelated operations (see AgentController's own javadoc: there is no
   * in-place edit at all, only create-and-promote). A disallowed transition (an archived version,
   * or promoting backward) comes back as a 409 through AgentVersionPromotionException; its own
   * message is shown directly rather than a generic client-side guess at why it failed.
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

  return (
    <div className="graph-editor">
      <div className="graph-editor-banner">
        <strong>Wired to the real agent_version.graph API.</strong>
        <span>
          Loading, saving, and promoting create real rows through <code>AgentController</code>. Not
          yet persisted: node layout server-side (a loaded graph is re-laid-out left to right every
          time) — <code>FlowGraph</code> itself carries no position data.
        </span>
      </div>

      <div className="graph-editor-agent-panel">
        <div className="graph-editor-field-row">
          <label>
            Tenant id
            <input
              value={tenantId}
              onChange={(e) => setTenantId(e.target.value)}
              placeholder="acme-bank"
            />
          </label>
          <button type="button" onClick={handleListAgents}>
            List agents
          </button>
        </div>

        <div className="graph-editor-field-row">
          <label>
            Agent
            <select value={agentId} onChange={(e) => handleSelectAgent(e.target.value)}>
              <option value="">— select an agent —</option>
              {agents.map((agent) => (
                <option key={agent.agentId} value={agent.agentId}>
                  {agent.name} ({agent.agentId})
                </option>
              ))}
            </select>
          </label>
          {selectedAgent && <span className="graph-editor-hint">{selectedAgent.industry}</span>}
        </div>

        <div className="graph-editor-field-row">
          <label>
            New agent name
            <input value={newAgentName} onChange={(e) => setNewAgentName(e.target.value)} placeholder="Utilities agent" />
          </label>
          <label>
            Industry
            <input value={newAgentIndustry} onChange={(e) => setNewAgentIndustry(e.target.value)} placeholder="utilities" />
          </label>
          <button type="button" onClick={handleCreateAgent}>
            Create agent
          </button>
        </div>

        <div className="graph-editor-field-row">
          <label>
            Version
            <select value={versionId} onChange={(e) => setVersionId(e.target.value)} disabled={!agentId}>
              <option value="">— select a version —</option>
              {versions.map((version) => (
                <option key={version.versionId} value={version.versionId}>
                  v{version.versionNumber} · {version.status} · {version.agentType}
                </option>
              ))}
            </select>
          </label>
          <button type="button" onClick={handleLoadVersion} disabled={!versionId}>
            Load into canvas
          </button>
          <button type="button" onClick={handleSaveAsNewVersion} disabled={!agentId}>
            Save canvas as new draft
          </button>
        </div>

        <div className="graph-editor-field-row">
          <label>
            Promote to
            <select
              value={promoteTarget}
              onChange={(e) => setPromoteTarget(e.target.value as AgentVersionStatus)}
              disabled={!versionId}
            >
              {PROMOTABLE_STATUSES.map((s) => (
                <option key={s} value={s}>
                  {s}
                </option>
              ))}
            </select>
          </label>
          <label>
            Promoted by
            <input
              value={promotedBy}
              onChange={(e) => setPromotedBy(e.target.value)}
              placeholder="ops@holos"
              disabled={!versionId}
            />
          </label>
          <button type="button" onClick={handlePromote} disabled={!versionId}>
            Promote
          </button>
          {selectedVersion && <span className="graph-editor-hint">currently {selectedVersion.status}</span>}
        </div>

        {status.kind !== "idle" && (
          <div className={`graph-editor-status graph-editor-status--${status.kind}`}>{status.message}</div>
        )}
      </div>

      <div className="graph-editor-field-row graph-editor-node-form">
        <label>
          Node id
          <input value={newNodeId} onChange={(e) => setNewNodeId(e.target.value)} placeholder="auto" />
        </label>
        <label>
          Phase
          <select value={newNodePhase} onChange={(e) => setNewNodePhase(e.target.value as WorkflowPhase)}>
            {PHASES.map((phase) => (
              <option key={phase} value={phase}>
                {phase}
              </option>
            ))}
          </select>
        </label>
        <label>
          Workflow key
          <input
            value={newNodeWorkflowKey}
            onChange={(e) => setNewNodeWorkflowKey(e.target.value)}
            placeholder="meter_reading_submission"
          />
        </label>
        <button type="button" onClick={addNode}>
          Add node
        </button>
      </div>

      <div className="graph-editor-canvas">
        <ReactFlow
          nodes={nodes}
          edges={edges}
          onNodesChange={onNodesChange}
          onEdgesChange={onEdgesChange}
          onConnect={onConnect}
          fitView
        >
          <Background />
          <Controls />
          <MiniMap />
        </ReactFlow>
      </div>
    </div>
  );
}

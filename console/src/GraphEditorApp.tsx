import { useCallback, useState } from "react";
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

// Mirrors com.holos.agent.FlowNode: every real node names a WorkflowPhase and the built-in
// LifecycleWorkflow.workflowKey() it invokes. Kept here only as illustrative starting content —
// this canvas does not read or write an agent_version.graph anywhere yet.
const PHASES = [
  "INTAKE",
  "IDENTITY",
  "VALIDATION",
  "LOOKUP",
  "CONFIRMATION",
  "ACTION",
  "RESULT",
  "AUDIT",
  "HANDOFF",
] as const;

let nextNodeId = 4;

const initialNodes: Node[] = [
  {
    id: "1",
    position: { x: 0, y: 0 },
    data: { label: "INTAKE\ncollect_card_last4" },
  },
  {
    id: "2",
    position: { x: 260, y: 0 },
    data: { label: "IDENTITY\nverify_otp" },
  },
  {
    id: "3",
    position: { x: 520, y: 0 },
    data: { label: "CONFIRMATION\nconfirm_card_block" },
  },
];

const initialEdges: Edge[] = [
  { id: "e1-2", source: "1", target: "2" },
  { id: "e2-3", source: "2", target: "3" },
];

/**
 * Stage 5's graph editor, first slice: a real, working React Flow canvas — add nodes, drag them,
 * connect edges — with no persistence behind it. There is no {@code agent_version.graph} read/write
 * API yet (see {@code com.holos.agent.AgentVersionService}, which has no REST controller in front of
 * it today), so this deliberately does not pretend to load or save a real agent's graph. Wiring this
 * canvas to that API, once it exists, is the next slice.
 */
export function GraphEditorApp() {
  const [nodes, setNodes] = useState<Node[]>(initialNodes);
  const [edges, setEdges] = useState<Edge[]>(initialEdges);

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
    const phase = PHASES[nextNodeId % PHASES.length];
    const id = String(nextNodeId);
    nextNodeId += 1;
    setNodes((current) => [
      ...current,
      {
        id,
        position: { x: 40 * Number(id), y: 120 + 40 * Number(id) },
        data: { label: `${phase}\nnew_step` },
      },
    ]);
  }, []);

  return (
    <div className="graph-editor">
      <div className="graph-editor-banner">
        <strong>UI scaffold — not wired to any agent yet.</strong>
        <span>
          Nothing on this canvas is persisted. There is no read/write API for{" "}
          <code>agent_version.graph</code> yet; this is Stage 5's first slice, the frontend
          scaffold, ahead of that backend work.
        </span>
      </div>
      <div className="graph-editor-toolbar">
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

import type { Edge, Node } from "@xyflow/react";
import { FLOW_CONTRACT_VERSION, type EdgeCondition, type FlowEdgeDto, type FlowGraphDto, type FlowNodeDto } from "./api";
import type { PhaseNodeData } from "./PhaseNode";

/**
 * The graph <-> canvas mapping, extracted from GraphEditorApp so it can be tested directly.
 *
 * This is the highest-risk frontend code in the editor: a silent mistake here does not throw, it
 * quietly loses a node position or drops an edge condition, and the author only finds out when a
 * saved flow behaves differently from the one they drew.
 */

const FALLBACK_X = 40;
const FALLBACK_STEP = 260;
const FALLBACK_Y = 80;

export function toFlowNode(id: string, position: { x: number; y: number }, data: PhaseNodeData): Node {
  return { id, type: "phaseNode", position, data };
}

/** Empty for an unconditional edge: labelling the ordinary path adds noise to every graph, while an
 * unlabelled branch would be genuinely ambiguous. */
export function edgeLabel(when: EdgeCondition | null): string | undefined {
  if (when === "REJECTED") return "on rejection";
  if (when === "HANDED_OFF") return "after handoff";
  if (when === "COMPLETED") return "on success";
  return undefined;
}

/** Server graph -> canvas. Uses a stored position when the graph carries one, and falls back to the
 * original left-to-right placement only for graphs authored before positions existed. */
export function layoutGraph(graph: FlowGraphDto): { nodes: Node[]; edges: Edge[] } {
  const nodes = graph.nodes.map((node, index) =>
    toFlowNode(
      node.id,
      typeof node.x === "number" && typeof node.y === "number"
        ? { x: node.x, y: node.y }
        : { x: FALLBACK_X + FALLBACK_STEP * index, y: FALLBACK_Y },
      {
        phase: node.phase,
        workflowKey: node.workflowKey ?? undefined,
        toolName: node.toolName ?? undefined,
        label: node.label ?? undefined,
        successMessage: node.successMessage ?? undefined,
        failureMessage: node.failureMessage ?? undefined,
      },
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

/** Canvas -> server graph. Positions ride along so the next load restores this arrangement rather
 * than re-laying the graph and discarding it. */
export function toGraphDto(nodes: Node[], edges: Edge[]): FlowGraphDto {
  const graphNodes: FlowNodeDto[] = nodes.map((node) => {
    const data = node.data as unknown as PhaseNodeData;
    return {
      id: node.id,
      phase: data.phase,
      workflowKey: data.workflowKey ?? null,
      x: node.position.x,
      y: node.position.y,
      ...(data.toolName ? { toolName: data.toolName } : {}),
      ...authoredSettings(data),
    };
  });
  const graphEdges: FlowEdgeDto[] = edges.map((edge) => ({
    from: edge.source,
    to: edge.target,
    when: ((edge.data as { when?: EdgeCondition | null } | undefined)?.when) ?? null,
  }));
  return { nodes: graphNodes, edges: graphEdges, contractVersion: FLOW_CONTRACT_VERSION };
}

/** The author's own settings the server persists and executes: display name and the two spoken
 * overrides. Blank means "not set" and is omitted, matching how the server normalises it. */
function authoredSettings(data: PhaseNodeData): Partial<FlowNodeDto> {
  const out: Partial<FlowNodeDto> = {};
  const label = data.label?.trim();
  const success = data.successMessage?.trim();
  const failure = data.failureMessage?.trim();
  if (label) out.label = label;
  if (success) out.successMessage = success;
  if (failure) out.failureMessage = failure;
  return out;
}

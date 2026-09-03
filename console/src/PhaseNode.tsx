import type { CSSProperties } from "react";
import { Handle, Position, type NodeProps } from "@xyflow/react";
import { PHASE_META } from "./phaseMeta";
import type { WorkflowPhase } from "./api";

export interface PhaseNodeData extends Record<string, unknown> {
  phase: WorkflowPhase;
  kind?:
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
  label?: string;
  workflowKey?: string;
  toolName?: string;
  source?: "FUNCTION" | "CUSTOM";
  description?: string;
  instructions?: string;
  expression?: string;
  successMessage?: string;
  failureMessage?: string;
  timeoutMs?: number;
  maxAttempts?: number;
  confirmationRequired?: boolean;
  inputSchema?: string;
  outputMapping?: string;
  knowledgeSource?: string;
  confidenceThreshold?: string;
  memoryScope?: "none" | "session" | "user" | "tenant";
  handoffTargetAgent?: string;
  handoffContract?: string;
  returnPath?: string;
  /** Whether this node's inspector panel is open — injected at render time by
   * `GraphEditorApp`, deliberately not driven by XyFlow's own `NodeProps.selected`. XyFlow
   * treats a click anywhere outside the pane (a toolbar button, for instance) as a deselect, so
   * "which node is being edited" needed its own state that toolbar actions can set without it
   * being silently cleared a moment later. */
  isOpen?: boolean;
}

/**
 * Replaces XyFlow's default gray box with one colored by {@link PHASE_META} and badged with a
 * real Lucide glyph for the phase — the same icon set the rest of this site already loads via
 * the CDN script for its plain-HTML pages, so a phase is a recognizable shape at a glance rather
 * than a letter you have to read. This is also the same phase-order-matters idea
 * `FlowGraphValidator` enforces server-side, made visible on the canvas instead of only
 * discoverable from a rejected save. An empty `workflowKey` shows a warning dot rather than
 * waiting for the server round trip to say so.
 */
export function PhaseNode({ data }: NodeProps) {
  const nodeData = data as unknown as PhaseNodeData;
  const meta = PHASE_META[nodeData.phase];
  const label = nodeData.label ?? nodeData.toolName ?? nodeData.workflowKey ?? "";
  const hasLabel = label.trim().length > 0;
  const Icon = meta.icon;

  return (
    <div
      className={`phase-node${nodeData.isOpen ? " phase-node--selected" : ""}`}
      style={{ "--phase-color": meta.color } as CSSProperties}
      title={meta.hint}
    >
      <Handle type="target" position={Position.Left} className="phase-node-handle" />
      <div className="phase-node-badge">
        <Icon size={13} strokeWidth={2.4} />
      </div>
      <div className="phase-node-body">
        <span className="phase-node-phase">{meta.label}</span>
        <span className="phase-node-key">{hasLabel ? label : "no workflow or tool yet"}</span>
      </div>
      {!hasLabel && <span className="phase-node-warning" aria-label="Missing workflow or tool" />}
      <Handle type="source" position={Position.Right} className="phase-node-handle" />
    </div>
  );
}

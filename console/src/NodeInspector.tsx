import { motion } from "framer-motion";
import { PHASE_META, PHASE_ORDER } from "./phaseMeta";
import type { WorkflowPhase } from "./api";
import type { PhaseNodeData } from "./PhaseNode";

/**
 * Replaces the old always-visible "add node" form as the way to edit a node — appears only once
 * one is selected, right where the developer's attention already is, and edits apply immediately
 * to canvas state rather than needing a separate "update" step.
 */
export function NodeInspector({
  nodeId,
  data,
  onChange,
  onDelete,
  onClose,
}: {
  nodeId: string;
  data: PhaseNodeData;
  onChange: (next: PhaseNodeData) => void;
  onDelete: () => void;
  onClose: () => void;
}) {
  const meta = PHASE_META[data.phase];
  const Icon = meta.icon;
  return (
    <motion.aside
      className="node-inspector"
      initial={{ opacity: 0, x: 24 }}
      animate={{ opacity: 1, x: 0 }}
      exit={{ opacity: 0, x: 24 }}
      transition={{ duration: 0.16, ease: "easeOut" }}
    >
      <div className="node-inspector-header">
        <span className="node-inspector-badge" style={{ background: meta.color }}>
          <Icon size={12} strokeWidth={2.6} color="#050608" />
        </span>
        <span className="node-inspector-id mono">{nodeId}</span>
        <button type="button" className="node-inspector-close" onClick={onClose} aria-label="Close inspector">
          &times;
        </button>
      </div>

      <label className="node-inspector-field">
        Phase
        <select
          value={data.phase}
          onChange={(event) => onChange({ ...data, phase: event.target.value as WorkflowPhase })}
        >
          {PHASE_ORDER.map((phase) => (
            <option key={phase} value={phase}>
              {PHASE_META[phase].label}
            </option>
          ))}
        </select>
        <span className="node-inspector-hint">{meta.hint}</span>
      </label>

      {data.toolName ? (
        <div className="node-inspector-field">
          Tool node
          <input value={data.toolName} readOnly />
          <span className="node-inspector-hint">
            {data.source === "CUSTOM" ? "Tenant custom webhook" : "Registered function"}. Authorization,
            confirmation, timeout, retries, and audit policy are enforced by the server.
          </span>
        </div>
      ) : (
        <label className="node-inspector-field">
          Workflow key
          <input
            value={data.workflowKey ?? ""}
            onChange={(event) => onChange({ ...data, workflowKey: event.target.value, toolName: undefined })}
            placeholder="meter_reading_submission"
          />
          <span className="node-inspector-hint">Must match a workflow key the server already registers.</span>
        </label>
      )}

      <button type="button" className="node-inspector-delete" onClick={onDelete}>
        Delete node
      </button>
    </motion.aside>
  );
}

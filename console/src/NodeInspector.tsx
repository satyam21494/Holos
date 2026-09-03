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
  const nodeKind = data.kind ?? (data.toolName ? "tool" : "workflow");
  const isControlNode = nodeKind !== "workflow" && nodeKind !== "tool";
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
          {isControlNode ? "Control node" : "Workflow key"}
          <input
            value={data.workflowKey ?? ""}
            onChange={(event) => onChange({ ...data, workflowKey: event.target.value, toolName: undefined })}
            placeholder={isControlNode ? "No runtime workflow yet" : "meter_reading_submission"}
            readOnly={isControlNode}
          />
          <span className="node-inspector-hint">{isControlNode ? "Authoring control node. Runtime adapters must be connected before a server version can be saved." : "Must match a workflow key the server already registers."}</span>
        </label>
      )}

      <label className="node-inspector-field">
        Display name
        <input
          value={data.label ?? ""}
          onChange={(event) => onChange({ ...data, label: event.target.value })}
          placeholder={meta.label}
        />
      </label>

      <label className="node-inspector-field">
        Instructions
        <textarea
          value={data.instructions ?? ""}
          onChange={(event) => onChange({ ...data, instructions: event.target.value })}
          placeholder="What should this step do?"
          rows={4}
        />
      </label>

      {(nodeKind === "condition" || nodeKind === "switch" || nodeKind === "loop") && (
        <label className="node-inspector-field">
          Route expression
          <input
            value={data.expression ?? ""}
            onChange={(event) => onChange({ ...data, expression: event.target.value })}
            placeholder="context.intent == 'support'"
          />
        </label>
      )}

      {nodeKind === "handoff" && (
        <>
          <label className="node-inspector-field">
            Target agent or queue
            <input value={data.handoffTargetAgent ?? ""} onChange={(event) => onChange({ ...data, handoffTargetAgent: event.target.value })} placeholder="specialist-queue" />
          </label>
          <label className="node-inspector-field">
            Handoff contract
            <input value={data.handoffContract ?? ""} onChange={(event) => onChange({ ...data, handoffContract: event.target.value })} placeholder="verified context, reason, last result" />
          </label>
          <label className="node-inspector-field">
            Return path
            <input value={data.returnPath ?? ""} onChange={(event) => onChange({ ...data, returnPath: event.target.value })} placeholder="resume_after_specialist" />
          </label>
        </>
      )}

      {nodeKind === "error" && (
        <p className="node-inspector-hint node-inspector-hint--warning">
          Catches provider, timeout, validation, and policy failures. Route it to recovery or handoff before publishing.
        </p>
      )}

      <div className="node-inspector-field-row">
        <label className="node-inspector-field">
          Timeout (ms)
          <input
            type="number"
            min={100}
            value={data.timeoutMs ?? ""}
            onChange={(event) => onChange({ ...data, timeoutMs: Number(event.target.value) })}
            placeholder="5000"
          />
        </label>
        <label className="node-inspector-field">
          Attempts
          <input
            type="number"
            min={1}
            max={5}
            value={data.maxAttempts ?? ""}
            onChange={(event) => onChange({ ...data, maxAttempts: Number(event.target.value) })}
            placeholder="1"
          />
        </label>
      </div>

      <label className="node-inspector-checkbox">
        <input
          type="checkbox"
          checked={Boolean(data.confirmationRequired)}
          onChange={(event) => onChange({ ...data, confirmationRequired: event.target.checked })}
        />
        Require confirmation before side effects
      </label>

      <details className="node-inspector-details">
        <summary>Response and schema contract</summary>
        <label className="node-inspector-field">
          Success message
          <textarea
            value={data.successMessage ?? ""}
            onChange={(event) => onChange({ ...data, successMessage: event.target.value })}
            placeholder="What should the caller hear?"
            rows={2}
          />
        </label>
        <label className="node-inspector-field">
          Failure / fallback message
          <textarea
            value={data.failureMessage ?? ""}
            onChange={(event) => onChange({ ...data, failureMessage: event.target.value })}
            placeholder="How should this step fail safely?"
            rows={2}
          />
        </label>
        <label className="node-inspector-field">
          Input schema JSON
          <textarea
            value={data.inputSchema ?? ""}
            onChange={(event) => onChange({ ...data, inputSchema: event.target.value })}
            placeholder={'{"type":"object"}'}
            rows={3}
            spellCheck={false}
          />
        </label>
        <label className="node-inspector-field">
          Output mapping
          <input
            value={data.outputMapping ?? ""}
            onChange={(event) => onChange({ ...data, outputMapping: event.target.value })}
            placeholder="tool.result -> context.result"
          />
        </label>
      </details>

      <button type="button" className="node-inspector-delete" onClick={onDelete}>
        Delete node
      </button>
    </motion.aside>
  );
}

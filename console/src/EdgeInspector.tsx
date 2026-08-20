import { motion } from "framer-motion";
import type { EdgeCondition } from "./api";

export const EDGE_CONDITIONS: Array<{ value: EdgeCondition | ""; label: string; hint: string }> = [
  { value: "", label: "Always", hint: "Taken when this step completes — what a plain edge has always meant." },
  { value: "COMPLETED", label: "On success", hint: "Taken when this step completes." },
  { value: "REJECTED", label: "On rejection", hint: "Taken when this step refuses the input, instead of asking again." },
  { value: "HANDED_OFF", label: "After handoff", hint: "Taken after the call goes to a person — use for audit or wrap-up steps." },
];

/**
 * Editing panel for one edge. Exists because branching is unusable without a way to say *when* a
 * path is taken — the server accepts `when` on every edge, so without this the feature would be
 * reachable only by hand-writing JSON.
 */
export function EdgeInspector({
  edgeId,
  source,
  target,
  condition,
  onChange,
  onDelete,
  onClose,
}: {
  edgeId: string;
  source: string;
  target: string;
  condition: EdgeCondition | "";
  onChange: (next: EdgeCondition | "") => void;
  onDelete: () => void;
  onClose: () => void;
}) {
  const meta = EDGE_CONDITIONS.find((c) => c.value === condition) ?? EDGE_CONDITIONS[0];

  return (
    <motion.aside
      className="node-inspector"
      initial={{ opacity: 0, x: 24 }}
      animate={{ opacity: 1, x: 0 }}
      exit={{ opacity: 0, x: 24 }}
      transition={{ duration: 0.16, ease: "easeOut" }}
    >
      <div className="node-inspector-header">
        <span className="node-inspector-badge edge-badge" aria-hidden="true" />
        <span className="node-inspector-id mono">{edgeId}</span>
        <button type="button" className="node-inspector-close" onClick={onClose} aria-label="Close inspector">
          &times;
        </button>
      </div>

      <p className="edge-route mono">
        {source} <span aria-hidden="true">&rarr;</span> {target}
      </p>

      <label className="node-inspector-field">
        Take this path
        <select value={condition} onChange={(event) => onChange(event.target.value as EdgeCondition | "")}>
          {EDGE_CONDITIONS.map((c) => (
            <option key={c.value || "any"} value={c.value}>
              {c.label}
            </option>
          ))}
        </select>
        <span className="node-inspector-hint">{meta.hint}</span>
      </label>

      <button type="button" className="node-inspector-delete" onClick={onDelete}>
        Delete path
      </button>
    </motion.aside>
  );
}

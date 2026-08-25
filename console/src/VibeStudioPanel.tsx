import { motion } from "framer-motion";
import { useEffect, useMemo, useState } from "react";
import {
  ApiError,
  applyVibeFlow,
  generateVibeFlow,
  listVibeFlowGenerations,
  rejectVibeFlow,
  type AgentToolDto,
  type AgentVersionDto,
  type VibeFlowGenerationDto,
} from "./api";
import type { Status } from "./StatusToast";

interface VibeStudioPanelProps {
  tenantId: string;
  agentId: string;
  baseVersionId: string;
  availableTools: AgentToolDto[];
  currentToolBindings: string[];
  onApplied: (version: AgentVersionDto) => void;
  onStatus: (status: Status) => void;
  onClose: () => void;
}

type StudioPhase = "idle" | "loading" | "generating" | "applying" | "rejecting";

function readableStatus(status: VibeFlowGenerationDto["status"]): string {
  return status === "VALIDATED" ? "Ready for review" : status === "APPLIED" ? "Draft created" : "Rejected";
}

/**
 * A review-first no-code authoring surface. The API never accepts arbitrary graph JSON from this
 * component: it accepts an outcome and tool choices, then returns a constrained proposal made
 * entirely from the selected agent's registered capabilities.
 */
export function VibeStudioPanel({
  tenantId,
  agentId,
  baseVersionId,
  availableTools,
  currentToolBindings,
  onApplied,
  onStatus,
  onClose,
}: VibeStudioPanelProps) {
  const [objective, setObjective] = useState("");
  const [context, setContext] = useState("");
  const [author, setAuthor] = useState("vibe-studio");
  const [selectedTools, setSelectedTools] = useState<string[]>(currentToolBindings);
  const [history, setHistory] = useState<VibeFlowGenerationDto[]>([]);
  const [proposal, setProposal] = useState<VibeFlowGenerationDto | null>(null);
  const [phase, setPhase] = useState<StudioPhase>("loading");
  const [rejectionReason, setRejectionReason] = useState("");

  const canGenerate = objective.trim().length > 0 && phase !== "generating" && phase !== "applying";
  const proposalToolDetails = useMemo(
    () => availableTools.filter((tool) => proposal?.toolBindings.includes(tool.name)),
    [availableTools, proposal],
  );

  useEffect(() => {
    let cancelled = false;
    setPhase("loading");
    setProposal(null);
    setHistory([]);
    setSelectedTools(currentToolBindings);
    void listVibeFlowGenerations(tenantId, agentId)
      .then((result) => {
        if (cancelled) return;
        setHistory(result);
        setProposal(result.find((item) => item.status === "VALIDATED") ?? result[0] ?? null);
        setPhase("idle");
      })
      .catch((error) => {
        if (cancelled) return;
        setPhase("idle");
        onStatus({ kind: "error", message: error instanceof ApiError ? error.message : String(error) });
      });
    return () => {
      cancelled = true;
    };
  }, [tenantId, agentId, currentToolBindings, onStatus]);

  const toggleTool = (name: string) => {
    setSelectedTools((current) => current.includes(name)
      ? current.filter((candidate) => candidate !== name)
      : [...current, name]);
  };

  const handleGenerate = async () => {
    if (!objective.trim()) {
      return;
    }
    setPhase("generating");
    onStatus({ kind: "busy", message: "Generating a governed flow proposal…" });
    try {
      const created = await generateVibeFlow(tenantId, agentId, {
        objective: objective.trim(),
        context: context.trim() || null,
        baseVersionId: baseVersionId || null,
        toolBindings: selectedTools,
        requestedBy: author.trim() || null,
      });
      setProposal(created);
      setHistory((current) => [created, ...current.filter((item) => item.generationId !== created.generationId)]);
      setPhase("idle");
      onStatus({ kind: "success", message: "Flow proposal is ready for review." });
    } catch (error) {
      setPhase("idle");
      onStatus({ kind: "error", message: error instanceof ApiError ? error.message : String(error) });
    }
  };

  const handleApply = async () => {
    if (!proposal || proposal.status !== "VALIDATED") return;
    setPhase("applying");
    onStatus({ kind: "busy", message: "Creating a new draft from the reviewed proposal…" });
    try {
      const result = await applyVibeFlow(tenantId, agentId, proposal.generationId, author.trim() || null);
      setProposal(result.generation);
      setHistory((current) => current.map((item) => item.generationId === result.generation.generationId ? result.generation : item));
      setPhase("idle");
      onApplied(result.version);
      onStatus({ kind: "success", message: `Created draft version ${result.version.versionNumber}.` });
    } catch (error) {
      setPhase("idle");
      onStatus({ kind: "error", message: error instanceof ApiError ? error.message : String(error) });
    }
  };

  const handleReject = async () => {
    if (!proposal || proposal.status !== "VALIDATED") return;
    setPhase("rejecting");
    try {
      const rejected = await rejectVibeFlow(tenantId, agentId, proposal.generationId, {
        rejectedBy: author.trim() || null,
        reason: rejectionReason.trim() || null,
      });
      setProposal(rejected);
      setHistory((current) => current.map((item) => item.generationId === rejected.generationId ? rejected : item));
      setPhase("idle");
      onStatus({ kind: "success", message: "Proposal rejected and retained in the audit trail." });
    } catch (error) {
      setPhase("idle");
      onStatus({ kind: "error", message: error instanceof ApiError ? error.message : String(error) });
    }
  };

  return (
    <motion.section
      className="vibe-studio"
      aria-labelledby="vibe-studio-title"
      initial={{ opacity: 0, y: -8 }}
      animate={{ opacity: 1, y: 0 }}
      exit={{ opacity: 0, y: -8 }}
      transition={{ duration: 0.18, ease: "easeOut" }}
    >
      <header className="vibe-studio-header">
        <div>
          <span className="graph-editor-eyebrow">VIBE AGENT STUDIO</span>
          <h2 id="vibe-studio-title">Describe the outcome. Review the flow.</h2>
        </div>
        <button type="button" className="vibe-icon-button" onClick={onClose} aria-label="Close Vibe Agent Studio">×</button>
      </header>

      <div className="vibe-studio-layout">
        <form className="vibe-studio-form" onSubmit={(event) => { event.preventDefault(); void handleGenerate(); }}>
          <label>
            Outcome
            <textarea
              value={objective}
              onChange={(event) => setObjective(event.target.value)}
              placeholder="Resolve a customer’s missing utility bill and offer a human handoff when the account cannot be verified."
              rows={4}
              maxLength={4000}
              required
            />
          </label>
          <label>
            Context <span className="vibe-optional">Optional</span>
            <textarea
              value={context}
              onChange={(event) => setContext(event.target.value)}
              placeholder="Market, policy boundary, or product context"
              rows={2}
              maxLength={4000}
            />
          </label>
          <label className="vibe-author-field">
            Recorded by
            <input value={author} onChange={(event) => setAuthor(event.target.value)} maxLength={120} />
          </label>

          <fieldset className="vibe-tool-picker">
            <legend>Approved tools</legend>
            {availableTools.length === 0 ? (
              <p className="vibe-muted">No eligible tools are registered for this agent.</p>
            ) : (
              <div className="vibe-tool-list">
                {availableTools.map((tool) => (
                  <label className="vibe-tool-option" key={tool.name}>
                    <input
                      type="checkbox"
                      checked={selectedTools.includes(tool.name)}
                      onChange={() => toggleTool(tool.name)}
                    />
                    <span>
                      <strong>{tool.name}</strong>
                      <small>{tool.authLevel}{tool.confirmationRequired ? " · confirmation" : ""}</small>
                    </span>
                  </label>
                ))}
              </div>
            )}
          </fieldset>
          <button type="submit" className="vibe-generate-button" disabled={!canGenerate}>
            {phase === "generating" ? "Generating…" : "Generate flow"}
          </button>
        </form>

        <div className="vibe-review" aria-live="polite">
          {phase === "loading" ? (
            <div className="vibe-empty">Loading generation history…</div>
          ) : proposal ? (
            <>
              <div className="vibe-review-topline">
                <span className={`vibe-status vibe-status--${proposal.status.toLowerCase()}`}>{readableStatus(proposal.status)}</span>
                <time dateTime={proposal.createdAt}>{new Date(proposal.createdAt).toLocaleString()}</time>
              </div>
              <h3>{proposal.title}</h3>
              <p>{proposal.summary}</p>
              <div className="vibe-review-grid">
                <div>
                  <span>Workflow</span>
                  <code>{proposal.graph.nodes[0]?.workflowKey ?? "unavailable"}</code>
                </div>
                <div>
                  <span>Tools</span>
                  <strong>{proposal.toolBindings.length}</strong>
                </div>
                <div>
                  <span>Version base</span>
                  <code>{proposal.baseVersionId ?? "new draft"}</code>
                </div>
              </div>
              {proposalToolDetails.length > 0 && (
                <div className="vibe-bound-tools" aria-label="Bound tools">
                  {proposalToolDetails.map((tool) => <span key={tool.name}>{tool.name}</span>)}
                </div>
              )}
              <ul className="vibe-safety-notes">
                {proposal.safetyNotes.map((note) => <li key={note}>{note}</li>)}
              </ul>
              {proposal.status === "VALIDATED" && (
                <div className="vibe-review-actions">
                  <button type="button" className="vibe-apply-button" disabled={phase === "applying"} onClick={() => void handleApply()}>
                    {phase === "applying" ? "Creating draft…" : "Create draft"}
                  </button>
                  <details className="vibe-reject-details">
                    <summary>Reject</summary>
                    <label>
                      Reason
                      <input value={rejectionReason} onChange={(event) => setRejectionReason(event.target.value)} maxLength={1000} />
                    </label>
                    <button type="button" onClick={() => void handleReject()} disabled={phase === "rejecting"}>Confirm rejection</button>
                  </details>
                </div>
              )}
              {proposal.status === "APPLIED" && proposal.appliedVersionId && (
                <p className="vibe-applied-note">Draft {proposal.appliedVersionId} created by {proposal.appliedBy ?? "vibe-studio"}.</p>
              )}
            </>
          ) : (
            <div className="vibe-empty">No proposal selected.</div>
          )}

          {history.length > 1 && (
            <div className="vibe-history">
              <span>Recent proposals</span>
              <div>
                {history.slice(0, 4).map((item) => (
                  <button
                    type="button"
                    key={item.generationId}
                    className={item.generationId === proposal?.generationId ? "is-selected" : ""}
                    onClick={() => setProposal(item)}
                  >
                    <span>{item.title}</span>
                    <small>{item.status}</small>
                  </button>
                ))}
              </div>
            </div>
          )}
        </div>
      </div>
    </motion.section>
  );
}

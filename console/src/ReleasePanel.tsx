import { useState } from "react";
import { Check, History, LockKeyhole, RotateCcw, ShieldCheck, X } from "lucide-react";
import type { ReleaseHistoryDto, ReleaseEventDto, ReviewDecision, ReviewStatusDto } from "./api";

const EVENT_LABEL: Record<ReleaseEventDto["type"], string> = {
  PROMOTED: "Promoted",
  ROLLED_BACK_TO: "Rolled back to",
  ROLLED_OFF: "Taken out of production",
};

function when(iso: string): string {
  const date = new Date(iso);
  return Number.isNaN(date.getTime()) ? iso : date.toLocaleString();
}

interface ReviewCardProps {
  status: ReviewStatusDto | null;
  /** True once a version is loaded; reviews attach to a saved version, never to unsaved edits. */
  hasVersion: boolean;
  busy: boolean;
  error: string | null;
  onSubmit: (decision: ReviewDecision, note: string) => Promise<boolean>;
}

/** Reviews written by the server under the signed-in identity; the server decides what gates Publish. */
export function ReviewCard({ status, hasVersion, busy, error, onSubmit }: ReviewCardProps) {
  const [note, setNote] = useState("");

  async function submit(decision: ReviewDecision) {
    if (await onSubmit(decision, note)) setNote("");
  }

  return (
    <>
      <div className="builder-card-heading">
        <div>
          <span className="builder-card-kicker">RECORDED BY THE SERVER</span>
          <h3>Version review</h3>
        </div>
        <ShieldCheck size={17} aria-hidden="true" />
      </div>
      {!hasVersion ? (
        <p className="builder-card-note">Save a version first. Reviews attach to a saved version and are pinned to its exact content.</p>
      ) : (
        <>
          <p className={`release-policy ${status?.approved ? "is-ok" : ""}`}>
            <LockKeyhole size={13} aria-hidden="true" />
            {status == null
              ? "Loading review status…"
              : !status.required
                ? "This workspace does not require an approval to publish. Reviews are still recorded."
                : status.approved
                  ? "Approved for the current content. Publishing is unlocked."
                  : status.blockedReason ?? "An approval is required before this version can go live."}
          </p>
          <label>
            Review note
            <textarea rows={3} value={note} maxLength={2000} onChange={(event) => setNote(event.target.value)} placeholder="What changed and what should be watched?" />
          </label>
          <p className="builder-card-note">Recorded under your signed-in identity.{status?.distinctReviewer ? " The person who approves cannot also be the one who publishes." : ""}</p>
          <div className="builder-review-state">
            <button type="button" disabled={busy} onClick={() => void submit("CHANGES_REQUESTED")}><X size={14} aria-hidden="true" /> Request changes</button>
            <button type="button" disabled={busy} onClick={() => void submit("APPROVED")}><Check size={14} aria-hidden="true" /> Approve</button>
          </div>
          {error && <p className="release-error" role="alert">{error}</p>}
          {status && status.reviews.length > 0 && (
            <ul className="release-list">
              {status.reviews.map((review) => (
                <li key={review.reviewId} className={review.appliesToCurrentContent ? "" : "is-stale"}>
                  <strong>{review.decision === "APPROVED" ? "Approved" : "Changes requested"}</strong>
                  <small>{review.reviewer} · {when(review.createdAt)}{review.appliesToCurrentContent ? "" : " · older content"}</small>
                  {review.note && <span>{review.note}</span>}
                </li>
              ))}
            </ul>
          )}
        </>
      )}
    </>
  );
}

interface RollbackCardProps {
  history: ReleaseHistoryDto | null;
  busy: boolean;
  error: string | null;
  onRollback: (versionId: string, reason: string) => Promise<boolean>;
}

/** Switches production back to a version that has really been live. Real routing change, audited. */
export function RollbackCard({ history, busy, error, onRollback }: RollbackCardProps) {
  const [target, setTarget] = useState("");
  const [reason, setReason] = useState("");
  const [confirming, setConfirming] = useState(false);
  const targets = history?.rollbackTargets ?? [];
  const chosen = targets.find((candidate) => candidate.versionId === target);

  async function confirm() {
    if (!chosen) return;
    if (await onRollback(chosen.versionId, reason.trim())) {
      setTarget("");
      setReason("");
    }
    setConfirming(false);
  }

  return (
    <section className="release-card">
      <h4><RotateCcw size={15} aria-hidden="true" /> Roll back production</h4>
      {targets.length === 0 ? (
        <p className="builder-muted">No earlier version has been live, so there is nothing to roll back to.</p>
      ) : (
        <>
          <label>
            Restore version
            <select value={target} onChange={(event) => { setTarget(event.target.value); setConfirming(false); }}>
              <option value="">Choose a version that was live</option>
              {targets.map((candidate) => (
                <option key={candidate.versionId} value={candidate.versionId}>
                  Version {candidate.versionNumber} · last live {when(candidate.lastLiveAt)}
                </option>
              ))}
            </select>
          </label>
          <label>
            Reason
            <input value={reason} maxLength={500} onChange={(event) => setReason(event.target.value)} placeholder="Why production is being rolled back" />
          </label>
          {!confirming ? (
            <button type="button" className="builder-secondary-button" disabled={busy || !chosen || !reason.trim()} onClick={() => setConfirming(true)}>
              <RotateCcw size={14} aria-hidden="true" /> Roll back…
            </button>
          ) : (
            <div className="release-confirm" role="alertdialog" aria-label="Confirm rollback">
              <p>Version {chosen?.versionNumber} becomes the live production version and every other production version is retired. New calls use it immediately.</p>
              <div>
                <button type="button" className="builder-danger-button" disabled={busy} onClick={() => void confirm()}>Roll back production</button>
                <button type="button" className="builder-secondary-button" onClick={() => setConfirming(false)}>Cancel</button>
              </div>
            </div>
          )}
        </>
      )}
      {error && <p className="release-error" role="alert">{error}</p>}
      <h4><History size={15} aria-hidden="true" /> Release history</h4>
      {!history || history.events.length === 0 ? (
        <p className="builder-muted">Nothing has been released from this agent yet.</p>
      ) : (
        <ul className="release-list">
          {history.events.slice(0, 12).map((event, index) => (
            <li key={`${event.versionId}-${event.createdAt}-${index}`}>
              <strong>{EVENT_LABEL[event.type]} version {event.versionNumber ?? "?"}</strong>
              <small>{event.actor} · {when(event.createdAt)}</small>
              {event.note && <span>{event.note}</span>}
            </li>
          ))}
        </ul>
      )}
    </section>
  );
}

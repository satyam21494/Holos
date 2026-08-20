import { useEffect } from "react";
import { AnimatePresence, motion } from "framer-motion";

export type StatusKind = "idle" | "busy" | "error" | "success";
export interface Status {
  kind: StatusKind;
  message: string;
}

const ICON: Record<Exclude<StatusKind, "idle">, string> = {
  busy: "◌",
  success: "✓",
  error: "✕",
};

/** Floating, auto-dismissing replacement for a static inline banner — success clears itself so a
 * developer moving fast through several actions doesn't accumulate stale confirmations; an error
 * stays until they either act again or dismiss it, since silently losing a rejection message is
 * worse than it lingering a moment too long. */
export function StatusToast({ status, onDismiss }: { status: Status; onDismiss: () => void }) {
  useEffect(() => {
    if (status.kind !== "success") {
      return;
    }
    const timer = window.setTimeout(onDismiss, 3200);
    return () => window.clearTimeout(timer);
  }, [status, onDismiss]);

  return (
    <div className="status-toast-region" aria-live="polite">
      <AnimatePresence>
        {status.kind !== "idle" && (
          <motion.div
            key={status.message + status.kind}
            className={`status-toast status-toast--${status.kind}`}
            initial={{ opacity: 0, y: 12, scale: 0.96 }}
            animate={{ opacity: 1, y: 0, scale: 1 }}
            exit={{ opacity: 0, y: 8, scale: 0.98 }}
            transition={{ duration: 0.18, ease: "easeOut" }}
          >
            <span className="status-toast-icon" aria-hidden="true">
              {status.kind === "busy" ? (
                <span className="status-toast-spinner" />
              ) : (
                ICON[status.kind]
              )}
            </span>
            <span className="status-toast-message">{status.message}</span>
            {status.kind !== "busy" && (
              <button type="button" className="status-toast-dismiss" onClick={onDismiss} aria-label="Dismiss">
                &times;
              </button>
            )}
          </motion.div>
        )}
      </AnimatePresence>
    </div>
  );
}

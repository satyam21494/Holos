import { motion } from "framer-motion";

/**
 * Shown once per browser (gated by a localStorage flag the caller owns) so a developer's first
 * five seconds on this page explain what they're looking at before they touch anything — nodes
 * are workflow phases, edges are allowed transitions, and phase order only ever moves forward.
 * "Load example" seeds the canvas locally, with no API call and therefore nothing that can fail
 * against an empty database — Save is a separate, explicit step once they're ready to try the
 * real API.
 */
export function OnboardingOverlay({
  onLoadExample,
  onDismiss,
}: {
  onLoadExample: () => void;
  onDismiss: () => void;
}) {
  return (
    <motion.div
      className="onboarding-overlay"
      initial={{ opacity: 0 }}
      animate={{ opacity: 1 }}
      exit={{ opacity: 0 }}
      transition={{ duration: 0.2 }}
    >
      <motion.div
        className="onboarding-card"
        initial={{ opacity: 0, y: 16, scale: 0.97 }}
        animate={{ opacity: 1, y: 0, scale: 1 }}
        transition={{ duration: 0.25, ease: "easeOut" }}
      >
        <span className="onboarding-kicker">Welcome to the graph editor</span>
        <h2>This canvas is the real thing.</h2>
        <p>
          Every node is one phase of a <code>CONVERSATION_FLOW</code> agent — the same{" "}
          <code>agent_version.graph</code> the interpreter runs at call time. Every edge is a
          transition the server only accepts if it moves <strong>forward</strong> through phase
          order (intake → identity → &hellip; → handoff). Nothing you do here touches a real call
          until you promote a version to <code>PRODUCTION</code>.
        </p>
        <div className="onboarding-shortcuts">
          <span><kbd>N</kbd> add a node</span>
          <span><kbd>F</kbd> fit view</span>
          <span><kbd>⌘/Ctrl</kbd>+<kbd>S</kbd> save draft</span>
          <span><kbd>?</kbd> shortcuts</span>
        </div>
        <div className="onboarding-actions">
          <button type="button" className="onboarding-primary" onClick={onLoadExample}>
            Load an example graph
          </button>
          <button type="button" className="onboarding-secondary" onClick={onDismiss}>
            Start from a blank canvas
          </button>
        </div>
      </motion.div>
    </motion.div>
  );
}

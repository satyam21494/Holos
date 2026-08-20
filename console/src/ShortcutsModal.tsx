import { motion } from "framer-motion";

const SHORTCUTS: Array<[string, string]> = [
  ["N", "Add a node"],
  ["F", "Fit the canvas to every node"],
  ["T", "Tidy layout (re-lay left to right)"],
  ["⌘/Ctrl + S", "Save canvas as a new draft version"],
  ["Delete / Backspace", "Delete the selected node or edge"],
  ["?", "Toggle this panel"],
];

export function ShortcutsModal({ onDismiss }: { onDismiss: () => void }) {
  return (
    <motion.div
      className="onboarding-overlay"
      initial={{ opacity: 0 }}
      animate={{ opacity: 1 }}
      exit={{ opacity: 0 }}
      transition={{ duration: 0.15 }}
      onClick={onDismiss}
    >
      <motion.div
        className="shortcuts-card"
        initial={{ opacity: 0, y: 12, scale: 0.97 }}
        animate={{ opacity: 1, y: 0, scale: 1 }}
        transition={{ duration: 0.18, ease: "easeOut" }}
        onClick={(event) => event.stopPropagation()}
      >
        <h2>Keyboard shortcuts</h2>
        <dl className="shortcuts-list">
          {SHORTCUTS.map(([key, description]) => (
            <div className="shortcuts-row" key={key}>
              <dt>
                {key.split(" + ").map((part) => (
                  <kbd key={part}>{part}</kbd>
                ))}
              </dt>
              <dd>{description}</dd>
            </div>
          ))}
        </dl>
        <button type="button" className="onboarding-secondary" onClick={onDismiss}>
          Close
        </button>
      </motion.div>
    </motion.div>
  );
}

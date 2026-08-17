import { createRoot } from "react-dom/client";
import { GraphEditorApp } from "./GraphEditorApp";
import "@xyflow/react/dist/style.css";
import "./styles.css";

const container = document.getElementById("graph-editor-root");
if (container) {
  createRoot(container).render(<GraphEditorApp />);
}

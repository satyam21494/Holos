import type { FlowGraphDto } from "./api";

// The exact node/edge shape AgentApiTest already proves the server accepts (two nodes sharing one
// real, registered workflowKey, phase order strictly forward) — reused here so "Load example" is
// guaranteed to validate on save rather than risking a made-up graph FlowGraphValidator rejects.
export const EXAMPLE_GRAPH: FlowGraphDto = {
  nodes: [
    { id: "intake", phase: "INTAKE", workflowKey: "meter_reading_submission" },
    { id: "act", phase: "ACTION", workflowKey: "meter_reading_submission" },
  ],
  edges: [{ from: "intake", to: "act" }],
};

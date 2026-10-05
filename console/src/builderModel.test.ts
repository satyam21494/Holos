import { describe, expect, it } from "vitest";
import type { Node } from "@xyflow/react";
import type { FlowGraphDto, FlowTurnTraceDto, ToolCatalogDto } from "./api";
import { buildWalkthrough, diffGraphs, localOnlySettings, summarizeNodeRuns, validateGraph } from "./builderModel";

function node(id: string, data: Record<string, unknown>, x = 0): Node {
  return { id, type: "phaseNode", position: { x, y: 0 }, data };
}

const workflowData = {
  phase: "INTAKE",
  kind: "workflow",
  workflowKey: "verify_identity",
  label: "Verify identity",
} as const;

const tool: ToolCatalogDto = {
  toolName: "customer_profile",
  description: "Read a customer profile.",
  source: "FUNCTION",
  protocol: "BUILT_IN",
  workflowKey: null,
  authLevel: "VERIFIED",
  piiClass: "CONTACT",
  idempotency: "READ_ONLY",
  confirmationRequired: false,
  timeoutMs: 3000,
  maxAttempts: 2,
  industries: ["BFSI"],
  customToolId: null,
  enabled: true,
};

describe("builderModel", () => {
  it("blocks authoring-only control nodes from a server save", () => {
    const issues = validateGraph(
      [
        node("start", workflowData),
        node("route", { phase: "VALIDATION", kind: "condition", expression: "context.intent == 'support'" }, 240),
      ],
      [{ id: "edge", source: "start", target: "route", data: { when: null } }],
      [],
    );

    expect(issues.some((issue) => issue.id === "runtime-adapter-route" && issue.severity === "error")).toBe(true);
  });

  it("reports missing tool contracts without rejecting a healthy workflow chain", () => {
    const issues = validateGraph(
      [
        node("start", workflowData),
        node("profile", { phase: "ACTION", kind: "tool", toolName: "customer_profile" }, 240),
        node("finish", { phase: "RESULT", kind: "workflow", workflowKey: "verify_identity" }, 480),
      ],
      [
        { id: "one", source: "start", target: "profile", data: { when: null } },
        { id: "two", source: "profile", target: "finish", data: { when: "COMPLETED" } },
      ],
      [],
    );

    expect(issues.some((issue) => issue.id === "unknown-tool-profile")).toBe(true);
    expect(issues.some((issue) => issue.severity === "error" && issue.id === "root-count")).toBe(false);
  });

  it("builds a walkthrough from board order and tool policy without inventing runtime numbers", () => {
    const steps = buildWalkthrough(
      [
        node("tool", { phase: "ACTION", kind: "tool", toolName: "customer_profile" }, 200),
        node("start", workflowData, 0),
      ],
      [tool],
    );

    expect(steps.map((step) => step.nodeId)).toEqual(["start", "tool"]);
    expect(steps[0].detail).toBe("Runs workflow verify_identity");
    expect(steps[1].detail).toContain("VERIFIED gate");
    // A walkthrough is a reading aid: no latency, status, or variables may appear on it.
    for (const step of steps) {
      expect(Object.keys(step).sort()).toEqual(["detail", "kind", "label", "nodeId"]);
    }
  });

  it("summarises only what real test turns recorded", () => {
    const turn = (n: number, nodeId: string, status: string, latencyMs: number): FlowTurnTraceDto => ({
      turn: n, nodeId, nodeLabel: nodeId.toUpperCase(), nodeKind: "workflow", toolName: null, status,
      nextNodeId: null, flowComplete: false, latencyMs, messageOverridden: false, slotNames: [],
    });

    const summary = summarizeNodeRuns([
      turn(1, "a", "NEEDS_INPUT", 10),
      turn(2, "a", "REJECTED", 30),
      turn(3, "b", "HANDED_OFF", 7),
    ]);

    expect(summary).toEqual([
      { nodeId: "a", nodeLabel: "A", runs: 2, rejected: 1, handedOff: 0, averageLatencyMs: 20, maxLatencyMs: 30 },
      { nodeId: "b", nodeLabel: "B", runs: 1, rejected: 0, handedOff: 1, averageLatencyMs: 7, maxLatencyMs: 7 },
    ]);
    expect(summarizeNodeRuns([])).toEqual([]);
  });

  it("names settings the saved contract would drop instead of losing them silently", () => {
    const withExtras = node("start", { ...workflowData, expression: "x == 1", instructions: "  ", memoryScope: "tenant" });

    expect(localOnlySettings(withExtras)).toEqual(["Route expression", "Memory scope"]);
    const issues = validateGraph([withExtras], [], []);
    const issue = issues.find((candidate) => candidate.id === "local-only-start");
    expect(issue?.severity).toBe("warning");
    expect(issue?.detail).toContain("Route expression, Memory scope");
  });

  it("flags text the server would refuse, before a save", () => {
    const issues = validateGraph(
      [node("start", { ...workflowData, label: "x".repeat(81), successMessage: "y".repeat(501) })],
      [],
      [],
    );

    expect(issues.some((issue) => issue.id === "label-length-start" && issue.severity === "error")).toBe(true);
    expect(issues.some((issue) => issue.id === "message-length-success-start" && issue.severity === "error")).toBe(true);
  });

  it("diffs node and route changes against the loaded version", () => {
    const previous: FlowGraphDto = {
      nodes: [{ id: "start", phase: "INTAKE", workflowKey: "verify_identity", x: 0, y: 0 }],
      edges: [],
    };
    const next: FlowGraphDto = {
      nodes: [
        { id: "start", phase: "INTAKE", workflowKey: "verify_identity", x: 20, y: 0 },
        { id: "tool", phase: "ACTION", workflowKey: null, toolName: "customer_profile", x: 240, y: 0 },
      ],
      edges: [{ from: "start", to: "tool", when: "COMPLETED" }],
    };

    const changes = diffGraphs(previous, next);

    expect(changes.some((change) => change.kind === "changed" && change.label === "start")).toBe(true);
    expect(changes.some((change) => change.kind === "added" && change.label === "tool")).toBe(true);
    expect(changes.some((change) => change.subject === "edge" && change.kind === "added")).toBe(true);
  });
});

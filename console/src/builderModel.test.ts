import { describe, expect, it } from "vitest";
import type { Node } from "@xyflow/react";
import type { FlowGraphDto, ToolCatalogDto } from "./api";
import { buildTrace, diffGraphs, validateGraph } from "./builderModel";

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

  it("builds a deterministic trace from board order and tool policy", () => {
    const steps = buildTrace(
      [
        node("tool", { phase: "ACTION", kind: "tool", toolName: "customer_profile" }, 200),
        node("start", workflowData, 0),
      ],
      [tool],
    );

    expect(steps.map((step) => step.nodeId)).toEqual(["start", "tool"]);
    expect(steps[1].detail).toContain("VERIFIED gate");
    expect(steps[1].latencyMs).toBeGreaterThan(steps[0].latencyMs);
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

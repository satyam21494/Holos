import { describe, expect, it } from "vitest";
import { edgeLabel, layoutGraph, toGraphDto } from "./graphMapping";
import type { FlowGraphDto } from "./api";
import type { Edge, Node } from "@xyflow/react";

/**
 * The first frontend tests in this repository. They target the graph <-> canvas mapping because a
 * mistake there does not throw — it silently loses a node position or drops an edge condition, and
 * the author only finds out when a saved flow behaves differently from the one they drew.
 */
describe("edgeLabel", () => {
  it("labels branches but leaves the ordinary path unlabelled", () => {
    // Labelling every plain edge would put noise on every graph; leaving a branch unlabelled would
    // be genuinely ambiguous about which path runs when.
    expect(edgeLabel(null)).toBeUndefined();
    expect(edgeLabel("REJECTED")).toBe("on rejection");
    expect(edgeLabel("HANDED_OFF")).toBe("after handoff");
    expect(edgeLabel("COMPLETED")).toBe("on success");
  });
});

describe("layoutGraph", () => {
  it("uses stored positions when the graph carries them", () => {
    const graph: FlowGraphDto = {
      nodes: [
        { id: "check", phase: "VALIDATION", workflowKey: "w", x: 120, y: 260 },
        { id: "submit", phase: "ACTION", workflowKey: "w", x: 460, y: 140 },
      ],
      edges: [],
    };

    const { nodes } = layoutGraph(graph);

    expect(nodes[0].position).toEqual({ x: 120, y: 260 });
    expect(nodes[1].position).toEqual({ x: 460, y: 140 });
  });

  it("falls back to left-to-right for graphs authored before positions existed", () => {
    const graph: FlowGraphDto = {
      nodes: [
        { id: "a", phase: "INTAKE", workflowKey: "w" },
        { id: "b", phase: "ACTION", workflowKey: "w" },
      ],
      edges: [],
    };

    const { nodes } = layoutGraph(graph);

    expect(nodes[0].position).toEqual({ x: 40, y: 80 });
    expect(nodes[1].position).toEqual({ x: 300, y: 80 });
  });

  it("treats a partial position as no position rather than placing a node at zero", () => {
    // x without y is not a location. Coercing the missing half to 0 would silently park the node
    // in a corner, which reads as a layout bug rather than as missing data.
    const graph: FlowGraphDto = {
      nodes: [{ id: "a", phase: "INTAKE", workflowKey: "w", x: 500, y: null }],
      edges: [],
    };

    expect(layoutGraph(graph).nodes[0].position).toEqual({ x: 40, y: 80 });
  });

  it("carries edge conditions onto the canvas and gives each branch a distinct id", () => {
    const graph: FlowGraphDto = {
      nodes: [
        { id: "check", phase: "VALIDATION", workflowKey: "w" },
        { id: "submit", phase: "ACTION", workflowKey: "w" },
        { id: "escalate", phase: "HANDOFF", workflowKey: "w" },
      ],
      edges: [
        { from: "check", to: "submit", when: "COMPLETED" },
        { from: "check", to: "escalate", when: "REJECTED" },
      ],
    };

    const { edges } = layoutGraph(graph);

    expect(edges).toHaveLength(2);
    expect(edges[0].data).toEqual({ when: "COMPLETED" });
    expect(edges[1].data).toEqual({ when: "REJECTED" });
    expect(edges[0].label).toBe("on success");
    // Distinct ids matter: two branches out of one node would otherwise collide and React would
    // render only one of them.
    expect(edges[0].id).not.toBe(edges[1].id);
  });

  it("reads a legacy edge with no condition as unconditional", () => {
    const graph: FlowGraphDto = {
      nodes: [
        { id: "a", phase: "INTAKE", workflowKey: "w" },
        { id: "b", phase: "ACTION", workflowKey: "w" },
      ],
      edges: [{ from: "a", to: "b" }],
    };

    const { edges } = layoutGraph(graph);

    expect(edges[0].data).toEqual({ when: null });
    expect(edges[0].label).toBeUndefined();
  });
});

describe("toGraphDto", () => {
  const node = (id: string, x: number, y: number): Node => ({
    id,
    type: "phaseNode",
    position: { x, y },
    data: { phase: "INTAKE", workflowKey: "meter_reading_submission" },
  });

  it("persists the position a node was dragged to", () => {
    const dto = toGraphDto([node("a", 313, 207)], []);

    expect(dto.nodes[0]).toMatchObject({ id: "a", x: 313, y: 207 });
  });

  it("persists an edge condition, and null for an unconditional edge", () => {
    const edges: Edge[] = [
      { id: "e1", source: "a", target: "b", data: { when: "REJECTED" } },
      { id: "e2", source: "a", target: "c", data: { when: null } },
      { id: "e3", source: "a", target: "d" },
    ];

    const dto = toGraphDto([], edges);

    expect(dto.edges[0].when).toBe("REJECTED");
    expect(dto.edges[1].when).toBeNull();
    // An edge created before conditions existed carries no data at all; it must still serialize as
    // unconditional rather than undefined, which the server would reject as a malformed body.
    expect(dto.edges[2].when).toBeNull();
  });

  it("round-trips a branching graph without losing positions or conditions", () => {
    const original: FlowGraphDto = {
      nodes: [
        { id: "check", phase: "VALIDATION", workflowKey: "w", x: 120, y: 260 },
        { id: "submit", phase: "ACTION", workflowKey: "w", x: 460, y: 140 },
        { id: "escalate", phase: "HANDOFF", workflowKey: "w", x: 460, y: 380 },
      ],
      edges: [
        { from: "check", to: "submit", when: "COMPLETED" },
        { from: "check", to: "escalate", when: "REJECTED" },
      ],
    };

    const laid = layoutGraph(original);
    const roundTripped = toGraphDto(laid.nodes, laid.edges);

    expect(roundTripped.nodes).toEqual(original.nodes);
    expect(roundTripped.edges).toEqual(original.edges);
  });
});

describe("node contract round trip", () => {
  const node = (data: Record<string, unknown>): Node => ({
    id: "submit",
    type: "phaseNode",
    position: { x: 10, y: 20 },
    data: { phase: "INTAKE", workflowKey: "meter_reading_submission", ...data } as unknown as Node["data"],
  });

  it("sends and restores the display name and both spoken overrides", () => {
    const dto = toGraphDto(
      [node({ label: "Take the reading", successMessage: "Thanks, got it.", failureMessage: "Try again." })],
      [],
    );

    expect(dto.nodes[0]).toMatchObject({
      label: "Take the reading",
      successMessage: "Thanks, got it.",
      failureMessage: "Try again.",
    });
    const back = layoutGraph(dto).nodes[0].data as Record<string, unknown>;
    expect(back.label).toBe("Take the reading");
    expect(back.successMessage).toBe("Thanks, got it.");
    expect(back.failureMessage).toBe("Try again.");
  });

  it("omits blank settings instead of sending empty strings", () => {
    const dto = toGraphDto([node({ label: "  ", successMessage: "", failureMessage: undefined })], []);

    expect(dto.nodes[0]).not.toHaveProperty("label");
    expect(dto.nodes[0]).not.toHaveProperty("successMessage");
    expect(dto.nodes[0]).not.toHaveProperty("failureMessage");
  });

  it("never sends editor-only settings the server would reject", () => {
    const dto = toGraphDto(
      [node({ expression: "x == 1", instructions: "do it", knowledgeSource: "kb", timeoutMs: 9000, maxAttempts: 3, inputSchema: "{}", memoryScope: "tenant" })],
      [],
    );

    const sent = Object.keys(dto.nodes[0]).sort();
    expect(sent).toEqual(["id", "phase", "workflowKey", "x", "y"]);
  });

  it("states the contract version it was written against", () => {
    expect(toGraphDto([node({})], []).contractVersion).toBe(1);
  });
});

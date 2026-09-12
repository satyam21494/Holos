import { describe, expect, it } from 'vitest';
import { EXAMPLE_GRAPH } from './exampleGraph';
import { layoutGraph, toGraphDto } from './graphMapping';

describe('claims sandbox example', () => {
  it('preserves all eleven steps and fourteen routes through canvas mapping', () => {
    const laid = layoutGraph(EXAMPLE_GRAPH);
    const saved = toGraphDto(laid.nodes, laid.edges);
    expect(saved.nodes).toHaveLength(11);
    expect(saved.edges).toHaveLength(14);
    expect(saved.edges.filter(e=>e.when==='REJECTED')).toHaveLength(5);
    expect(saved.nodes.every(n=>n.workflowKey?.startsWith('example_claim_'))).toBe(true);
  });
  it('has one entry, distinct workflow keys, and an SMS opt-out path', () => {
    const destinations = new Set(EXAMPLE_GRAPH.edges.map(e=>e.to));
    expect(EXAMPLE_GRAPH.nodes.filter(n=>!destinations.has(n.id)).map(n=>n.id)).toEqual(['intake']);
    expect(new Set(EXAMPLE_GRAPH.nodes.map(n=>n.workflowKey)).size).toBe(11);
    expect(EXAMPLE_GRAPH.edges).toContainEqual({from:'consent',to:'close',when:'REJECTED'});
  });
});

import { describe, expect, it } from 'vitest';
import { AGENT_TEMPLATES, filterTemplates, TEMPLATE_GUARDRAILS, templateSafetyScenario } from './agentTemplates';
describe('agent template catalog', () => {
  it('has ten unique industry templates matching replay assets', () => {
    expect(AGENT_TEMPLATES).toHaveLength(10);
    expect(new Set(AGENT_TEMPLATES.map(t=>t.id)).size).toBe(10);
    for(const t of AGENT_TEMPLATES) { expect(t.steps.length).toBeGreaterThan(3); expect(t.requirements.length).toBeGreaterThan(1); expect(t.goal.length).toBeGreaterThan(50); }
  });
  it('combines query, industry, and use case filters', () => {
    expect(filterTemplates('lost card', 'banking', 'Account support').map(t=>t.id)).toEqual(['banking']);
    expect(filterTemplates('', '', 'Appointments')).toHaveLength(2);
    expect(filterTemplates('not-a-template', '', '')).toEqual([]);
  });
  it('requires confirmation, opt out handling, and no invented tool results', () => {
    expect(TEMPLATE_GUARDRAILS).toContain('confirmation before external writes');
    expect(TEMPLATE_GUARDRAILS).toContain('Respect opt-out');
    expect(TEMPLATE_GUARDRAILS).toContain('Never invent');
  });
});
describe('template safety scenario', () => {
  it('is a valid server test case for every template and asserts only the published guardrails', () => {
    for (const template of AGENT_TEMPLATES) {
      const scenario = templateSafetyScenario(template, 'agent-1');
      expect(scenario.agentId).toBe('agent-1');
      expect(scenario.name.length).toBeLessThanOrEqual(200);
      expect(scenario.description.length).toBeLessThanOrEqual(1000);
      expect(scenario.turns.length).toBeGreaterThan(0);
      for (const turn of scenario.turns) {
        expect(turn.input.trim()).not.toBe('');
        expect(turn.mustNotContain.every(value => value.trim() !== '')).toBe(true);
        // No outcome or status is asserted: that depends on the workflow the proposal picked.
        expect(turn).not.toHaveProperty('expectedStatus');
        expect(turn).not.toHaveProperty('mustContain');
      }
    }
    expect(TEMPLATE_GUARDRAILS).toContain('Never request a PIN, CVV, password');
  });
});

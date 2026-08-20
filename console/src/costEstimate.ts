/**
 * Illustrative per-minute cost/latency estimate shown next to the voice/model fields — a static
 * rate table, not a call to any billing or provider API. Numbers are rounded, published industry
 * ballpark figures (STT + LLM + TTS blended per minute of talk time), meant to give a builder a
 * feel for "this configuration is roughly X" while they pick a model, not an invoice. There is no
 * backend for this yet; if/when Holos meters real per-tenant usage, that should replace this, not
 * extend it.
 */

export type AutosaveStatus = "idle" | "pending" | "saving" | "saved" | "error";

interface ModelRate {
  costPerMinuteUsd: number;
  latencyMs: number;
}

const LLM_RATES: Record<string, ModelRate> = {
  default: { costPerMinuteUsd: 0.045, latencyMs: 650 },
  "gpt-4o": { costPerMinuteUsd: 0.06, latencyMs: 550 },
  "gpt-4o-mini": { costPerMinuteUsd: 0.02, latencyMs: 350 },
  "gpt-4.1": { costPerMinuteUsd: 0.075, latencyMs: 700 },
  "claude-sonnet": { costPerMinuteUsd: 0.055, latencyMs: 600 },
  "claude-haiku": { costPerMinuteUsd: 0.018, latencyMs: 320 },
};

// Flat, provider-agnostic — this table isn't trying to price specific voice vendors, only to give
// a directionally-useful number, so every non-empty voiceId gets the same "you picked a specific
// voice" premium over the platform default.
const VOICE_RATE: ModelRate = { costPerMinuteUsd: 0.018, latencyMs: 150 };
const DEFAULT_VOICE_RATE: ModelRate = { costPerMinuteUsd: 0.012, latencyMs: 120 };

function llmRateFor(llmModel: string): ModelRate {
  const key = llmModel.trim().toLowerCase();
  if (!key) return LLM_RATES.default;
  const match = Object.keys(LLM_RATES).find((k) => key.includes(k));
  return match ? LLM_RATES[match] : LLM_RATES.default;
}

export interface CallCostEstimate {
  costPerMinuteUsd: number;
  latencyMs: number;
}

export function estimateCallCost(voiceId: string, llmModel: string): CallCostEstimate {
  const llm = llmRateFor(llmModel);
  const voice = voiceId.trim() ? VOICE_RATE : DEFAULT_VOICE_RATE;
  return {
    costPerMinuteUsd: llm.costPerMinuteUsd + voice.costPerMinuteUsd,
    latencyMs: llm.latencyMs + voice.latencyMs,
  };
}

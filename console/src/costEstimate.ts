/**
 * Looks up the real, sourced per-minute figure from the backend model catalog
 * (com.holos.models.ModelCatalogService / GET /api/v1/models) — not a guessed rate table. This
 * file used to hold its own invented LLM_RATES/VOICE_RATE numbers; that was exactly the "fabricate
 * a plausible-looking rate table" move docs/production-readiness-delta.md already documented this
 * codebase refusing to make on the backend, so it shouldn't have stood here on the frontend either.
 * Now it's a pure lookup against the real catalog the Model dropdown in AgentSidebar is built from.
 */

import type { ModelCatalogEntryDto } from "./api";

export type AutosaveStatus = "idle" | "pending" | "saving" | "saved" | "error";

export interface CallCostEstimate {
  displayName: string;
  integrationStatus: ModelCatalogEntryDto["integrationStatus"];
  lowUsd: number;
  highUsd: number;
}

/**
 * Blank `llmModel` means "workspace default", which today is always whichever single catalog entry
 * is LIVE (see ModelCatalogService's own javadoc on why there's only ever one). A non-blank value
 * is matched by modelId against the dropdown-populated catalog; returns null if the catalog hasn't
 * loaded yet or the value doesn't match any known entry (a hand-typed value predating this dropdown,
 * for instance) — callers should render nothing rather than guess in that case.
 */
export function estimateCallCost(
  llmModel: string,
  catalog: ModelCatalogEntryDto[] | null,
): CallCostEstimate | null {
  if (!catalog || catalog.length === 0) {
    return null;
  }
  const key = llmModel.trim().toLowerCase();
  const entry = key
    ? catalog.find((model) => model.modelId.toLowerCase() === key)
    : catalog.find((model) => model.integrationStatus === "LIVE");
  if (!entry) {
    return null;
  }
  return {
    displayName: entry.displayName,
    integrationStatus: entry.integrationStatus,
    lowUsd: entry.aiCostPerMinute.lowUsd,
    highUsd: entry.aiCostPerMinute.highUsd,
  };
}

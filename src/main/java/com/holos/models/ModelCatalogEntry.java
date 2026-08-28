package com.holos.models;

import java.util.Objects;

/**
 * One model a tenant could pick for an agent's "brain" — what {@code AgentVoiceConfig.llmModel}
 * accepts as free text today with no catalog behind it (see that class's own javadoc: "Holos has no
 * voice or model registry yet"). This is that registry's read side: informational pricing/status,
 * not a validation allow-list — {@code AgentVoiceConfig} still accepts any non-blank string, so a
 * value not listed here is not rejected, only unexplained to the person picking it.
 *
 * @param aiCostPerMinute the AI model's own inference cost only — excludes telephony, which varies
 *                        by carrier/route and is returned as a separate line in
 *                        {@link ModelCatalogResponse}, not blended into this figure
 */
public record ModelCatalogEntry(
        ModelProviderName provider,
        String modelId,
        String displayName,
        ModelCategory category,
        ModelIntegrationStatus integrationStatus,
        CostPerMinuteEstimate aiCostPerMinute,
        String notes
) {
    public ModelCatalogEntry {
        Objects.requireNonNull(provider, "provider");
        Objects.requireNonNull(modelId, "modelId");
        Objects.requireNonNull(displayName, "displayName");
        Objects.requireNonNull(category, "category");
        Objects.requireNonNull(integrationStatus, "integrationStatus");
        Objects.requireNonNull(aiCostPerMinute, "aiCostPerMinute");
        Objects.requireNonNull(notes, "notes");
    }
}

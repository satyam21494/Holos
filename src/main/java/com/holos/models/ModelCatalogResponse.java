package com.holos.models;

import java.util.List;
import java.util.Objects;

public record ModelCatalogResponse(
        List<ModelCatalogEntry> models,
        List<TelephonyCostEstimate> telephonyEstimates,
        String disclaimer
) {
    public ModelCatalogResponse {
        models = List.copyOf(Objects.requireNonNull(models, "models"));
        telephonyEstimates = List.copyOf(Objects.requireNonNull(telephonyEstimates, "telephonyEstimates"));
        Objects.requireNonNull(disclaimer, "disclaimer");
    }
}

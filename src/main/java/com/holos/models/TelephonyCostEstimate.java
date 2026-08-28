package com.holos.models;

import com.holos.tenant.market.MarketProfile;
import java.util.Objects;

/**
 * The other half of a real per-minute call cost, deliberately kept separate from
 * {@link ModelCatalogEntry#aiCostPerMinute} rather than blended into one number — carrier, route,
 * and volume tier change this independently of which AI model is running, exactly the same
 * {@link MarketProfile}-keyed split {@code MarketRoutedSmsProviderPort} already uses for SMS.
 */
public record TelephonyCostEstimate(MarketProfile market, CostPerMinuteEstimate costPerMinute) {

    public TelephonyCostEstimate {
        Objects.requireNonNull(market, "market");
        Objects.requireNonNull(costPerMinute, "costPerMinute");
    }
}

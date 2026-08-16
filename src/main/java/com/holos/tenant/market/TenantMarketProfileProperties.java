package com.holos.tenant.market;

import java.util.LinkedHashMap;
import java.util.Map;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Per-tenant market profile, keyed by tenant id:
 *
 * <pre>
 *   agent.market.tenants.torrent-power: INDIA
 *   agent.market.tenants.acme-global: GLOBAL
 * </pre>
 *
 * <p>An unlisted tenant defaults to {@link MarketProfile#INDIA} — see
 * {@link TenantMarketProfileProvider} — matching the reasoning already established for
 * {@code agent.utilities.tenants}: a tenant onboarded without this configured should behave
 * sensibly, not fail closed or silently pick the wrong market's providers.
 *
 * <p>Spring's relaxed binder rejects any value that is not exactly {@code INDIA} or {@code GLOBAL}
 * at startup — a typo here fails the deployment before any call arrives, not on a live one.
 */
@ConfigurationProperties(prefix = "agent.market")
public class TenantMarketProfileProperties {

    private Map<String, MarketProfile> tenants = new LinkedHashMap<>();

    public Map<String, MarketProfile> getTenants() {
        return tenants;
    }

    public void setTenants(Map<String, MarketProfile> tenants) {
        this.tenants = tenants == null ? new LinkedHashMap<>() : tenants;
    }
}

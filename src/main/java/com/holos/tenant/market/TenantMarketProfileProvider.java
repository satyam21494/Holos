package com.holos.tenant.market;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.stereotype.Service;

/**
 * Resolves which market a tenant belongs to, defaulting to {@link MarketProfile#INDIA} for a tenant
 * that has not been configured — the same "unconfigured must still behave sensibly" rule
 * {@link com.holos.tenant.policy.TenantPolicyProvider} already applies to utilities policy.
 */
@Service
@EnableConfigurationProperties(TenantMarketProfileProperties.class)
public class TenantMarketProfileProvider {

    private final TenantMarketProfileProperties properties;

    public TenantMarketProfileProvider(TenantMarketProfileProperties properties) {
        this.properties = properties;
    }

    public MarketProfile marketProfileFor(String tenantId) {
        if (tenantId == null) {
            return MarketProfile.INDIA;
        }
        return properties.getTenants().getOrDefault(tenantId, MarketProfile.INDIA);
    }
}

package com.bankvoiceagent.tenant.policy;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.stereotype.Service;

/**
 * Resolves the operating policy for a tenant, falling back field by field to the defaults.
 *
 * <p>Field-level fallback rather than all-or-nothing: a tenant that only needs a different
 * consumption threshold should not have to restate every other value, and a restated value is a
 * value that drifts.
 */
@Service
@EnableConfigurationProperties(TenantPolicyProperties.class)
public class TenantPolicyProvider {

    private final TenantPolicyProperties properties;

    public TenantPolicyProvider(TenantPolicyProperties properties) {
        this.properties = properties;
    }

    public UtilityPolicy utilityPolicyFor(String tenantId) {
        UtilityPolicy defaults = UtilityPolicy.defaults();
        TenantPolicyProperties.Entry entry = tenantId == null ? null : properties.getTenants().get(tenantId);
        if (entry == null) {
            return defaults;
        }
        return new UtilityPolicy(
                entry.getEnabledWorkflows().isEmpty() ? defaults.enabledWorkflows() : entry.getEnabledWorkflows(),
                entry.getImplausibleIncrease() == null ? defaults.implausibleIncrease() : entry.getImplausibleIncrease(),
                entry.getMeterDigitsMin() == null ? defaults.meterDigitsMin() : entry.getMeterDigitsMin(),
                entry.getMeterDigitsMax() == null ? defaults.meterDigitsMax() : entry.getMeterDigitsMax(),
                entry.getNotableIncreaseRatio() == null ? defaults.notableIncreaseRatio() : entry.getNotableIncreaseRatio(),
                entry.getAcceptsSelfReadings() == null ? defaults.acceptsSelfReadings() : entry.getAcceptsSelfReadings()
        );
    }
}

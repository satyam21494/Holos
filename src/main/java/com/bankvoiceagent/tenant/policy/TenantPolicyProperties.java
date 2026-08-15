package com.bankvoiceagent.tenant.policy;

import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Per-tenant utilities policy, keyed by tenant id:
 *
 * <pre>
 *   agent.utilities.tenants.torrent-power.implausible-increase: 250000
 *   agent.utilities.tenants.torrent-power.enabled-workflows: outage_report,outage_status_by_address
 *   agent.utilities.tenants.city-gas.accepts-self-readings: false
 * </pre>
 *
 * <p>Configuration rather than the tenant table for now: these are operational tuning values an
 * integrator sets while standing a tenant up, and putting them in config keeps onboarding a new
 * distribution company to a deployment change rather than a migration. Moving them into tenant
 * onboarding is the natural next step once the values stop changing weekly.
 */
@ConfigurationProperties(prefix = "agent.utilities")
public class TenantPolicyProperties {

    private Map<String, Entry> tenants = new LinkedHashMap<>();

    public Map<String, Entry> getTenants() {
        return tenants;
    }

    public void setTenants(Map<String, Entry> tenants) {
        this.tenants = tenants == null ? new LinkedHashMap<>() : tenants;
    }

    /** Null means "not configured", so the default is used rather than a zero. */
    public static class Entry {
        private Set<String> enabledWorkflows = new LinkedHashSet<>();
        private Long implausibleIncrease;
        private Integer meterDigitsMin;
        private Integer meterDigitsMax;
        private Double notableIncreaseRatio;
        private Boolean acceptsSelfReadings;

        public Set<String> getEnabledWorkflows() { return enabledWorkflows; }
        public void setEnabledWorkflows(Set<String> enabledWorkflows) {
            this.enabledWorkflows = enabledWorkflows == null ? new LinkedHashSet<>() : enabledWorkflows;
        }
        public Long getImplausibleIncrease() { return implausibleIncrease; }
        public void setImplausibleIncrease(Long implausibleIncrease) { this.implausibleIncrease = implausibleIncrease; }
        public Integer getMeterDigitsMin() { return meterDigitsMin; }
        public void setMeterDigitsMin(Integer meterDigitsMin) { this.meterDigitsMin = meterDigitsMin; }
        public Integer getMeterDigitsMax() { return meterDigitsMax; }
        public void setMeterDigitsMax(Integer meterDigitsMax) { this.meterDigitsMax = meterDigitsMax; }
        public Double getNotableIncreaseRatio() { return notableIncreaseRatio; }
        public void setNotableIncreaseRatio(Double notableIncreaseRatio) { this.notableIncreaseRatio = notableIncreaseRatio; }
        public Boolean getAcceptsSelfReadings() { return acceptsSelfReadings; }
        public void setAcceptsSelfReadings(Boolean acceptsSelfReadings) { this.acceptsSelfReadings = acceptsSelfReadings; }
    }
}

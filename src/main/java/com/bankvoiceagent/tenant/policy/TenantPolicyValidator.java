package com.bankvoiceagent.tenant.policy;

import com.bankvoiceagent.workflow.LifecycleWorkflowRegistry;
import jakarta.annotation.PostConstruct;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import org.springframework.stereotype.Component;

/**
 * Refuses to start when a tenant's {@code enabled-workflows} names a workflow that does not exist.
 *
 * <p>This exists because the failure is silent and inverted. {@link UtilityPolicy#allows} treats an
 * unlisted key as "not enabled", so a single typo — {@code outage_status} for
 * {@code outage_status_by_address} — does not error, it quietly makes that workflow unreachable for
 * that tenant. Callers then get handed to a person for something the agent was deployed to handle,
 * and nothing in the logs says why. A misspelled key is always a mistake, so it is worth failing the
 * deployment over rather than discovering it from call volume.
 */
@Component
public class TenantPolicyValidator {

    private final TenantPolicyProperties properties;
    private final LifecycleWorkflowRegistry registry;

    public TenantPolicyValidator(TenantPolicyProperties properties, LifecycleWorkflowRegistry registry) {
        this.properties = properties;
        this.registry = registry;
    }

    @PostConstruct
    public void validate() {
        Set<String> unknown = new TreeSet<>();
        properties.getTenants().forEach((tenantId, entry) ->
                entry.getEnabledWorkflows().stream()
                        .filter(key -> registry.find(key).isEmpty())
                        .forEach(key -> unknown.add(tenantId + " -> " + key)));

        if (!unknown.isEmpty()) {
            List<String> known = registry.registeredKeys();
            throw new IllegalStateException(
                    "agent.utilities.tenants names workflows that do not exist: " + unknown
                            + ". A workflow key that does not match is treated as not enabled, which "
                            + "would silently take it off the phone. Known keys: " + known + ".");
        }
    }
}

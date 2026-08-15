package com.bankvoiceagent.workflow;

import com.bankvoiceagent.domain.CallIntent;
import com.bankvoiceagent.industry.IndustryType;
import jakarta.annotation.PostConstruct;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.springframework.stereotype.Component;

/**
 * Index of the lifecycle workflows a spoken conversation can reach.
 *
 * <p>Keyed by industry as well as intent, so the same spoken intent resolves to the workflow
 * belonging to the caller's tenant. "My power is out" must never reach a telecom fault workflow
 * because the utilities one happened to register first.
 *
 * <p>A workflow with no {@code servesIntent()} is registered by key but unreachable by voice, which
 * is the correct state for one that is not yet safe to expose to a caller.
 */
@Component
public class LifecycleWorkflowRegistry {

    private final List<LifecycleWorkflow> discovered;
    private final Map<String, LifecycleWorkflow> byKey = new LinkedHashMap<>();
    private final Map<IndustryType, Map<CallIntent, LifecycleWorkflow>> byIndustryAndIntent =
            new EnumMap<>(IndustryType.class);

    public LifecycleWorkflowRegistry(List<LifecycleWorkflow> discovered) {
        this.discovered = discovered;
    }

    @PostConstruct
    void index() {
        for (LifecycleWorkflow workflow : discovered) {
            LifecycleWorkflow previousKey = byKey.put(workflow.workflowKey(), workflow);
            if (previousKey != null) {
                throw new IllegalStateException("Duplicate workflow key: " + workflow.workflowKey());
            }

            workflow.servesIntent().ifPresent(intent -> {
                Map<CallIntent, LifecycleWorkflow> forIndustry =
                        byIndustryAndIntent.computeIfAbsent(workflow.industry(), ignored -> new EnumMap<>(CallIntent.class));
                LifecycleWorkflow previous = forIndustry.put(intent, workflow);
                if (previous != null) {
                    throw new IllegalStateException(
                            "Two workflows claim intent " + intent + " for " + workflow.industry().slug()
                                    + ": " + previous.workflowKey() + " and " + workflow.workflowKey());
                }
            });
        }
    }

    public Optional<LifecycleWorkflow> find(String workflowKey) {
        return Optional.ofNullable(byKey.get(workflowKey));
    }

    public Optional<LifecycleWorkflow> forIntent(IndustryType industry, CallIntent intent) {
        return Optional.ofNullable(byIndustryAndIntent.get(industry))
                .map(forIndustry -> forIndustry.get(intent));
    }

    /** Every registered key, so configuration that names one can be checked against reality. */
    public List<String> registeredKeys() {
        return List.copyOf(byKey.keySet());
    }

    public List<LifecycleWorkflow> reachableBy(IndustryType industry) {
        return List.copyOf(byIndustryAndIntent.getOrDefault(industry, Map.of()).values());
    }
}

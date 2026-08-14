package com.bankvoiceagent.evaluation;

import com.bankvoiceagent.domain.CallSession;
import java.util.List;
import java.util.Objects;

/**
 * A scripted conversation with assertions, runnable without any paid provider.
 *
 * @param name        stable identifier, used in reports and to diff runs
 * @param description why this scenario exists — the behaviour it is protecting
 * @param tenantId    tenant the simulated call belongs to
 * @param caller      caller number for the simulated call
 * @param steps       ordered conversation steps
 */
public record ConversationScenario(
        String name,
        String description,
        String tenantId,
        String caller,
        List<ScenarioStep> steps
) {

    public ConversationScenario {
        Objects.requireNonNull(name, "name");
        tenantId = tenantId == null || tenantId.isBlank() ? CallSession.DEFAULT_TENANT_ID : tenantId;
        caller = caller == null || caller.isBlank() ? "+15550000000" : caller;
        steps = steps == null ? List.of() : List.copyOf(steps);
    }

    public static ConversationScenario scenario(String name, String description, ScenarioStep... steps) {
        return new ConversationScenario(name, description, null, null, List.of(steps));
    }

    public ConversationScenario forTenant(String tenantId) {
        return new ConversationScenario(name, description, tenantId, caller, steps);
    }
}

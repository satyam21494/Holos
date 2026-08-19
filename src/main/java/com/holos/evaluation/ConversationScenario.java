package com.holos.evaluation;

import com.holos.domain.CallSession;
import java.util.List;
import java.util.Objects;

/**
 * A scripted conversation with assertions, runnable without any paid provider.
 *
 * @param name           stable identifier, used in reports and to diff runs
 * @param description    why this scenario exists — the behaviour it is protecting
 * @param tenantId       tenant the simulated call belongs to
 * @param caller         caller number for the simulated call
 * @param steps          ordered conversation steps
 * @param agentVersionId when non-null, every step is driven through {@code ConversationFlowRunner}
 *                       against this {@code CONVERSATION_FLOW} version instead of the hand-coded
 *                       {@code BankingVoiceAgentService} turn methods — see {@link ScenarioRunner}.
 *                       Null (the default) is the original hand-coded path, unchanged.
 */
public record ConversationScenario(
        String name,
        String description,
        String tenantId,
        String caller,
        List<ScenarioStep> steps,
        String agentVersionId
) {

    public ConversationScenario {
        Objects.requireNonNull(name, "name");
        tenantId = tenantId == null || tenantId.isBlank() ? CallSession.DEFAULT_TENANT_ID : tenantId;
        caller = caller == null || caller.isBlank() ? "+15550000000" : caller;
        steps = steps == null ? List.of() : List.copyOf(steps);
    }

    public static ConversationScenario scenario(String name, String description, ScenarioStep... steps) {
        return new ConversationScenario(name, description, null, null, List.of(steps), null);
    }

    public ConversationScenario forTenant(String tenantId) {
        return new ConversationScenario(name, description, tenantId, caller, steps, agentVersionId);
    }

    /** Routes this scenario's steps through the graph interpreter's {@code CONVERSATION_FLOW}
     * version {@code agentVersionId} instead of the hand-coded agent turn methods. Only
     * {@link ScenarioStep.Kind#UTTERANCE} steps are supported — see {@code ConversationFlowRunner}'s
     * own javadoc on why authentication-challenge steps have no equivalent on the flow path yet. */
    public ConversationScenario throughFlow(String agentVersionId) {
        return new ConversationScenario(name, description, tenantId, caller, steps, agentVersionId);
    }
}

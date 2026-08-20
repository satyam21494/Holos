package com.holos.conductor;

import java.util.Optional;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

/** Default implementation: drafts nothing unless an operator explicitly configures a provider —
 * model inference is opt-in, the same rule every provider integration in this codebase follows. */
@Component
@ConditionalOnProperty(name = "agent.conductor.draft.provider", havingValue = "disabled", matchIfMissing = true)
public class DisabledAgentDraftPort implements AgentDraftPort {

    @Override
    public Optional<AgentDraft> draft(AgentDraftRequest request) {
        return Optional.empty();
    }

    @Override
    public String providerName() {
        return "disabled";
    }
}

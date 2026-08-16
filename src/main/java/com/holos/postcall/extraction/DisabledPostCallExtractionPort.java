package com.holos.postcall.extraction;

import java.util.Optional;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

/**
 * Default implementation: never proposes anything, so post-call extraction produces no field values
 * unless an operator explicitly configures a provider — model inference is opt-in, the same rule
 * every other new provider integration in this codebase already follows.
 */
@Component
@ConditionalOnProperty(
        name = "agent.post-call.extraction.provider",
        havingValue = "disabled",
        matchIfMissing = true
)
public class DisabledPostCallExtractionPort implements PostCallExtractionPort {

    @Override
    public Optional<ExtractionProposal> extract(ExtractionEvaluationRequest request) {
        return Optional.empty();
    }

    @Override
    public String providerName() {
        return "disabled";
    }
}

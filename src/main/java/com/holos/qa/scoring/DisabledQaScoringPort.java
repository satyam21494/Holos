package com.holos.qa.scoring;

import java.util.Optional;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

/**
 * Default implementation: never proposes anything, so AI QA scoring produces no scores unless an
 * operator explicitly configures a provider — model inference is opt-in, the same rule every other
 * new provider integration in this codebase already follows.
 */
@Component
@ConditionalOnProperty(
        name = "agent.qa.scoring.provider",
        havingValue = "disabled",
        matchIfMissing = true
)
public class DisabledQaScoringPort implements QaScoringPort {

    @Override
    public Optional<QaScoringProposal> score(QaScoringRequest request) {
        return Optional.empty();
    }

    @Override
    public String providerName() {
        return "disabled";
    }
}

package com.bankvoiceagent.orchestration.inference;

import java.util.Optional;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

/**
 * Default implementation: never proposes anything, so the platform runs entirely on deterministic
 * classification unless an operator explicitly configures a provider.
 *
 * <p>This is the shipped default on purpose — model inference is opt-in, per the rule that new
 * provider integrations are disabled by default.
 */
@Component
@ConditionalOnProperty(
        name = "agent.orchestration.intent-inference.provider",
        havingValue = "disabled",
        matchIfMissing = true
)
public class DisabledIntentInferencePort implements IntentInferencePort {

    @Override
    public Optional<IntentProposal> inferIntent(IntentInferenceRequest request) {
        return Optional.empty();
    }

    @Override
    public String providerName() {
        return "disabled";
    }
}

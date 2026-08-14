package com.bankvoiceagent.orchestration.inference;

import com.bankvoiceagent.domain.CallIntent;
import java.util.List;
import java.util.Set;

/**
 * Bounded input for one inference call.
 *
 * <p>The utterance is already redacted by {@link com.bankvoiceagent.service.TranscriptRedactor}
 * before it reaches here, and the pipeline truncates it to a configured maximum, so prompt size
 * stays predictable and no raw OTP, PIN, CVV, or card number can reach a provider.
 *
 * @param redactedUtterance redacted, length-bounded customer utterance
 * @param allowedIntents    the closed set the provider must choose from
 * @param recentIntents     a short window of prior intents for context, oldest first
 * @param language          detected language tag, so the provider need not re-detect it
 */
public record IntentInferenceRequest(
        String redactedUtterance,
        Set<CallIntent> allowedIntents,
        List<CallIntent> recentIntents,
        String language
) {

    public IntentInferenceRequest {
        allowedIntents = allowedIntents == null ? Set.of() : Set.copyOf(allowedIntents);
        recentIntents = recentIntents == null ? List.of() : List.copyOf(recentIntents);
    }
}

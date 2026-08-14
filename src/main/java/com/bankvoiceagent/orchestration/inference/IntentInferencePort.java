package com.bankvoiceagent.orchestration.inference;

import java.util.Optional;

/**
 * Provider boundary for schema-constrained intent inference.
 *
 * <p>Implementations must return a value drawn from a fixed schema (a known {@link
 * com.bankvoiceagent.domain.CallIntent} plus a confidence), never free text that the runtime has to
 * parse loosely. An implementation that cannot answer within its budget returns
 * {@link Optional#empty()} rather than guessing, so the caller falls back to the deterministic
 * classification.
 *
 * <p>Implementations must not throw for provider failures, timeouts, or malformed responses: those
 * are ordinary outcomes on a live call and must degrade to empty.
 */
public interface IntentInferencePort {

    Optional<IntentProposal> inferIntent(IntentInferenceRequest request);

    /** Short provider name recorded on the evaluation trace. */
    String providerName();
}

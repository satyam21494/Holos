package com.holos.postcall.extraction;

import java.util.Optional;

/**
 * Provider boundary for schema-constrained post-call extraction.
 *
 * <p>Implementations must return raw field-key/value pairs for the caller to validate — never
 * pre-validated data the runtime is expected to trust — and an implementation that cannot answer
 * within its budget returns {@link Optional#empty()} rather than guessing.
 *
 * <p>Implementations must not throw for provider failures, timeouts, or malformed responses: those
 * are ordinary outcomes and must degrade to empty, the same contract {@code IntentInferencePort}
 * already establishes.
 */
public interface PostCallExtractionPort {

    Optional<ExtractionProposal> extract(ExtractionEvaluationRequest request);

    /** Short provider name recorded on the evaluation trace. */
    String providerName();
}

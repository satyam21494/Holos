package com.holos.qa.scoring;

import java.util.Optional;

/**
 * Provider boundary for schema-constrained AI QA scoring.
 *
 * <p>Implementations must return raw, per-criterion score/evidence pairs for the caller to
 * validate — never pre-validated data the runtime is expected to trust — and an implementation
 * that cannot answer within its budget returns {@link Optional#empty()} rather than guessing.
 *
 * <p>Implementations must not throw for provider failures, timeouts, or malformed responses: those
 * are ordinary outcomes and must degrade to empty, the same contract {@code PostCallExtractionPort}
 * already establishes.
 */
public interface QaScoringPort {

    Optional<QaScoringProposal> score(QaScoringRequest request);

    /** Short provider name recorded on the evaluation trace. */
    String providerName();
}

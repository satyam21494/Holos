package com.holos.domain;

/**
 * Coarse read of how the customer sounds. Used to bias toward a human, never to change what a
 * workflow is allowed to do.
 *
 * <p>Lives in {@code domain}, not {@code orchestration} (which computes it): a domain type
 * consumed by {@link CallSession} cannot depend on the orchestration package without creating a
 * package cycle, since {@code orchestration} already depends on {@code domain} for
 * {@link CallIntent} and friends — the same reasoning that already keeps {@code CallIntent} itself
 * in {@code domain} rather than in whatever package first classifies it.
 */
public enum SentimentSignal {
    NEUTRAL,
    FRUSTRATED,
    DISTRESSED
}

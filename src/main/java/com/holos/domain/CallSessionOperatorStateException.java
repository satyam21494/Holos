package com.holos.domain;

/**
 * Thrown by {@link CallSession}'s takeover/accept/resume methods when the requested transition
 * doesn't follow from the session's current {@link com.holos.monitoring.OperatorState} — e.g.
 * accepting a takeover that was never requested. See the M2 finding in
 * {@code docs/post-pr60-production-readiness-review.md}: before this existed, {@code acceptTakeover}
 * succeeded unconditionally regardless of prior state.
 *
 * <p>Deliberately a subclass of {@link IllegalStateException}, the same reasoning
 * {@link com.holos.agent.AgentVersionPromotionException} already documents: existing callers that
 * only know about {@code IllegalStateException} keep working, while {@code ApiExceptionHandler} maps
 * this specific case to a 409 without reclassifying every other {@code IllegalStateException} in
 * this codebase.
 */
public class CallSessionOperatorStateException extends IllegalStateException {

    public CallSessionOperatorStateException(String message) {
        super(message);
    }
}

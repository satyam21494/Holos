package com.holos.agent;

/**
 * Thrown by {@link AgentVersion#promoteTo} when the requested transition is denied by the version's
 * current state — archived, or a promotion that would move backward. Deliberately a subclass of
 * {@link IllegalStateException} rather than a distinct hierarchy: existing callers that only know
 * about {@code IllegalStateException} keep working unchanged, while {@code ApiExceptionHandler} can
 * still map this specific case to a 409 without also reclassifying every other
 * {@code IllegalStateException} in this codebase (several of which mean "internal failure, this
 * should be a 500," not "conflict with client-visible state").
 */
public class AgentVersionPromotionException extends IllegalStateException {

    public AgentVersionPromotionException(String message) {
        super(message);
    }
}

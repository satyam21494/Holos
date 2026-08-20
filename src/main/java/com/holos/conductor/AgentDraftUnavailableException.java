package com.holos.conductor;

/**
 * Conductor could not draft an agent — either no {@link AgentDraftPort} provider is configured
 * ({@link DisabledAgentDraftPort} always returns {@link java.util.Optional#empty()}), or the
 * configured one failed. Mirrors {@code CredentialEncryptionUnavailableException}'s own reasoning:
 * an environment-configuration problem the caller can be told about precisely, mapped to 503 by
 * {@code ApiExceptionHandler} rather than surfacing as an opaque 500 or a silent no-op.
 *
 * <p>Extends {@link IllegalStateException} for the same reason that class does: it is a genuine
 * "this deployment cannot do that right now" condition, not something the caller did wrong.
 */
public class AgentDraftUnavailableException extends IllegalStateException {

    public AgentDraftUnavailableException(String message) {
        super(message);
    }
}

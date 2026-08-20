package com.holos.provider.telephony;

/**
 * Tenant provider credentials cannot be read or written because
 * {@code PROVIDER_CREDENTIAL_ENCRYPTION_KEY} is missing or malformed.
 *
 * <p>A distinct type rather than a bare {@code IllegalStateException} for the same reason
 * {@code AgentVersionPromotionException} is: this is an environment-configuration problem the
 * caller can be told about precisely, not an internal failure that should surface as an opaque
 * 500. Before this existed, saving a carrier from the console produced
 * {@code {"status":500,"error":"Internal Server Error"}} with no indication that a single missing
 * environment variable was the cause — found while building the tenant console (2026-08-20
 * frontend audit).
 *
 * <p>Thrown eagerly by {@link EncryptedCredentialConverter#ensureConfigured()} at the start of a
 * write, so it arrives unwrapped rather than buried inside Hibernate's {@code JpaSystemException}
 * where an {@code @ExceptionHandler} could not match on it.
 *
 * <p>Extends {@link IllegalStateException} rather than {@code RuntimeException} directly: that is
 * what this has always been thrown as, and narrowing the type must not change what any existing
 * caller or test catches. {@code ApiExceptionHandler} declares no handler for the base type, so
 * the more specific handler for this one takes precedence without ambiguity.
 */
public class CredentialEncryptionUnavailableException extends IllegalStateException {

    public CredentialEncryptionUnavailableException(String message) {
        super(message);
    }
}

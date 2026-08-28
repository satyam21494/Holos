package com.holos.sessions;

/**
 * A call transcript cannot be persisted because {@code TRANSCRIPT_ENCRYPTION_KEY} is missing or
 * malformed.
 *
 * <p>Mirrors {@code CredentialEncryptionUnavailableException} exactly — same reasoning, same
 * shape: this is an environment-configuration problem, not an internal failure, so it deserves a
 * distinct type a controller can map to a precise, actionable response instead of an opaque 500.
 *
 * <p>Before this existed, {@link RedactedTextEncryptionConverter} silently stored a call
 * transcript in <b>plaintext</b> whenever this key was unset — a real, previously-accepted gap
 * (see {@code docs/dpdp-cert-in-readiness.md}, Part 2 item 3: "a silent degrade-to-plaintext on a
 * security-relevant control is the kind of gap a real VAPT would flag immediately"). This
 * exception is what turns that silent degrade into a fail-closed, exactly like
 * {@code EncryptedCredentialConverter} already does for a tenant's own provider credentials.
 *
 * <p>Extends {@link IllegalStateException} for the same reason
 * {@code CredentialEncryptionUnavailableException} does: consistency with what this class of
 * error has always been thrown as elsewhere in this codebase, so no existing broad
 * {@code catch (IllegalStateException)} silently stops working.
 */
public class TranscriptEncryptionUnavailableException extends IllegalStateException {

    public TranscriptEncryptionUnavailableException(String message) {
        super(message);
    }
}

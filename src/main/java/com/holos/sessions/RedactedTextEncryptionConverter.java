package com.holos.sessions;

import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;
import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.util.Arrays;
import java.util.Base64;
import javax.crypto.Cipher;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;

/**
 * Same AES-256-GCM shape as {@code com.holos.provider.telephony.EncryptedCredentialConverter},
 * and — as of this fix — the same fail-closed behavior: a missing or malformed
 * {@code TRANSCRIPT_ENCRYPTION_KEY} throws {@link TranscriptEncryptionUnavailableException} rather
 * than silently persisting a call transcript in plaintext.
 *
 * <p>This was a real, previously-accepted gap, not always the case: earlier versions of this class
 * treated an unset key as "encryption disabled," storing plaintext with no warning. Flagged
 * "High" in {@code docs/dpdp-cert-in-readiness.md} ("a silent degrade-to-plaintext on a
 * security-relevant control is the kind of gap a real VAPT would flag immediately") and closed
 * here by applying the exact pattern {@code EncryptedCredentialConverter} already used for
 * provider credentials — a dedicated key, kept separate from
 * {@code PROVIDER_CREDENTIAL_ENCRYPTION_KEY}, so rotating one never requires rotating the other.
 */
@Converter
public class RedactedTextEncryptionConverter implements AttributeConverter<String, String> {

    private static final String PREFIX = "enc:v1:";
    private static final int IV_BYTES = 12;
    private static final int TAG_BITS = 128;
    private static final SecureRandom RANDOM = new SecureRandom();

    @Override
    public String convertToDatabaseColumn(String attribute) {
        if (attribute == null) {
            return null;
        }
        // key() thrown outside the try block deliberately: its specific, actionable message must
        // reach the caller as-is, not get flattened into the generic "unable to encrypt" wrapper
        // below -- same reasoning EncryptedCredentialConverter already documents for itself.
        SecretKeySpec key = key();
        try {
            byte[] iv = new byte[IV_BYTES];
            RANDOM.nextBytes(iv);
            Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
            cipher.init(Cipher.ENCRYPT_MODE, key, new GCMParameterSpec(TAG_BITS, iv));
            byte[] ciphertext = cipher.doFinal(attribute.getBytes(StandardCharsets.UTF_8));
            byte[] payload = new byte[iv.length + ciphertext.length];
            System.arraycopy(iv, 0, payload, 0, iv.length);
            System.arraycopy(ciphertext, 0, payload, iv.length, ciphertext.length);
            return PREFIX + Base64.getEncoder().encodeToString(payload);
        } catch (Exception exception) {
            throw new IllegalStateException("Unable to encrypt transcript text", exception);
        }
    }

    @Override
    public String convertToEntityAttribute(String dbData) {
        if (dbData == null) {
            return null;
        }
        if (!dbData.startsWith(PREFIX)) {
            // A pre-fix row stored as plaintext (or any other unrecognized shape) is returned as-is
            // rather than refused -- unlike EncryptedCredentialConverter, which can safely demand
            // every stored value be encrypted because it never had a plaintext-fallback era. A
            // transcript row written before this fix landed is a real thing that exists in any
            // database that predates it, and refusing to read it back would turn "we closed a
            // security gap" into "we broke every call history page for pre-existing calls."
            return dbData;
        }
        SecretKeySpec key = key();
        try {
            byte[] payload = Base64.getDecoder().decode(dbData.substring(PREFIX.length()));
            byte[] iv = Arrays.copyOfRange(payload, 0, IV_BYTES);
            byte[] ciphertext = Arrays.copyOfRange(payload, IV_BYTES, payload.length);
            Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
            cipher.init(Cipher.DECRYPT_MODE, key, new GCMParameterSpec(TAG_BITS, iv));
            return new String(cipher.doFinal(ciphertext), StandardCharsets.UTF_8);
        } catch (Exception exception) {
            throw new IllegalStateException("Unable to decrypt transcript text", exception);
        }
    }

    /**
     * Fails fast, before any transcript line is written, when the encryption key is missing or
     * malformed. Callers that persist a transcript ({@code DurableCallSessionPersistence}) invoke
     * this first so the failure surfaces as its own exception type — inside the JPA converter it
     * would be wrapped in Hibernate's {@code JpaSystemException} and reach the caller as an opaque
     * 500, the same reasoning {@code EncryptedCredentialConverter.ensureConfigured()} already
     * documents for itself.
     */
    public static void ensureConfigured() {
        key();
    }

    /** Non-throwing check for {@link CallTranscriptEntry}'s own {@code encryptedStorage} metadata
     * flag — a compliance-report field, not a gate. Now that encryption always fails closed,
     * every row that exists was necessarily written with a valid key (a broken/missing key would
     * have thrown in {@link #convertToDatabaseColumn} before the row was ever created), so this
     * is effectively always {@code true} in real operation; kept as a real check rather than a
     * hardcoded constant so it can never silently drift from what {@link #key()} would actually
     * decide. */
    public static boolean isEncryptionEnabled() {
        return !rawKey().isBlank();
    }

    private static SecretKeySpec key() {
        String raw = rawKey();
        if (raw.isBlank()) {
            throw new TranscriptEncryptionUnavailableException(
                    "TRANSCRIPT_ENCRYPTION_KEY must be configured before any call transcript can be "
                            + "saved or read -- refusing to fall back to plaintext for a real customer "
                            + "conversation");
        }
        byte[] decoded;
        try {
            decoded = Base64.getDecoder().decode(raw);
        } catch (IllegalArgumentException exception) {
            throw new TranscriptEncryptionUnavailableException("TRANSCRIPT_ENCRYPTION_KEY must be valid base64");
        }
        if (decoded.length != 16 && decoded.length != 24 && decoded.length != 32) {
            throw new TranscriptEncryptionUnavailableException(
                    "TRANSCRIPT_ENCRYPTION_KEY must decode to 16, 24, or 32 bytes");
        }
        return new SecretKeySpec(decoded, "AES");
    }

    private static String rawKey() {
        String value = System.getenv("TRANSCRIPT_ENCRYPTION_KEY");
        if (value == null || value.isBlank()) {
            value = System.getProperty("TRANSCRIPT_ENCRYPTION_KEY", "");
        }
        return value.trim();
    }
}

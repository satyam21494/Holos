package com.holos.provider.telephony;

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
 * Same AES-256-GCM shape as {@code com.holos.sessions.RedactedTextEncryptionConverter}, with one
 * deliberate difference: this one fails closed. That converter silently stores plaintext when its
 * key is unset (a named, accepted gap for transcripts -- see
 * {@code docs/dpdp-cert-in-readiness.md}) — copying that behavior for a real third-party API
 * secret would be a materially worse gap: a misconfigured deployment would silently persist live
 * vendor credentials in plaintext rather than refusing to start. A dedicated key
 * ({@code PROVIDER_CREDENTIAL_ENCRYPTION_KEY}, not the transcript one) so rotating one does not
 * require rotating the other.
 *
 * <p>Despite living in this package, not telephony-specific -- originally written for
 * {@code TenantTelephonyCredential}'s own Twilio/Exotel/Plivo secrets, this converter is reused
 * as-is (imported across packages, not duplicated) for every other tenant-provided third-party
 * credential this codebase stores: {@code com.holos.provider.crm.CrmConnection},
 * {@code com.holos.provider.calendar.CalendarConnection}, and
 * {@code com.holos.provider.datasource.DataSourceConnection} (V54).
 */
@Converter
public class EncryptedCredentialConverter implements AttributeConverter<String, String> {

    private static final String PREFIX = "enc:v1:";
    private static final int IV_BYTES = 12;
    private static final int TAG_BITS = 128;
    private static final SecureRandom RANDOM = new SecureRandom();

    @Override
    public String convertToDatabaseColumn(String attribute) {
        if (attribute == null) {
            return null;
        }
        // key() thrown outside the try block deliberately: its specific, actionable message (which
        // env var is missing) must reach the caller as-is, not get flattened into the generic
        // "unable to encrypt" wrapper below.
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
            throw new IllegalStateException("Unable to encrypt provider credential", exception);
        }
    }

    @Override
    public String convertToEntityAttribute(String dbData) {
        if (dbData == null) {
            return null;
        }
        if (!dbData.startsWith(PREFIX)) {
            throw new IllegalStateException(
                    "Stored provider credential is not in the expected encrypted format -- refusing to "
                            + "return it as plaintext");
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
            throw new IllegalStateException("Unable to decrypt provider credential", exception);
        }
    }

    /**
     * Fails fast, before a write is attempted, when the encryption key is missing or malformed.
     * Callers that persist a credential ({@code TenantTelephonyCredentialService}) invoke this
     * first so the failure surfaces as its own exception type — inside the JPA converter it would
     * be wrapped in Hibernate's {@code JpaSystemException} and reach the caller as an opaque 500.
     */
    public static void ensureConfigured() {
        key();
    }

    private static SecretKeySpec key() {
        String raw = rawKey();
        if (raw.isBlank()) {
            throw new CredentialEncryptionUnavailableException(
                    "PROVIDER_CREDENTIAL_ENCRYPTION_KEY must be configured before any tenant provider "
                            + "credential can be saved or read -- refusing to fall back to plaintext for a "
                            + "real third-party API secret");
        }
        byte[] decoded;
        try {
            decoded = Base64.getDecoder().decode(raw);
        } catch (IllegalArgumentException exception) {
            throw new CredentialEncryptionUnavailableException(
                    "PROVIDER_CREDENTIAL_ENCRYPTION_KEY must be valid base64");
        }
        if (decoded.length != 16 && decoded.length != 24 && decoded.length != 32) {
            throw new CredentialEncryptionUnavailableException(
                    "PROVIDER_CREDENTIAL_ENCRYPTION_KEY must decode to 16, 24, or 32 bytes");
        }
        return new SecretKeySpec(decoded, "AES");
    }

    private static String rawKey() {
        String value = System.getenv("PROVIDER_CREDENTIAL_ENCRYPTION_KEY");
        if (value == null || value.isBlank()) {
            value = System.getProperty("PROVIDER_CREDENTIAL_ENCRYPTION_KEY", "");
        }
        return value.trim();
    }
}

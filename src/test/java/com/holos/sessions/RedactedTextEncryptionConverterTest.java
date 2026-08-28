package com.holos.sessions;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.Base64;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** Deliberately fails closed now, matching {@code EncryptedCredentialConverter} — see this
 * converter's own javadoc for why a call transcript must never silently persist as plaintext just
 * because a key wasn't configured. */
class RedactedTextEncryptionConverterTest {

    private static final String VALID_KEY = Base64.getEncoder().encodeToString(new byte[32]);

    private final RedactedTextEncryptionConverter converter = new RedactedTextEncryptionConverter();

    private String previousKey;

    // Saved and restored, not just cleared: pom.xml now sets TRANSCRIPT_ENCRYPTION_KEY as a
    // systemPropertyVariable for every test run specifically so real integration tests (e.g.
    // DurableCallSessionPersistenceTest) don't have to set it themselves -- unconditionally
    // clearing it in @AfterEach the way EncryptedCredentialConverterTest does for its own key would
    // permanently wipe that default for every test class that runs afterward in the same reused
    // fork, which none of those tests set for themselves the way every real caller of
    // PROVIDER_CREDENTIAL_ENCRYPTION_KEY already does.
    @BeforeEach
    void clearKey() {
        previousKey = System.getProperty("TRANSCRIPT_ENCRYPTION_KEY");
        System.clearProperty("TRANSCRIPT_ENCRYPTION_KEY");
    }

    @AfterEach
    void restoreKey() {
        if (previousKey != null) {
            System.setProperty("TRANSCRIPT_ENCRYPTION_KEY", previousKey);
        } else {
            System.clearProperty("TRANSCRIPT_ENCRYPTION_KEY");
        }
    }

    @Test
    void encryptingWithoutAConfiguredKeyFailsClosedRatherThanStoringPlaintext() {
        assertThatThrownBy(() -> converter.convertToDatabaseColumn("caller: my card number is 4111 1111 1111 1111"))
                .isInstanceOf(TranscriptEncryptionUnavailableException.class)
                .hasMessageContaining("TRANSCRIPT_ENCRYPTION_KEY");
    }

    @Test
    void ensureConfiguredFailsClosedTheSameWayBeforeAnyTranscriptLineIsWritten() {
        assertThatThrownBy(RedactedTextEncryptionConverter::ensureConfigured)
                .isInstanceOf(TranscriptEncryptionUnavailableException.class)
                .hasMessageContaining("TRANSCRIPT_ENCRYPTION_KEY");
    }

    @Test
    void encryptedValueRoundTripsBackToTheOriginalPlaintext() {
        System.setProperty("TRANSCRIPT_ENCRYPTION_KEY", VALID_KEY);

        String encrypted = converter.convertToDatabaseColumn("agent: your balance is redacted");

        assertThat(encrypted).startsWith("enc:v1:").doesNotContain("balance");
        assertThat(converter.convertToEntityAttribute(encrypted)).isEqualTo("agent: your balance is redacted");
    }

    @Test
    void ensureConfiguredSucceedsSilentlyOnceAValidKeyIsSet() {
        System.setProperty("TRANSCRIPT_ENCRYPTION_KEY", VALID_KEY);

        RedactedTextEncryptionConverter.ensureConfigured();
    }

    @Test
    void aPreFixPlaintextRowIsReturnedAsIsRatherThanRefused() {
        System.setProperty("TRANSCRIPT_ENCRYPTION_KEY", VALID_KEY);

        // Unlike EncryptedCredentialConverter, which can safely demand every stored value be
        // encrypted, a transcript row written before this fix landed is a real thing that exists in
        // any database that predates it -- reading it back must not throw.
        assertThat(converter.convertToEntityAttribute("caller: unencrypted pre-fix transcript line"))
                .isEqualTo("caller: unencrypted pre-fix transcript line");
    }

    @Test
    void nullPassesThroughUnchangedInBothDirectionsEvenWithoutAKey() {
        assertThat(converter.convertToDatabaseColumn(null)).isNull();
        assertThat(converter.convertToEntityAttribute(null)).isNull();
    }

    @Test
    void isEncryptionEnabledReflectsWhetherAKeyIsCurrentlyConfigured() {
        assertThat(RedactedTextEncryptionConverter.isEncryptionEnabled()).isFalse();

        System.setProperty("TRANSCRIPT_ENCRYPTION_KEY", VALID_KEY);

        assertThat(RedactedTextEncryptionConverter.isEncryptionEnabled()).isTrue();
    }
}

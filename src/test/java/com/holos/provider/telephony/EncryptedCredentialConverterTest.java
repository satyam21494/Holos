package com.holos.provider.telephony;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.Base64;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** Deliberately fails closed, unlike {@code RedactedTextEncryptionConverter} -- see this
 * converter's own javadoc for why a real third-party API secret must never silently persist as
 * plaintext just because a key wasn't configured. */
class EncryptedCredentialConverterTest {

    private static final String VALID_KEY = Base64.getEncoder().encodeToString(new byte[32]);

    private final EncryptedCredentialConverter converter = new EncryptedCredentialConverter();

    // Both directions, not just @AfterEach: another test class's @BeforeAll running earlier in the
    // same JVM (surefire reuses forks by default) could leave this property set before this class's
    // own tests even start, silently defeating the "fails without a key" assertion below.
    @BeforeEach
    @AfterEach
    void clearKey() {
        System.clearProperty("PROVIDER_CREDENTIAL_ENCRYPTION_KEY");
    }

    @Test
    void encryptingWithoutAConfiguredKeyFailsClosedRatherThanStoringPlaintext() {
        assertThatThrownBy(() -> converter.convertToDatabaseColumn("super-secret-auth-token"))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("PROVIDER_CREDENTIAL_ENCRYPTION_KEY");
    }

    @Test
    void encryptedValueRoundTripsBackToTheOriginalPlaintext() {
        System.setProperty("PROVIDER_CREDENTIAL_ENCRYPTION_KEY", VALID_KEY);

        String encrypted = converter.convertToDatabaseColumn("super-secret-auth-token");

        assertThat(encrypted).startsWith("enc:v1:").doesNotContain("super-secret-auth-token");
        assertThat(converter.convertToEntityAttribute(encrypted)).isEqualTo("super-secret-auth-token");
    }

    @Test
    void aStoredValueNotInTheEncryptedFormatIsRefusedRatherThanReturnedAsPlaintext() {
        System.setProperty("PROVIDER_CREDENTIAL_ENCRYPTION_KEY", VALID_KEY);

        assertThatThrownBy(() -> converter.convertToEntityAttribute("plain-unencrypted-value"))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    void nullPassesThroughUnchangedInBothDirections() {
        assertThat(converter.convertToDatabaseColumn(null)).isNull();
        assertThat(converter.convertToEntityAttribute(null)).isNull();
    }
}

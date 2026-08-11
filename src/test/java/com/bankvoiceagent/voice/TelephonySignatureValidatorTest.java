package com.bankvoiceagent.voice;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;

class TelephonySignatureValidatorTest {

    private final TelephonySignatureValidator validator = new TelephonySignatureValidator();

    @Test
    void validatesSharedSecretsWithConstantTimeComparison() {
        assertThat(validator.isValidSharedSecret("secret", "secret")).isTrue();
        assertThat(validator.isValidSharedSecret("secret", "wrong")).isFalse();
        assertThat(validator.isValidSharedSecret("", "secret")).isFalse();
    }

    @Test
    void rejectsMissingTwilioSignatureInputs() {
        MultiValueMap<String, String> form = new LinkedMultiValueMap<>();
        form.add("CallSid", "call-1");

        assertThat(validator.isValidTwilioSignature(
                "https://example.ngrok-free.app",
                "/voice/twilio/inbound",
                form,
                "",
                "auth-token"
        )).isFalse();
    }
}

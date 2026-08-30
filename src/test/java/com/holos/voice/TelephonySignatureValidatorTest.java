package com.holos.voice;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.charset.StandardCharsets;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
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

    @Test
    void validatesARazorpaySignatureAgainstAnIndependentlyComputedHmac() throws Exception {
        String rawBody = "{\"event\":\"invoice.paid\",\"payload\":{\"invoice\":{\"entity\":{\"id\":\"inv_1\"}}}}";
        String secret = "whsec_test_secret";

        assertThat(validator.isValidRazorpaySignature(rawBody, hexHmacSha256(secret, rawBody), secret)).isTrue();
        assertThat(validator.isValidRazorpaySignature(rawBody, hexHmacSha256(secret, rawBody), "wrong-secret")).isFalse();
        assertThat(validator.isValidRazorpaySignature(rawBody, "deadbeef", secret)).isFalse();
        assertThat(validator.isValidRazorpaySignature(rawBody, "", secret)).isFalse();
        assertThat(validator.isValidRazorpaySignature(rawBody, hexHmacSha256(secret, rawBody), "")).isFalse();
    }

    @Test
    void aByteForByteDifferentBodyProducesADifferentRazorpaySignature() throws Exception {
        String secret = "whsec_test_secret";
        String originalBody = "{\"event\":\"invoice.paid\",\"payload\":{}}";
        String reserializedBody = "{\"payload\":{},\"event\":\"invoice.paid\"}"; // same JSON, different key order

        String signatureForOriginal = hexHmacSha256(secret, originalBody);

        assertThat(validator.isValidRazorpaySignature(reserializedBody, signatureForOriginal, secret)).isFalse();
    }

    @Test
    void validatesACheckoutPaymentSignatureAgainstAnIndependentlyComputedHmac() throws Exception {
        String orderId = "order_DBJOWzybf0sJbb";
        String paymentId = "pay_DBJOl3fWSWv3Ap";
        String keySecret = "rzp_test_key_secret";
        String expected = hexHmacSha256(keySecret, orderId + "|" + paymentId);

        assertThat(validator.isValidRazorpayPaymentSignature(orderId, paymentId, expected, keySecret)).isTrue();
        assertThat(validator.isValidRazorpayPaymentSignature(orderId, paymentId, expected, "wrong-secret")).isFalse();
        assertThat(validator.isValidRazorpayPaymentSignature(orderId, "pay_tampered", expected, keySecret)).isFalse();
        assertThat(validator.isValidRazorpayPaymentSignature(orderId, paymentId, "deadbeef", keySecret)).isFalse();
        assertThat(validator.isValidRazorpayPaymentSignature(orderId, paymentId, "", keySecret)).isFalse();
        assertThat(validator.isValidRazorpayPaymentSignature(orderId, paymentId, expected, "")).isFalse();
    }

    /** Independent from {@code TelephonySignatureValidator}'s own implementation -- proves the
     * validator matches Razorpay's real documented scheme, not just itself. */
    private String hexHmacSha256(String secret, String value) throws Exception {
        Mac mac = Mac.getInstance("HmacSHA256");
        mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
        byte[] digest = mac.doFinal(value.getBytes(StandardCharsets.UTF_8));
        StringBuilder hex = new StringBuilder(digest.length * 2);
        for (byte b : digest) {
            hex.append(Character.forDigit((b >> 4) & 0xF, 16));
            hex.append(Character.forDigit(b & 0xF, 16));
        }
        return hex.toString();
    }
}

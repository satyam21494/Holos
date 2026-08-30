package com.holos.voice;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Comparator;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import org.springframework.stereotype.Component;
import org.springframework.util.MultiValueMap;

@Component
public class TelephonySignatureValidator {

    public boolean isValidTwilioSignature(
            String publicBaseUrl,
            String requestUri,
            MultiValueMap<String, String> form,
            String signature,
            String authToken
    ) {
        if (isBlank(signature) || isBlank(authToken)) {
            return false;
        }

        String canonical = publicBaseUrl.replaceAll("/$", "") + requestUri + canonicalForm(form);
        String expected = hmac("HmacSHA1", authToken, canonical);
        return MessageDigest.isEqual(
                expected.getBytes(StandardCharsets.UTF_8),
                signature.getBytes(StandardCharsets.UTF_8)
        );
    }

    /**
     * Razorpay's own webhook scheme (confirmed against Razorpay's published docs, not assumed to
     * match Twilio's): {@code HMAC-SHA256(webhook_secret, raw_request_body)}, hex-encoded (not
     * base64, unlike {@link #isValidTwilioSignature}), delivered in the {@code X-Razorpay-Signature}
     * header. {@code rawBody} must be the exact, unparsed request body — Razorpay's docs explicitly
     * warn against re-serializing a parsed body before computing this, since even whitespace/key-
     * order differences would change the digest.
     */
    public boolean isValidRazorpaySignature(String rawBody, String signature, String webhookSecret) {
        if (isBlank(rawBody) || isBlank(signature) || isBlank(webhookSecret)) {
            return false;
        }
        String expected = hmacHex("HmacSHA256", webhookSecret, rawBody);
        return MessageDigest.isEqual(
                expected.getBytes(StandardCharsets.UTF_8),
                signature.getBytes(StandardCharsets.UTF_8)
        );
    }

    /**
     * Razorpay Standard Checkout's post-payment signature (confirmed against Razorpay's own
     * web-integration docs, not assumed to match the webhook scheme above): {@code
     * HMAC-SHA256(key_secret, order_id + "|" + payment_id)}, hex-encoded — same algorithm and
     * encoding as {@link #isValidRazorpaySignature}, different message and secret (this one signs
     * the two ids the browser hands back from the checkout modal, keyed with the account's {@code
     * key_secret} rather than a separately-configured webhook secret).
     */
    public boolean isValidRazorpayPaymentSignature(
            String razorpayOrderId, String razorpayPaymentId, String signature, String keySecret
    ) {
        if (isBlank(razorpayOrderId) || isBlank(razorpayPaymentId) || isBlank(signature) || isBlank(keySecret)) {
            return false;
        }
        String expected = hmacHex("HmacSHA256", keySecret, razorpayOrderId + "|" + razorpayPaymentId);
        return MessageDigest.isEqual(
                expected.getBytes(StandardCharsets.UTF_8),
                signature.getBytes(StandardCharsets.UTF_8)
        );
    }

    public boolean isValidSharedSecret(String expectedSecret, String actualSecret) {
        if (isBlank(expectedSecret) || isBlank(actualSecret)) {
            return false;
        }
        return MessageDigest.isEqual(
                expectedSecret.getBytes(StandardCharsets.UTF_8),
                actualSecret.getBytes(StandardCharsets.UTF_8)
        );
    }

    private String canonicalForm(MultiValueMap<String, String> form) {
        StringBuilder builder = new StringBuilder();
        form.entrySet().stream()
                .sorted(Comparator.comparing(entry -> entry.getKey()))
                .forEach(entry -> entry.getValue().stream()
                        .sorted()
                        .forEach(value -> builder
                                .append(entry.getKey())
                                .append(value == null ? "" : value)));
        return builder.toString();
    }

    private String hmac(String algorithm, String secret, String value) {
        try {
            Mac mac = Mac.getInstance(algorithm);
            mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), algorithm));
            return java.util.Base64.getEncoder().encodeToString(mac.doFinal(value.getBytes(StandardCharsets.UTF_8)));
        } catch (Exception ex) {
            throw new IllegalStateException("Unable to validate telephony signature", ex);
        }
    }

    private String hmacHex(String algorithm, String secret, String value) {
        try {
            Mac mac = Mac.getInstance(algorithm);
            mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), algorithm));
            byte[] digest = mac.doFinal(value.getBytes(StandardCharsets.UTF_8));
            StringBuilder hex = new StringBuilder(digest.length * 2);
            for (byte b : digest) {
                hex.append(Character.forDigit((b >> 4) & 0xF, 16));
                hex.append(Character.forDigit(b & 0xF, 16));
            }
            return hex.toString();
        } catch (Exception ex) {
            throw new IllegalStateException("Unable to validate webhook signature", ex);
        }
    }

    private boolean isBlank(String value) {
        return value == null || value.isBlank();
    }
}

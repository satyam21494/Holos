package com.bankvoiceagent.voice;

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

    private boolean isBlank(String value) {
        return value == null || value.isBlank();
    }
}

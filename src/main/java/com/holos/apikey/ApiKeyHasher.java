package com.holos.apikey;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;

/**
 * SHA-256 over the plaintext key, hex-encoded — the same {@link HexFormat} encoding
 * {@code WebhookDeliveryClient} already uses for its HMAC signatures. A fast hash is the right
 * choice here, unlike a password: the plaintext is 24 bytes of {@link java.security.SecureRandom}
 * output, not a human-chosen secret, so brute-forcing the hash is exactly as hard as guessing the
 * key itself — a slow, salted password hash (bcrypt/PBKDF2) would add cost without adding security.
 */
final class ApiKeyHasher {

    private ApiKeyHasher() {
    }

    public static String sha256Hex(String plaintext) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            return HexFormat.of().formatHex(digest.digest(plaintext.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException("SHA-256 is not available", ex);
        }
    }
}

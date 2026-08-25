package com.holos.otp;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.HexFormat;

final class OtpSecurity {
    private OtpSecurity() { }
    static String hash(String value, String pepper) {
        try { return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest((pepper + ":" + value).getBytes(StandardCharsets.UTF_8))); }
        catch (Exception exception) { throw new IllegalStateException("Unable to hash OTP value", exception); }
    }
}

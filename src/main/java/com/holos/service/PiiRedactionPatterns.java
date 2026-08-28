package com.holos.service;

import java.util.regex.Pattern;

/**
 * The actual redaction regexes, extracted out of {@link TranscriptRedactor} so
 * {@code PiiRedactingMessageConverter} (a Logback converter, instantiated by Logback itself before
 * the Spring context exists — the same "cannot be a Spring bean" constraint
 * {@code EncryptedCredentialConverter}/{@code RedactedTextEncryptionConverter} document for
 * themselves) can share the exact same patterns rather than maintaining a second, divergent copy.
 * {@link TranscriptRedactor} — the Spring-managed, DI'd version used on the conversation-transcript
 * path — now delegates here.
 *
 * <p>Static and dependency-free on purpose: both callers need to construct this without Spring.
 * {@code public} despite both real callers living in different packages ({@code com.holos.service}
 * and {@code com.holos.observability}) for exactly that reason.
 */
public final class PiiRedactionPatterns {

    private static final Pattern LONG_NUMBER = Pattern.compile("\\b\\d{6,}\\b");
    private static final Pattern CARD_NUMBER = Pattern.compile("\\b\\d(?:[ -]?\\d){12,18}\\b");
    private static final Pattern EMAIL = Pattern.compile("\\b[\\w.%+-]+@[\\w.-]+\\.[A-Za-z]{2,}\\b");
    private static final Pattern OTP = Pattern.compile("(?i)\\b(otp|one time password|passcode)\\s*(is|:)?\\s*\\d{4,8}\\b");
    private static final Pattern PIN_OR_CVV = Pattern.compile("(?i)\\b(pin|cvv)\\s*(is|:)?\\s*\\d{3,6}\\b");

    private PiiRedactionPatterns() {
    }

    public static String redact(String text) {
        if (text == null || text.isBlank()) {
            return "";
        }
        String redacted = OTP.matcher(text).replaceAll("$1 [REDACTED_SECRET]");
        redacted = PIN_OR_CVV.matcher(redacted).replaceAll("$1 [REDACTED_SECRET]");
        redacted = CARD_NUMBER.matcher(redacted).replaceAll("[REDACTED_CARD]");
        redacted = LONG_NUMBER.matcher(redacted).replaceAll("[REDACTED_NUMBER]");
        redacted = EMAIL.matcher(redacted).replaceAll("[REDACTED_EMAIL]");
        return redacted;
    }
}

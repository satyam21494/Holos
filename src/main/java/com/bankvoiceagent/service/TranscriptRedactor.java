package com.bankvoiceagent.service;

import java.util.regex.Pattern;
import org.springframework.stereotype.Component;

@Component
public class TranscriptRedactor {

    private static final Pattern LONG_NUMBER = Pattern.compile("\\b\\d{6,}\\b");
    private static final Pattern CARD_NUMBER = Pattern.compile("\\b(?:\\d[ -]?){13,19}\\b");
    private static final Pattern EMAIL = Pattern.compile("\\b[\\w.%+-]+@[\\w.-]+\\.[A-Za-z]{2,}\\b");
    private static final Pattern OTP = Pattern.compile("(?i)\\b(otp|one time password|passcode)\\s*(is|:)?\\s*\\d{4,8}\\b");
    private static final Pattern PIN_OR_CVV = Pattern.compile("(?i)\\b(pin|cvv)\\s*(is|:)?\\s*\\d{3,6}\\b");

    public String redact(String text) {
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

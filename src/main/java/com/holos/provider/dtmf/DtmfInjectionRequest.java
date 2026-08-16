package com.holos.provider.dtmf;

import java.util.Objects;
import java.util.regex.Pattern;

/**
 * A request to play DTMF tones into an in-progress call — e.g. navigating a third-party IVR menu
 * after a warm transfer. {@code digits} is restricted to the touch-tone alphabet plus the pause
 * character {@code ,} telephony providers commonly support; anything else cannot be a real DTMF
 * request and is rejected at construction rather than reaching a provider.
 */
public record DtmfInjectionRequest(String tenantId, String sessionId, String digits) {

    private static final Pattern VALID_DIGITS = Pattern.compile("[0-9A-D*#,]+");

    public DtmfInjectionRequest {
        Objects.requireNonNull(tenantId, "tenantId");
        Objects.requireNonNull(sessionId, "sessionId");
        Objects.requireNonNull(digits, "digits");
        if (digits.isBlank() || !VALID_DIGITS.matcher(digits).matches()) {
            throw new IllegalArgumentException("Invalid DTMF digit string: " + digits);
        }
    }
}

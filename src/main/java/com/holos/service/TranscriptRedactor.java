package com.holos.service;

import org.springframework.stereotype.Component;

/** Thin Spring-managed wrapper around {@link PiiRedactionPatterns} — kept as its own bean since
 * this is the one call site actually injected into the conversation-transcript path, and callers
 * there depend on it being a real, mockable Spring bean. */
@Component
public class TranscriptRedactor {

    public String redact(String text) {
        return PiiRedactionPatterns.redact(text);
    }
}

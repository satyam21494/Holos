package com.holos.observability;

import ch.qos.logback.classic.pattern.MessageConverter;
import ch.qos.logback.classic.spi.ILoggingEvent;
import com.holos.service.PiiRedactionPatterns;

/**
 * Registered in {@code logback-spring.xml} as the converter for the {@code %msg}/{@code %message}
 * conversion words — the actual fix for {@code agent.security.record-pii-in-logs}, a flag that
 * existed on {@code AgentProperties} with zero real consumers before this (confirmed in
 * {@code docs/dpdp-cert-in-readiness.md}: "Bound... zero consumers -- no logging filter, MDC
 * converter, or Logback pattern reads it"). Every log statement in this codebase now has its
 * rendered message passed through {@link PiiRedactionPatterns#redact} by default, without any
 * individual call site needing to change.
 *
 * <p>Instantiated by Logback itself, before the Spring context exists — the same "cannot be a
 * Spring bean" constraint {@code EncryptedCredentialConverter}/{@code RedactedTextEncryptionConverter}
 * already document for themselves, and the same fix: read the flag via {@code System.getenv}/
 * {@code getProperty} directly (mirroring {@code RECORD_PII_IN_LOGS}, the same env var
 * {@code application.yml}'s own {@code agent.security.record-pii-in-logs} property resolves from),
 * not Spring's {@code Environment}.
 *
 * <p>{@code false} (the default, matching the property's own default) means PII is redacted --
 * the safe posture. {@code true} is a deliberate, explicit opt-out an operator has to set for
 * themselves (e.g. for local debugging), not something this converter defaults to.
 *
 * <p>Reuses {@link PiiRedactionPatterns} (extracted from {@code TranscriptRedactor}) rather than a
 * second, divergent set of regexes -- catches the same real categories (OTPs, PINs/CVVs, card-like
 * numbers, long numeric strings, emails), no more and no less. This covers structured log
 * <i>messages</i> only, the same scope {@code TranscriptRedactor} already had for transcript text --
 * it does not redact values interpolated into MDC key/value pairs or exception stack traces, which
 * is a real, separate surface this fix does not claim to cover.
 */
public class PiiRedactingMessageConverter extends MessageConverter {

    @Override
    public String convert(ILoggingEvent event) {
        String message = super.convert(event);
        if (recordPiiInLogs()) {
            return message;
        }
        return PiiRedactionPatterns.redact(message);
    }

    private boolean recordPiiInLogs() {
        String value = System.getenv("RECORD_PII_IN_LOGS");
        if (value == null || value.isBlank()) {
            value = System.getProperty("RECORD_PII_IN_LOGS", "false");
        }
        return Boolean.parseBoolean(value.trim());
    }
}

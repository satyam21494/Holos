package com.holos.observability;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import ch.qos.logback.classic.spi.ILoggingEvent;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** {@code agent.security.record-pii-in-logs}'s real fix -- see this converter's own javadoc for
 * why it can't read the flag via Spring's Environment the way most of this codebase does. */
class PiiRedactingMessageConverterTest {

    private final PiiRedactingMessageConverter converter = new PiiRedactingMessageConverter();

    private String previousValue;

    // Saved and restored, not just cleared -- the same reasoning
    // RedactedTextEncryptionConverterTest already documents for its own system property.
    @BeforeEach
    void clearFlag() {
        previousValue = System.getProperty("RECORD_PII_IN_LOGS");
        System.clearProperty("RECORD_PII_IN_LOGS");
    }

    @AfterEach
    void restoreFlag() {
        if (previousValue != null) {
            System.setProperty("RECORD_PII_IN_LOGS", previousValue);
        } else {
            System.clearProperty("RECORD_PII_IN_LOGS");
        }
    }

    @Test
    void redactsLikelyPiiFromTheLogMessageByDefault() {
        ILoggingEvent event = event("Card block requested for card ending 4111111111111111, contact customer@example.com");

        assertThat(converter.convert(event))
                .contains("[REDACTED_CARD]")
                .contains("[REDACTED_EMAIL]")
                .doesNotContain("4111111111111111")
                .doesNotContain("customer@example.com");
    }

    @Test
    void redactsOtpAndPinPatternsByDefault() {
        ILoggingEvent event = event("OTP is 482913, PIN is 4521");

        String result = converter.convert(event);

        assertThat(result).contains("[REDACTED_SECRET]").doesNotContain("482913").doesNotContain("4521");
    }

    @Test
    void aMessageWithNoPiiPassesThroughUnchanged() {
        ILoggingEvent event = event("Started VoiceAgentApplication in 8.4 seconds");

        assertThat(converter.convert(event)).isEqualTo("Started VoiceAgentApplication in 8.4 seconds");
    }

    @Test
    void anExplicitOptOutLeavesTheMessageUnredacted() {
        System.setProperty("RECORD_PII_IN_LOGS", "true");
        ILoggingEvent event = event("Card block requested for card ending 4111111111111111");

        assertThat(converter.convert(event)).contains("4111111111111111");
    }

    private ILoggingEvent event(String formattedMessage) {
        ILoggingEvent event = mock(ILoggingEvent.class);
        when(event.getFormattedMessage()).thenReturn(formattedMessage);
        return event;
    }
}

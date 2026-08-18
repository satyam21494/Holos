package com.holos.provider;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;

import com.holos.VoiceAgentApplication;
import org.junit.jupiter.api.Test;
import org.springframework.boot.WebApplicationType;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.context.ConfigurableApplicationContext;

/**
 * Proves {@link ProviderCredentialsValidator} actually blocks a real application boot, not just a
 * unit test's direct call to {@code validate()} -- built as a genuinely separate context each time
 * (not the shared {@code @SpringBootTest} context every other test in this module reuses), since
 * the whole point is exercising real bean construction and {@code @PostConstruct} ordering, and
 * this codebase has no prior precedent for a startup-failure test to follow.
 * {@code WebApplicationType.NONE} skips binding a real port -- irrelevant to what this test proves
 * (the failure happens during bean construction, before any server would bind) and avoids any
 * port-conflict flakiness between the two boot attempts below.
 */
class ProviderCredentialsValidatorBootTest {

    @Test
    void bootFailsWithMarketRoutedSmsSelectedAndBlankCredentials() {
        String message = rootCauseMessage(() -> boot(
                "agent.security.enabled=false",
                "agent.provider.sms=market-routed"
        ));

        assertThat(message)
                .contains("agent.voice.exotel.api-key")
                .contains("agent.voice.exotel.api-token")
                .contains("agent.voice.exotel.account-sid")
                .contains("agent.voice.exotel.sms-sender-id")
                .contains("agent.voice.twilio.account-sid")
                .contains("agent.voice.twilio.auth-token")
                .contains("agent.voice.twilio.from-number");
    }

    @Test
    void bootFailsWithMarketRoutedWhatsAppSelectedAndBlankCredentials() {
        String message = rootCauseMessage(() -> boot(
                "agent.security.enabled=false",
                "agent.provider.whatsapp=market-routed"
        ));

        assertThat(message)
                .contains("agent.gupshup.api-key")
                .contains("agent.gupshup.source-number")
                .contains("agent.gupshup.app-name")
                .contains("agent.voice.twilio.account-sid")
                .contains("agent.voice.twilio.auth-token")
                .contains("agent.voice.twilio.whatsapp-from-number");
    }

    @Test
    void bootSucceedsWithMarketRoutedSmsSelectedAndRealShapedCredentialsConfigured() {
        ConfigurableApplicationContext context = boot(
                "agent.security.enabled=false",
                "agent.provider.sms=market-routed",
                "agent.voice.exotel.api-key=k",
                "agent.voice.exotel.api-token=t",
                "agent.voice.exotel.account-sid=s",
                "agent.voice.exotel.sms-sender-id=SENDER",
                "agent.voice.twilio.account-sid=ACxxx",
                "agent.voice.twilio.auth-token=auth",
                "agent.voice.twilio.from-number=+15550001111"
        );
        assertThatCode(context::close).doesNotThrowAnyException();
    }

    private String rootCauseMessage(Runnable bootAttempt) {
        Throwable thrown = org.junit.jupiter.api.Assertions.assertThrows(Throwable.class, bootAttempt::run);
        Throwable rootCause = thrown;
        while (rootCause.getCause() != null) {
            rootCause = rootCause.getCause();
        }
        assertThat(rootCause).isInstanceOf(IllegalStateException.class);
        return rootCause.getMessage();
    }

    private ConfigurableApplicationContext boot(String... properties) {
        return new SpringApplicationBuilder(VoiceAgentApplication.class)
                .web(WebApplicationType.NONE)
                .properties(properties)
                .run();
    }
}

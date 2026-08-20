package com.holos.agent;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;

class AgentBehaviorConfigTest {

    @Test
    void allBlankOrNullFieldsAreEqualToUnset() {
        AgentBehaviorConfig config = new AgentBehaviorConfig(
                "  ", null, null, null, null, null, null, null, null, null);
        assertThat(config).isEqualTo(AgentBehaviorConfig.UNSET);
    }

    @Test
    void welcomeMessageIsTrimmed() {
        AgentBehaviorConfig config = new AgentBehaviorConfig(
                "  Welcome!  ", null, null, null, null, null, null, null, null, null);
        assertThat(config.welcomeMessage()).isEqualTo("Welcome!");
    }

    @Test
    void anOverlongWelcomeMessageIsRejected() {
        assertThatThrownBy(() -> new AgentBehaviorConfig(
                "x".repeat(2001), null, null, null, null, null, null, null, null, null))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("welcomeMessage");
    }

    @Test
    void pauseBeforeSpeakingMustBeWithinRange() {
        assertThatThrownBy(() -> new AgentBehaviorConfig(
                null, null, -1, null, null, null, null, null, null, null))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("pauseBeforeSpeakingMs");
        assertThatThrownBy(() -> new AgentBehaviorConfig(
                null, null, 10_001, null, null, null, null, null, null, null))
                .isInstanceOf(IllegalArgumentException.class);
        assertThat(new AgentBehaviorConfig(null, null, 0, null, null, null, null, null, null, null)
                .pauseBeforeSpeakingMs()).isEqualTo(0);
        assertThat(new AgentBehaviorConfig(null, null, 10_000, null, null, null, null, null, null, null)
                .pauseBeforeSpeakingMs()).isEqualTo(10_000);
    }

    @Test
    void interruptionSensitivityMustBeZeroToTwo() {
        assertThatThrownBy(() -> new AgentBehaviorConfig(
                null, null, null, -1, null, null, null, null, null, null))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("interruptionSensitivity");
        assertThatThrownBy(() -> new AgentBehaviorConfig(
                null, null, null, 3, null, null, null, null, null, null))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void reminderIntervalSecondsMustBeAtLeastOne() {
        assertThatThrownBy(() -> new AgentBehaviorConfig(
                null, null, null, null, 0, null, null, null, null, null))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("reminderIntervalSeconds");
        assertThatThrownBy(() -> new AgentBehaviorConfig(
                null, null, null, null, 301, null, null, null, null, null))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void reminderCountMustBeZeroToTen() {
        assertThatThrownBy(() -> new AgentBehaviorConfig(
                null, null, null, null, null, -1, null, null, null, null))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("reminderCount");
        assertThatThrownBy(() -> new AgentBehaviorConfig(
                null, null, null, null, null, 11, null, null, null, null))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void enumsAndBooleansPassThroughUnvalidated() {
        AgentBehaviorConfig config = new AgentBehaviorConfig(
                "Hi", WhoSpeaksFirst.CALLER, 500, 1, 10, 2, true, false,
                DataRetentionPolicy.DAYS_90, PiiHandling.EVERYTHING_EXCEPT_PII);
        assertThat(config.whoSpeaksFirst()).isEqualTo(WhoSpeaksFirst.CALLER);
        assertThat(config.voicemailDetectionEnabled()).isTrue();
        assertThat(config.ivrHangupEnabled()).isFalse();
        assertThat(config.dataRetentionPolicy()).isEqualTo(DataRetentionPolicy.DAYS_90);
        assertThat(config.piiHandling()).isEqualTo(PiiHandling.EVERYTHING_EXCEPT_PII);
    }
}

package com.holos.agent;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;

class AgentVoiceConfigTest {

    @Test
    void blankFieldsNormalizeToNull() {
        AgentVoiceConfig config = new AgentVoiceConfig("  ", "", null);

        assertThat(config.voiceId()).isNull();
        assertThat(config.languageCode()).isNull();
        assertThat(config.llmModel()).isNull();
        assertThat(config).isEqualTo(AgentVoiceConfig.UNSET);
    }

    @Test
    void fieldsAreTrimmed() {
        AgentVoiceConfig config = new AgentVoiceConfig(" cimo ", null, " gpt-4.1 ");

        assertThat(config.voiceId()).isEqualTo("cimo");
        assertThat(config.llmModel()).isEqualTo("gpt-4.1");
    }

    @Test
    void aBareTwoLetterLanguageCodeIsAccepted() {
        assertThat(new AgentVoiceConfig(null, "en", null).languageCode()).isEqualTo("en");
    }

    @Test
    void aRegionQualifiedLanguageCodeIsAccepted() {
        assertThat(new AgentVoiceConfig(null, "hi-IN", null).languageCode()).isEqualTo("hi-IN");
    }

    @Test
    void aMalformedLanguageCodeIsRejected() {
        assertThatThrownBy(() -> new AgentVoiceConfig(null, "english", null))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("languageCode");
        assertThatThrownBy(() -> new AgentVoiceConfig(null, "EN-us", null))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new AgentVoiceConfig(null, "en-us", null))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void anOverlongVoiceIdIsRejected() {
        assertThatThrownBy(() -> new AgentVoiceConfig("v".repeat(121), null, null))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("voiceId");
    }

    @Test
    void anOverlongModelIsRejected() {
        assertThatThrownBy(() -> new AgentVoiceConfig(null, null, "m".repeat(81)))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("llmModel");
    }
}

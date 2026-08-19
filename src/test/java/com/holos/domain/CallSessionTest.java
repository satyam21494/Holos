package com.holos.domain;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class CallSessionTest {

    @Test
    void defaultsToVoiceChannel() {
        CallSession session = new CallSession("call-1", "+15551234567", "acme-bank");

        assertThat(session.getChannel()).isEqualTo("VOICE");
        assertThat(session.isChatChannel()).isFalse();
    }

    @Test
    void aChatChannelIsRecognizedCaseInsensitively() {
        CallSession session = new CallSession("call-1", "+15551234567", "acme-bank");

        session.setChannel("chat");

        assertThat(session.getChannel()).isEqualTo("CHAT");
        assertThat(session.isChatChannel()).isTrue();
    }

    @Test
    void aBlankOrNullChannelFallsBackToVoice() {
        CallSession session = new CallSession("call-1", "+15551234567", "acme-bank");

        session.setChannel("  ");
        assertThat(session.getChannel()).isEqualTo("VOICE");

        session.setChannel(null);
        assertThat(session.getChannel()).isEqualTo("VOICE");
    }

    @Test
    void consentAndRecordingFlagsDefaultToFalseRatherThanBeingAssumed() {
        CallSession session = new CallSession("call-1", "+15551234567", "acme-bank");

        assertThat(session.isConsentDisclosed()).isFalse();
        assertThat(session.isRecordingProceeded()).isFalse();
    }

    @Test
    void consentAndRecordingFlagsAreSetOnlyWhenExplicitlyMarked() {
        CallSession session = new CallSession("call-1", "+15551234567", "acme-bank");

        session.markConsentDisclosed();
        assertThat(session.isConsentDisclosed()).isTrue();
        assertThat(session.isRecordingProceeded()).isFalse();

        session.markRecordingProceeded();
        assertThat(session.isRecordingProceeded()).isTrue();
    }
}

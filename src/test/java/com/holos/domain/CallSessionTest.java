package com.holos.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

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

    @Test
    void operatorControlsKeepLiveCallStateAndToolHistoryObservable() {
        CallSession session = new CallSession("call-1", "+15551234567", "acme-bank");

        session.setConfidence(1.4);
        assertThat(session.getConfidence()).isEqualTo(1.0);

        session.requestTakeover("ops-1");
        assertThat(session.getOperatorState()).isEqualTo(com.holos.monitoring.OperatorState.TAKEOVER_REQUESTED);
        assertThat(session.isTakeoverRequested()).isTrue();
        assertThat(session.getOperatorUser()).isEqualTo("ops-1");

        session.acceptTakeover("ops-1");
        assertThat(session.getOperatorState()).isEqualTo(com.holos.monitoring.OperatorState.HUMAN);

        session.recordToolResult("balance_inquiry", "balance-1");
        assertThat(session.getToolCalls()).hasSize(1);
        assertThat(session.getToolCalls().getFirst().toolName()).isEqualTo("balance_inquiry");

        session.resumeAi("ops-1");
        assertThat(session.getOperatorState()).isEqualTo(com.holos.monitoring.OperatorState.AI);
        assertThat(session.isTakeoverRequested()).isFalse();
    }

    /** The M2 regression test: before this guard existed, {@code acceptTakeover} succeeded
     * unconditionally regardless of prior state. */
    @Test
    void acceptingATakeoverThatWasNeverRequestedIsRejected() {
        CallSession session = new CallSession("call-1", "+15551234567", "acme-bank");

        assertThatThrownBy(() -> session.acceptTakeover("ops-1"))
                .isInstanceOf(CallSessionOperatorStateException.class)
                .hasMessageContaining("state AI");
        assertThat(session.getOperatorState()).isEqualTo(com.holos.monitoring.OperatorState.AI);
    }

    @Test
    void resumingAiWithoutAHumanHavingTakenOverIsRejected() {
        CallSession session = new CallSession("call-1", "+15551234567", "acme-bank");
        session.requestTakeover("ops-1");

        assertThatThrownBy(() -> session.resumeAi("ops-1"))
                .isInstanceOf(CallSessionOperatorStateException.class);
        assertThat(session.getOperatorState()).isEqualTo(com.holos.monitoring.OperatorState.TAKEOVER_REQUESTED);
    }

    @Test
    void requestingASecondTakeoverWhileOneIsAlreadyInProgressIsRejected() {
        CallSession session = new CallSession("call-1", "+15551234567", "acme-bank");
        session.requestTakeover("ops-1");

        assertThatThrownBy(() -> session.requestTakeover("ops-2"))
                .isInstanceOf(CallSessionOperatorStateException.class);
        // The first operator's takeover request is untouched by the rejected second attempt.
        assertThat(session.getOperatorUser()).isEqualTo("ops-1");
    }

    @Test
    void acceptingAFrontEndInitiatedTransferIsAllowedTheSameAsAcceptingATakeover() {
        CallSession session = new CallSession("call-1", "+15551234567", "acme-bank");
        session.transferToHuman("ops-1");
        assertThat(session.getOperatorState()).isEqualTo(com.holos.monitoring.OperatorState.TRANSFER_REQUESTED);

        session.acceptTakeover("ops-1");

        assertThat(session.getOperatorState()).isEqualTo(com.holos.monitoring.OperatorState.HUMAN);
    }
}

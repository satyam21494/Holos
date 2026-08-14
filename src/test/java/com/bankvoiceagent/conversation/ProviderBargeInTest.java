package com.bankvoiceagent.conversation;

import static org.assertj.core.api.Assertions.assertThat;

import com.bankvoiceagent.config.AgentProperties;
import java.time.Duration;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * Provider-confirmed speech (OpenAI Realtime server VAD) is a different quality of signal from raw
 * frame reports, and is treated as definitive rather than re-thresholded.
 */
class ProviderBargeInTest {

    private static final String SESSION = "call-1";

    private TurnCoordinator coordinator;

    @BeforeEach
    void setUp() {
        AgentProperties properties = new AgentProperties();
        // Deliberately long, to prove provider VAD does not wait for it.
        properties.getOrchestration().getTurnTaking().setBargeInThreshold(Duration.ofSeconds(30));
        coordinator = new TurnCoordinator(properties);
        coordinator.register(SESSION);
    }

    @Test
    void providerConfirmedSpeechInterruptsImmediatelyWithoutReThresholding() {
        AgentTurnHandle turn = coordinator.beginAgentTurn(SESSION);

        assertThat(coordinator.onProviderDetectedSpeechStart(SESSION)).contains(turn);

        assertThat(turn.isCancelled()).isTrue();
        assertThat(coordinator.isAgentAudioAllowed(SESSION)).isFalse();
        assertThat(coordinator.phase(SESSION)).isEqualTo(TurnPhase.LISTENING);
    }

    @Test
    void providerSpeechWhileTheAgentIsSilentIsNotABargeIn() {
        assertThat(coordinator.onProviderDetectedSpeechStart(SESSION)).isEmpty();
        assertThat(coordinator.isAgentAudioAllowed(SESSION)).isTrue();
    }

    @Test
    void aTurnIsInterruptedOnlyOnceEvenIfTheProviderRepeatsTheEvent() {
        AgentTurnHandle turn = coordinator.beginAgentTurn(SESSION);

        assertThat(coordinator.onProviderDetectedSpeechStart(SESSION)).contains(turn);
        assertThat(coordinator.onProviderDetectedSpeechStart(SESSION)).isEmpty();
    }

    @Test
    void aNewAgentTurnReclaimsTheFloorAfterAProviderBargeIn() {
        coordinator.beginAgentTurn(SESSION);
        coordinator.onProviderDetectedSpeechStart(SESSION);

        coordinator.beginAgentTurn(SESSION);

        assertThat(coordinator.isAgentAudioAllowed(SESSION)).isTrue();
    }
}

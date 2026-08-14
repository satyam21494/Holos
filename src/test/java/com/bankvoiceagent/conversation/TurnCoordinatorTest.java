package com.bankvoiceagent.conversation;

import static org.assertj.core.api.Assertions.assertThat;

import com.bankvoiceagent.config.AgentProperties;
import java.time.Duration;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class TurnCoordinatorTest {

    private static final String SESSION = "call-1";

    private AgentProperties properties;
    private TurnCoordinator coordinator;

    @BeforeEach
    void setUp() {
        properties = new AgentProperties();
        properties.getOrchestration().getTurnTaking().setBargeInThreshold(Duration.ofMillis(300));
        coordinator = new TurnCoordinator(properties);
        coordinator.register(SESSION);
    }

    @Test
    void agentAudioFlowsByDefault() {
        // Regression: an earlier version gated audio on an explicit turn having been begun, which
        // silenced every stream whose response start was not observed.
        assertThat(coordinator.isAgentAudioAllowed(SESSION)).isTrue();
    }

    @Test
    void audioIsAllowedForASessionWithNoTurnStateAtAll() {
        assertThat(coordinator.isAgentAudioAllowed("never-registered")).isTrue();
    }

    @Test
    void sustainedSpeechInterruptsTheAgentAndTakesTheFloor() {
        AgentTurnHandle turn = coordinator.beginAgentTurn(SESSION);

        Optional<AgentTurnHandle> interrupted = coordinator.onCustomerSpeech(SESSION, 400);

        assertThat(interrupted).contains(turn);
        assertThat(turn.isCancelled()).isTrue();
        assertThat(coordinator.phase(SESSION)).isEqualTo(TurnPhase.LISTENING);
        assertThat(coordinator.isAgentAudioAllowed(SESSION)).isFalse();
    }

    @Test
    void briefNoiseDoesNotCutTheAgentOff() {
        AgentTurnHandle turn = coordinator.beginAgentTurn(SESSION);

        assertThat(coordinator.onCustomerSpeech(SESSION, 100)).isEmpty();

        assertThat(turn.isActive()).isTrue();
        assertThat(coordinator.phase(SESSION)).isEqualTo(TurnPhase.AGENT_SPEAKING);
        assertThat(coordinator.isAgentAudioAllowed(SESSION)).isTrue();
    }

    @Test
    void speechAccumulatesAcrossFramesUntilItBecomesAValidBargeIn() {
        AgentTurnHandle turn = coordinator.beginAgentTurn(SESSION);

        assertThat(coordinator.onCustomerSpeech(SESSION, 150)).isEmpty();
        assertThat(coordinator.onCustomerSpeech(SESSION, 100)).isEmpty();
        assertThat(coordinator.onCustomerSpeech(SESSION, 100)).contains(turn);

        assertThat(turn.isCancelled()).isTrue();
    }

    @Test
    void silenceResetsTheAccumulatorSoScatteredNoiseNeverAddsUp() {
        AgentTurnHandle turn = coordinator.beginAgentTurn(SESSION);

        coordinator.onCustomerSpeech(SESSION, 200);
        coordinator.onCustomerSilence(SESSION);
        assertThat(coordinator.onCustomerSpeech(SESSION, 200)).isEmpty();

        assertThat(turn.isActive()).isTrue();
    }

    @Test
    void aNewAgentTurnReclaimsTheFloorAfterABargeIn() {
        coordinator.beginAgentTurn(SESSION);
        coordinator.onCustomerSpeech(SESSION, 400);
        assertThat(coordinator.isAgentAudioAllowed(SESSION)).isFalse();

        coordinator.beginAgentTurn(SESSION);

        assertThat(coordinator.isAgentAudioAllowed(SESSION)).isTrue();
        assertThat(coordinator.phase(SESSION)).isEqualTo(TurnPhase.AGENT_SPEAKING);
    }

    @Test
    void startingANewTurnCancelsAnyTurnStillInFlight() {
        AgentTurnHandle first = coordinator.beginAgentTurn(SESSION);

        AgentTurnHandle second = coordinator.beginAgentTurn(SESSION);

        assertThat(first.isCancelled()).isTrue();
        assertThat(second.isActive()).isTrue();
        assertThat(second.turnNumber()).isGreaterThan(first.turnNumber());
    }

    @Test
    void completingACancelledTurnDoesNotGiveTheFloorBack() {
        AgentTurnHandle turn = coordinator.beginAgentTurn(SESSION);
        coordinator.onCustomerSpeech(SESSION, 400);

        coordinator.completeAgentTurn(turn);

        assertThat(coordinator.phase(SESSION)).isEqualTo(TurnPhase.LISTENING);
        assertThat(coordinator.isAgentAudioAllowed(SESSION)).isFalse();
    }

    @Test
    void aTurnIsInterruptedOnlyOnce() {
        AgentTurnHandle turn = coordinator.beginAgentTurn(SESSION);

        assertThat(coordinator.onCustomerSpeech(SESSION, 400)).contains(turn);
        assertThat(coordinator.onCustomerSpeech(SESSION, 400)).isEmpty();
    }

    @Test
    void speechWhileTheAgentIsNotSpeakingIsNotABargeIn() {
        // The customer already has the floor; there is nothing to interrupt.
        assertThat(coordinator.onCustomerSpeech(SESSION, 5000)).isEmpty();
        assertThat(coordinator.isAgentAudioAllowed(SESSION)).isTrue();
    }

    @Test
    void releasingASessionDropsItsState() {
        coordinator.beginAgentTurn(SESSION);
        coordinator.onCustomerSpeech(SESSION, 400);
        assertThat(coordinator.isAgentAudioAllowed(SESSION)).isFalse();

        coordinator.release(SESSION);

        assertThat(coordinator.phase(SESSION)).isEqualTo(TurnPhase.IDLE);
        assertThat(coordinator.isAgentAudioAllowed(SESSION)).isTrue();
    }
}

package com.bankvoiceagent.conversation;

import com.bankvoiceagent.config.AgentProperties;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

/**
 * Turn-taking and barge-in as runtime state.
 *
 * <p>Interruption handling cannot live in prompt wording: when a customer speaks over the agent, the
 * agent has to actually stop, and any audio or tool work still in flight from the interrupted turn
 * has to be prevented from landing. This holds that state per session and is the authority on
 * whether agent audio may be emitted right now.
 *
 * <p>Barge-in is only honoured once speech has been sustained past a configured threshold, so a
 * cough, a door, or a single noisy frame does not cut the agent off mid-sentence. Sustained speech
 * cancels the current turn immediately.
 */
@Service
public class TurnCoordinator {

    private static final Logger log = LoggerFactory.getLogger(TurnCoordinator.class);

    private final AgentProperties properties;
    private final Map<String, SessionTurnState> sessions = new ConcurrentHashMap<>();

    public TurnCoordinator(AgentProperties properties) {
        this.properties = properties;
    }

    /** Called when a session starts. */
    public void register(String sessionId) {
        sessions.put(sessionId, new SessionTurnState());
    }

    public void release(String sessionId) {
        sessions.remove(sessionId);
    }

    public TurnPhase phase(String sessionId) {
        SessionTurnState state = sessions.get(sessionId);
        return state == null ? TurnPhase.IDLE : state.phase;
    }

    /**
     * Claims the floor for the agent. Any turn still in flight is cancelled first, so two overlapping
     * responses can never both be speaking.
     */
    public synchronized AgentTurnHandle beginAgentTurn(String sessionId) {
        SessionTurnState state = sessions.computeIfAbsent(sessionId, ignored -> new SessionTurnState());
        if (state.active != null) {
            state.active.cancel();
        }
        AgentTurnHandle handle = new AgentTurnHandle(sessionId, state.turnCounter.incrementAndGet());
        state.active = handle;
        state.phase = TurnPhase.AGENT_SPEAKING;
        state.sustainedSpeechMillis = 0;
        state.floorHeldByCustomer = false;
        return handle;
    }

    /** Marks the agent as thinking (deciding or running a tool) without yet holding audio. */
    public synchronized void beginThinking(String sessionId) {
        SessionTurnState state = sessions.computeIfAbsent(sessionId, ignored -> new SessionTurnState());
        state.phase = TurnPhase.AGENT_THINKING;
    }

    /** Ends a turn normally. A cancelled turn does not regain the floor. */
    public synchronized void completeAgentTurn(AgentTurnHandle handle) {
        SessionTurnState state = sessions.get(handle.sessionId());
        if (state == null || state.active != handle) {
            return;
        }
        if (handle.isActive()) {
            state.phase = TurnPhase.LISTENING;
        }
        state.active = null;
    }

    /**
     * Reports detected customer speech while the agent may be speaking.
     *
     * <p>Callers pass the duration of the speech segment observed since the last report. Providers
     * that emit their own voice-activity events (OpenAI Realtime's speech-started, Twilio's marks)
     * should translate them into calls here rather than implementing their own interruption rules.
     *
     * @return the cancelled turn when this speech constituted a valid barge-in, otherwise empty
     */
    public synchronized Optional<AgentTurnHandle> onCustomerSpeech(String sessionId, long speechMillis) {
        SessionTurnState state = sessions.get(sessionId);
        if (state == null || speechMillis <= 0) {
            return Optional.empty();
        }

        state.sustainedSpeechMillis += speechMillis;

        if (state.phase != TurnPhase.AGENT_SPEAKING || state.active == null) {
            return Optional.empty();
        }
        if (state.sustainedSpeechMillis < bargeInThresholdMillis()) {
            // Not yet a real interruption: keep the agent speaking.
            return Optional.empty();
        }

        AgentTurnHandle interrupted = state.active;
        if (!interrupted.cancel()) {
            return Optional.empty();
        }
        state.active = null;
        state.phase = TurnPhase.LISTENING;
        state.sustainedSpeechMillis = 0;
        state.floorHeldByCustomer = true;
        log.debug("Barge-in cancelled agent turn {} on session {}", interrupted.turnNumber(), sessionId);
        return Optional.of(interrupted);
    }

    /**
     * Reports a speech onset that a provider's own voice-activity detector has already confirmed
     * (OpenAI Realtime's {@code input_audio_buffer.speech_started}, for example).
     *
     * <p>Unlike {@link #onCustomerSpeech}, this does not re-apply the sustained-speech threshold:
     * the provider has already filtered noise with a model tuned for it, and double-thresholding
     * would only delay a barge-in the provider is already confident about.
     *
     * @return the cancelled turn when the agent was speaking, otherwise empty
     */
    public synchronized Optional<AgentTurnHandle> onProviderDetectedSpeechStart(String sessionId) {
        SessionTurnState state = sessions.get(sessionId);
        if (state == null || state.phase != TurnPhase.AGENT_SPEAKING || state.active == null) {
            return Optional.empty();
        }
        AgentTurnHandle interrupted = state.active;
        if (!interrupted.cancel()) {
            return Optional.empty();
        }
        state.active = null;
        state.phase = TurnPhase.LISTENING;
        state.sustainedSpeechMillis = 0;
        state.floorHeldByCustomer = true;
        log.debug("Provider VAD barge-in cancelled agent turn {} on session {}",
                interrupted.turnNumber(), sessionId);
        return Optional.of(interrupted);
    }

    /** Called on a silence gap; resets the sustained-speech accumulator. */
    public synchronized void onCustomerSilence(String sessionId) {
        SessionTurnState state = sessions.get(sessionId);
        if (state != null) {
            state.sustainedSpeechMillis = 0;
        }
    }

    /**
     * The gate the media path must consult before writing agent audio to the transport.
     *
     * <p>Audio flows by default; it is suppressed only once the customer has actually taken the
     * floor through a valid barge-in, and stays suppressed until the agent legitimately begins a new
     * turn. Defaulting to allow matters: a provider stream that never registered turn state, or a
     * response whose start we did not observe, must still be audible rather than silently muted.
     */
    public boolean isAgentAudioAllowed(String sessionId) {
        SessionTurnState state = sessions.get(sessionId);
        if (state == null) {
            return true;
        }
        return !state.floorHeldByCustomer;
    }

    private long bargeInThresholdMillis() {
        return properties.getOrchestration().getTurnTaking().getBargeInThreshold().toMillis();
    }

    private static final class SessionTurnState {
        private final AtomicLong turnCounter = new AtomicLong();
        private volatile TurnPhase phase = TurnPhase.LISTENING;
        private volatile AgentTurnHandle active;
        private long sustainedSpeechMillis;
        private volatile boolean floorHeldByCustomer;
    }
}

package com.bankvoiceagent.conversation;

public enum TurnPhase {
    /** No call activity yet. */
    IDLE,
    /** The customer holds the floor; agent audio must not be emitted. */
    LISTENING,
    /** The agent is deciding or running a tool; no audio yet. */
    AGENT_THINKING,
    /** The agent holds the floor and audio is flowing. */
    AGENT_SPEAKING
}

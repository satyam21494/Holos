package com.bankvoiceagent.orchestration;

/**
 * How much is at stake in this turn. Drives confirmation strictness and how eagerly the runtime
 * hands to a human. Derived deterministically from the intent, the candidate tool, and the
 * conversation state — never from model output.
 */
public enum ConversationRisk {
    /** Informational turn; nothing changes and no protected data is read. */
    LOW,
    /** Protected data is read, or the customer is showing frustration. */
    ELEVATED,
    /** Money moves, a card is blocked, fraud is alleged, or verification is failing. */
    HIGH
}

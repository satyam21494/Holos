package com.bankvoiceagent.conversation;

import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Token for one agent turn. Work started under a handle must check {@link #isActive()} before it
 * speaks or commits anything: a barge-in cancels the handle, and anything still in flight under a
 * cancelled handle has lost the floor and must produce no output.
 *
 * <p>Turn numbers are monotonic per session, so a late frame from an older turn can be recognised
 * and dropped rather than played over the customer.
 */
public final class AgentTurnHandle {

    private final String sessionId;
    private final long turnNumber;
    private final AtomicBoolean cancelled = new AtomicBoolean(false);

    AgentTurnHandle(String sessionId, long turnNumber) {
        this.sessionId = sessionId;
        this.turnNumber = turnNumber;
    }

    public String sessionId() {
        return sessionId;
    }

    public long turnNumber() {
        return turnNumber;
    }

    public boolean isActive() {
        return !cancelled.get();
    }

    public boolean isCancelled() {
        return cancelled.get();
    }

    /** Returns true if this call performed the cancellation, false if it was already cancelled. */
    boolean cancel() {
        return cancelled.compareAndSet(false, true);
    }
}

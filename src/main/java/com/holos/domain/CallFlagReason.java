package com.holos.domain;

/**
 * Why a live call was flagged for a supervisor to look at later — deliberately its own vocabulary,
 * not {@link EscalationReason}. Every {@code EscalationReason} value means "hand off to a human
 * right now" and interrupts the call's own flow; a flag does neither. It is a durable annotation
 * left on the call for after-the-fact review, and the call keeps running exactly as it would have
 * otherwise.
 */
public enum CallFlagReason {
    /**
     * The live sentiment read reached (or exceeded) the tenant's configured trigger threshold on
     * some turn. Named for what the code actually checks — the sentiment read at one turn, not a
     * run of several consecutive turns — so this does not overclaim a "sustained" pattern that
     * nothing here tracks.
     */
    SENTIMENT_THRESHOLD_REACHED
}

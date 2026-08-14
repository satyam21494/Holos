package com.bankvoiceagent.orchestration;

/**
 * Coarse read of how the customer sounds. Used to bias toward a human, never to change what a
 * workflow is allowed to do.
 */
public enum SentimentSignal {
    NEUTRAL,
    FRUSTRATED,
    DISTRESSED
}

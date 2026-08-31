package com.holos.billing;

import java.time.Duration;
import java.time.Instant;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

/**
 * A minimal circuit breaker around {@link RazorpayClient}'s HTTP calls: after enough consecutive
 * failures, stop sending real requests for a cooldown window instead of continuing to hammer a
 * provider that's genuinely down — each attempt during an outage is latency a caller (a real
 * checkout request, a real webhook re-delivery) would rather fail fast on than wait out.
 *
 * <p>Deliberately simple — one instance per {@link RazorpayClient} bean (a process-local,
 * in-memory breaker, not a distributed one; Holos runs Razorpay traffic through one logical
 * client, not a fleet needing shared breaker state). Half-open behavior falls out of the state
 * machine itself rather than a separate explicit state: once {@link #assertClosed} lets a call
 * through again after the cooldown elapses, that single call's own outcome decides what happens
 * next — {@link #recordSuccess} fully resets, {@link #recordFailure} immediately re-opens for
 * another cooldown window since the failure streak is still at or above threshold.
 */
final class RazorpayCircuitBreaker {

    private static final int FAILURE_THRESHOLD = 5;
    private static final Duration OPEN_DURATION = Duration.ofSeconds(30);

    private final AtomicInteger consecutiveFailures = new AtomicInteger(0);
    private final AtomicReference<Instant> openUntil = new AtomicReference<>(null);

    /** Throws a {@link RazorpayApiException} with status 503 — the same synthesized code {@link
     * RazorpayClient#sendOnce} uses for a raw network failure — if the circuit is currently open,
     * so a caller sees one consistent "Razorpay is unavailable right now" signal regardless of
     * whether this call would have failed on the network or was short-circuited here. */
    void assertClosed() {
        Instant until = openUntil.get();
        if (until != null && Instant.now().isBefore(until)) {
            throw new RazorpayApiException(503,
                    "Razorpay circuit breaker open until " + until + " after " + FAILURE_THRESHOLD + " consecutive failures");
        }
    }

    void recordSuccess() {
        consecutiveFailures.set(0);
        openUntil.set(null);
    }

    void recordFailure() {
        if (consecutiveFailures.incrementAndGet() >= FAILURE_THRESHOLD) {
            openUntil.set(Instant.now().plus(OPEN_DURATION));
        }
    }
}

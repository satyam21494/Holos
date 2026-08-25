package com.holos.ratelimit;

import java.time.Duration;
import java.time.Instant;
import java.util.Deque;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentLinkedDeque;
import org.springframework.stereotype.Component;

/**
 * First piece of rate-limiting infrastructure in this codebase — see the M1 finding in
 * {@code docs/post-pr60-production-readiness-review.md}: the LLM-backed Vibe Agent Studio
 * generation endpoint spends real provider money per call and had no rate limiting at all, on an
 * endpoint reachable by any authenticated tenant user.
 *
 * <p>A simple in-memory sliding window, keyed by whatever string the caller wants to scope on
 * (e.g. {@code "vibe-generate:" + tenantId}) — correct for a single instance, and deliberately not
 * more than that: this is meant to close the specific gap it was written for, not to be a general
 * distributed rate-limiting platform. A multi-instance deployment would need a shared store (Redis
 * or the database) instead; that's a real follow-up, not silently pretended to be solved here.
 */
@Component
public class InMemoryRateLimiter {

    private final ConcurrentHashMap<String, Deque<Instant>> hits = new ConcurrentHashMap<>();

    /** @return {@code true} if this call is allowed (and is now counted against the window),
     * {@code false} if {@code key} has already made {@code maxPerWindow} calls within {@code window}. */
    public boolean tryAcquire(String key, int maxPerWindow, Duration window) {
        Instant now = Instant.now();
        Instant cutoff = now.minus(window);
        Deque<Instant> deque = hits.computeIfAbsent(key, ignored -> new ConcurrentLinkedDeque<>());
        synchronized (deque) {
            while (!deque.isEmpty() && deque.peekFirst().isBefore(cutoff)) {
                deque.pollFirst();
            }
            if (deque.size() >= maxPerWindow) {
                return false;
            }
            deque.addLast(now);
            return true;
        }
    }
}

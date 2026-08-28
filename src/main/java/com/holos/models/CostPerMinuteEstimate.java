package com.holos.models;

import java.util.Objects;

/**
 * A range, not a point estimate — every real per-minute voice-AI cost figure (this codebase's own
 * or a competitor's published one) is a range in practice: cached vs. uncached prompts, how much the
 * caller vs. the agent talks, how long tool calls run. Presenting a single number would be more
 * precise-looking and less honest than what {@code docs/production-readiness-delta.md} already
 * flagged this codebase for refusing to do — invent a blended figure with no real basis.
 *
 * @param lowUsd approximate best-case USD/minute
 * @param highUsd approximate worst-case (uncached) USD/minute
 * @param source where this range came from — always a real, named source, never invented for this
 *               catalog; see {@link ModelCatalogEntry} for the full sourcing note per model
 */
public record CostPerMinuteEstimate(double lowUsd, double highUsd, String source) {

    public CostPerMinuteEstimate {
        if (lowUsd < 0 || highUsd < 0) {
            throw new IllegalArgumentException("costPerMinute must not be negative");
        }
        if (highUsd < lowUsd) {
            throw new IllegalArgumentException("highUsd must be >= lowUsd");
        }
        Objects.requireNonNull(source, "source");
    }
}

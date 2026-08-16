package com.holos.handoff;

public record HandoffRequest(
        HandoffChannel channel,
        String destination,
        HandoffSummary summary
) {
}

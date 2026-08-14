package com.bankvoiceagent.handoff;

public record HandoffRequest(
        HandoffChannel channel,
        String destination,
        HandoffSummary summary
) {
}

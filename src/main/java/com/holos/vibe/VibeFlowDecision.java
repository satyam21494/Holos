package com.holos.vibe;

import java.util.List;

/**
 * Provider output intentionally selects a registered workflow rather than emitting executable
 * instructions. The service builds and validates the actual graph itself.
 */
public record VibeFlowDecision(
        String workflowKey,
        String title,
        String summary,
        List<String> safetyNotes
) {
}

package com.holos.vibe;

import com.holos.agent.FlowGraph;
import java.time.Instant;
import java.util.List;

public record VibeFlowGenerationResponse(
        String generationId,
        String agentId,
        String baseVersionId,
        String objective,
        String context,
        String title,
        String summary,
        FlowGraph graph,
        List<String> toolBindings,
        List<String> safetyNotes,
        String provider,
        VibeGenerationStatus status,
        String createdBy,
        Instant createdAt,
        String appliedBy,
        String appliedVersionId,
        Instant appliedAt,
        String rejectedBy,
        String rejectionReason,
        Instant rejectedAt
) {
}

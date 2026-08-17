package com.holos.agent;

import java.time.Instant;

public record AgentVersionResponse(
        String versionId,
        String agentId,
        int versionNumber,
        AgentVersionStatus status,
        AgentType agentType,
        String promptText,
        FlowGraph graph,
        Instant createdAt,
        Instant promotedAt,
        String promotedBy
) {

    /** {@code graph} is {@code null} for a {@link AgentType#SINGLE_PROMPT} version, never an empty one. */
    public static AgentVersionResponse from(AgentVersion version, FlowGraph graph) {
        return new AgentVersionResponse(
                version.getVersionId(),
                version.getAgentDefinition().getAgentId(),
                version.getVersionNumber(),
                version.getStatus(),
                version.getAgentType(),
                version.getPromptText(),
                graph,
                version.getCreatedAt(),
                version.getPromotedAt(),
                version.getPromotedBy()
        );
    }
}

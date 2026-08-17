package com.holos.agent;

import java.time.Instant;

public record AgentDefinitionResponse(
        String agentId,
        String tenantId,
        String name,
        String industry,
        Instant createdAt
) {

    public static AgentDefinitionResponse from(AgentDefinition agent) {
        return new AgentDefinitionResponse(
                agent.getAgentId(),
                agent.getTenantId(),
                agent.getName(),
                agent.getIndustry(),
                agent.getCreatedAt()
        );
    }
}

package com.holos.tools.custom;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.holos.agent.AgentDefinitionRepository;
import com.holos.agent.AgentVersionRepository;
import java.util.ArrayList;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CustomToolDependencyService {
    private final AgentDefinitionRepository agents;
    private final AgentVersionRepository versions;
    private final ObjectMapper mapper;
    public CustomToolDependencyService(AgentDefinitionRepository agents, AgentVersionRepository versions, ObjectMapper mapper) {
        this.agents = agents; this.versions = versions; this.mapper = mapper;
    }
    public record Dependency(String agentId, String agentName, String versionId, int versionNumber, String status, String nodeId) {}

    @Transactional(readOnly = true)
    public List<Dependency> find(String tenant, String tool) {
        var result = new ArrayList<Dependency>();
        for (var agent : agents.findByTenantId(tenant)) {
            for (var version : versions.findByAgentDefinitionOrderByVersionNumberDesc(agent)) {
                if (version.getGraphJson() == null || version.getGraphJson().isBlank()) continue;
                try {
                    var graph = mapper.readTree(version.getGraphJson());
                    for (var node : graph.path("nodes")) {
                        if (tool.equals(node.path("toolName").asText())) {
                            result.add(new Dependency(agent.getAgentId(), agent.getName(), version.getVersionId(),
                                    version.getVersionNumber(), version.getStatus().name(), node.path("id").asText()));
                        }
                    }
                } catch (com.fasterxml.jackson.core.JsonProcessingException e) {
                    throw new IllegalArgumentException("Cannot verify dependencies: a stored agent graph is invalid.");
                }
            }
        }
        return List.copyOf(result);
    }
}

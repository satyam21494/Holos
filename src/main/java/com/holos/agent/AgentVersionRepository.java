package com.holos.agent;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AgentVersionRepository extends JpaRepository<AgentVersion, Long> {

    Optional<AgentVersion> findByVersionId(String versionId);

    List<AgentVersion> findByAgentDefinitionOrderByVersionNumberDesc(AgentDefinition agentDefinition);

    Optional<AgentVersion> findTopByAgentDefinitionOrderByVersionNumberDesc(AgentDefinition agentDefinition);

    List<AgentVersion> findByAgentDefinitionAndStatus(AgentDefinition agentDefinition, AgentVersionStatus status);
}

package com.holos.agent;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AgentDefinitionRepository extends JpaRepository<AgentDefinition, Long> {

    Optional<AgentDefinition> findByAgentId(String agentId);

    List<AgentDefinition> findByTenantId(String tenantId);
}

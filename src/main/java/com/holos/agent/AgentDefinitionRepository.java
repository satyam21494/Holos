package com.holos.agent;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AgentDefinitionRepository extends JpaRepository<AgentDefinition, Long> {

    Optional<AgentDefinition> findByAgentId(String agentId);

    /**
     * Filters by tenant and id together, so an agent belonging to another tenant and one that was
     * never created at all are indistinguishable to the caller — no row satisfies either query, the
     * same natural-key discipline every other tenant-scoped lookup in this codebase already applies.
     */
    Optional<AgentDefinition> findByAgentIdAndTenantId(String agentId, String tenantId);

    List<AgentDefinition> findByTenantId(String tenantId);
}

package com.holos.agent;

import java.util.List;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AgentVersionEventRepository extends JpaRepository<AgentVersionEvent, Long> {

    List<AgentVersionEvent> findByTenantIdAndAgentIdOrderByCreatedAtDescIdDesc(
            String tenantId, String agentId, Pageable pageable);

    List<AgentVersionEvent> findByTenantIdAndVersionIdAndToStatus(
            String tenantId, String versionId, AgentVersionStatus toStatus);
}

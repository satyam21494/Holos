package com.holos.simulation;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SimulationTestCaseRepository extends JpaRepository<SimulationTestCase, Long> {
    List<SimulationTestCase> findByTenantIdOrderByCreatedAtDesc(String tenantId);
    List<SimulationTestCase> findByTenantIdAndAgentIdOrderByCreatedAtDesc(String tenantId, String agentId);
    Optional<SimulationTestCase> findByTenantIdAndTestCaseId(String tenantId, String testCaseId);
}

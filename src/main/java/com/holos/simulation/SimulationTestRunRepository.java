package com.holos.simulation;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SimulationTestRunRepository extends JpaRepository<SimulationTestRun, Long> {
    List<SimulationTestRun> findByTenantIdOrderByStartedAtDesc(String tenantId);
    Optional<SimulationTestRun> findByTenantIdAndRunId(String tenantId, String runId);
}

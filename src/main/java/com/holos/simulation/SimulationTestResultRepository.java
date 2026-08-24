package com.holos.simulation;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SimulationTestResultRepository extends JpaRepository<SimulationTestResult, Long> {
    List<SimulationTestResult> findByTenantIdAndRunIdOrderByIdAsc(String tenantId, String runId);
    Optional<SimulationTestResult> findByTenantIdAndRunIdAndResultId(String tenantId, String runId, String resultId);
}

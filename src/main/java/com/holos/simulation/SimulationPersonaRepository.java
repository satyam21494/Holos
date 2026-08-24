package com.holos.simulation;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SimulationPersonaRepository extends JpaRepository<SimulationPersona, Long> {
    List<SimulationPersona> findByTenantIdOrderByCreatedAtDesc(String tenantId);
    Optional<SimulationPersona> findByTenantIdAndPersonaId(String tenantId, String personaId);
}

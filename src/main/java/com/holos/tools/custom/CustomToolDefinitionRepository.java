package com.holos.tools.custom;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CustomToolDefinitionRepository extends JpaRepository<CustomToolDefinition, Long> {

    Optional<CustomToolDefinition> findByTenantIdAndToolName(String tenantId, String toolName);

    List<CustomToolDefinition> findByTenantId(String tenantId);
}

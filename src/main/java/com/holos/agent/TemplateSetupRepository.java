package com.holos.agent;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TemplateSetupRepository extends JpaRepository<TemplateSetup, String> {
    List<TemplateSetup> findByTenantId(String tenantId);
    Optional<TemplateSetup> findByIdAndTenantId(String id, String tenantId);
}

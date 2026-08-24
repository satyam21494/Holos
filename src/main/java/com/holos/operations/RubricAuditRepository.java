package com.holos.operations;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface RubricAuditRepository extends JpaRepository<RubricAudit, Long> {
    List<RubricAudit> findByTenantIdAndRubricIdOrderByOccurredAtDesc(String tenantId, String rubricId);
}

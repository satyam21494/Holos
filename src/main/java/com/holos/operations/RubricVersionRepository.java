package com.holos.operations;

import java.util.*;
import org.springframework.data.jpa.repository.JpaRepository;

public interface RubricVersionRepository extends JpaRepository<RubricVersion, Long> {
    List<RubricVersion> findByTenantIdAndRubricIdOrderByVersionNumberDesc(String tenantId, String rubricId);
    Optional<RubricVersion> findByTenantIdAndVersionId(String tenantId, String versionId);
}

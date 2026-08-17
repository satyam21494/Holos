package com.holos.qa;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface QaResultRepository extends JpaRepository<QaResult, Long> {

    List<QaResult> findBySessionId(String sessionId);

    List<QaResult> findByTenantIdOrderByEvaluatedAtDesc(String tenantId);

    List<QaResult> findByTenantIdAndSessionIdOrderByEvaluatedAtDesc(String tenantId, String sessionId);

    /**
     * Filters by tenant and result id together, so a result belonging to another tenant and one
     * that was never created at all are indistinguishable to the caller — the same natural-key
     * discipline {@code PostCallAnalysisResultRepository}'s tenant-scoped lookups already establish.
     */
    Optional<QaResult> findByTenantIdAndResultId(String tenantId, String resultId);
}

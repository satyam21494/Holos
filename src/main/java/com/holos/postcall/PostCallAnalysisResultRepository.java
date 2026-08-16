package com.holos.postcall;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PostCallAnalysisResultRepository extends JpaRepository<PostCallAnalysisResult, Long> {

    List<PostCallAnalysisResult> findBySessionId(String sessionId);

    List<PostCallAnalysisResult> findByTenantIdOrderByEvaluatedAtDesc(String tenantId);

    List<PostCallAnalysisResult> findByTenantIdAndSessionIdOrderByEvaluatedAtDesc(String tenantId, String sessionId);

    /**
     * Filters by tenant and result id together, so a result belonging to another tenant and one
     * that was never created at all are indistinguishable to the caller — the same natural-key
     * discipline {@code CustomToolDefinitionRepository}'s tenant-scoped lookups already establish.
     */
    Optional<PostCallAnalysisResult> findByTenantIdAndResultId(String tenantId, String resultId);
}

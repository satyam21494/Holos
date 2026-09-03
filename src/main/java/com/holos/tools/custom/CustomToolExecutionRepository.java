package com.holos.tools.custom;

import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface CustomToolExecutionRepository extends JpaRepository<CustomToolExecution, Long> {
    Optional<CustomToolExecution> findByTenantIdAndExecutionId(String tenantId, String executionId);
    @Query("select e from CustomToolExecution e where e.tenantId = :tenant "
            + "and (:tool is null or e.toolName = :tool) and (:status is null or e.status = :status) "
            + "and (:q is null or lower(e.toolName) like lower(concat('%', :q, '%')) "
            + "or lower(e.executionId) like lower(concat('%', :q, '%')) "
            + "or lower(e.sessionId) like lower(concat('%', :q, '%'))) order by e.startedAt desc, e.id desc")
    Page<CustomToolExecution> search(@Param("tenant") String tenant, @Param("tool") String tool,
            @Param("status") String status, @Param("q") String q, Pageable pageable);
}

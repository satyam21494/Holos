package com.holos.vibe;

import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface VibeFlowGenerationRepository extends JpaRepository<VibeFlowGeneration, Long> {

    List<VibeFlowGeneration> findTop50ByTenantIdAndAgentIdOrderByCreatedAtDesc(String tenantId, String agentId);

    Optional<VibeFlowGeneration> findByGenerationIdAndTenantIdAndAgentId(
            String generationId, String tenantId, String agentId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select generation from VibeFlowGeneration generation where generation.generationId = :generationId "
            + "and generation.tenantId = :tenantId and generation.agentId = :agentId")
    Optional<VibeFlowGeneration> findForUpdate(
            @Param("generationId") String generationId,
            @Param("tenantId") String tenantId,
            @Param("agentId") String agentId
    );
}

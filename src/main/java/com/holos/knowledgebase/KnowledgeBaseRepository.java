package com.holos.knowledgebase;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface KnowledgeBaseRepository extends JpaRepository<KnowledgeBase, Long> {

    Optional<KnowledgeBase> findByKnowledgeBaseId(String knowledgeBaseId);

    List<KnowledgeBase> findByTenantId(String tenantId);

    /** Every knowledge base opted into scheduled re-sync -- what {@link KnowledgeBaseResyncScheduler}
     * sweeps, regardless of tenant (the sweep itself is not a tenant-scoped request). */
    List<KnowledgeBase> findBySyncScheduleIsNotNull();
}

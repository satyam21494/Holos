package com.holos.knowledgebase;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface KnowledgeBaseRepository extends JpaRepository<KnowledgeBase, Long> {

    Optional<KnowledgeBase> findByKnowledgeBaseId(String knowledgeBaseId);

    List<KnowledgeBase> findByTenantId(String tenantId);
}

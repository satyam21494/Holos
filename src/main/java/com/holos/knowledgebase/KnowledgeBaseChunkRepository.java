package com.holos.knowledgebase;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface KnowledgeBaseChunkRepository extends JpaRepository<KnowledgeBaseChunk, Long> {

    List<KnowledgeBaseChunk> findByKnowledgeBase(KnowledgeBase knowledgeBase);
}

package com.holos.knowledgebase;

import java.time.Instant;

public record KnowledgeBaseResponse(
        String knowledgeBaseId,
        String tenantId,
        String name,
        KnowledgeBaseSourceType sourceType,
        String syncSchedule,
        String sourceRef,
        Instant lastSyncedAt,
        Instant createdAt
) {

    public static KnowledgeBaseResponse from(KnowledgeBase knowledgeBase) {
        return new KnowledgeBaseResponse(
                knowledgeBase.getKnowledgeBaseId(),
                knowledgeBase.getTenantId(),
                knowledgeBase.getName(),
                knowledgeBase.getSourceType(),
                knowledgeBase.getSyncSchedule(),
                knowledgeBase.getSourceRef(),
                knowledgeBase.getLastSyncedAt(),
                knowledgeBase.getCreatedAt()
        );
    }
}

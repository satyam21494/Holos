package com.holos.knowledgebase;

import java.time.Instant;

/** Deliberately omits {@code embeddingJson}/{@code embeddingDimensions} — internal representation
 * detail a caller of this API has no use for and that would only grow the response body. */
public record KnowledgeBaseChunkResponse(
        String chunkId,
        String knowledgeBaseId,
        String content,
        String sourceRef,
        Instant createdAt
) {

    public static KnowledgeBaseChunkResponse from(KnowledgeBaseChunk chunk) {
        return new KnowledgeBaseChunkResponse(
                chunk.getChunkId(),
                chunk.getKnowledgeBase().getKnowledgeBaseId(),
                chunk.getContent(),
                chunk.getSourceRef(),
                chunk.getCreatedAt()
        );
    }
}

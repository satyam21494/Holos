package com.holos.knowledgebase;

public record KnowledgeBaseSearchResultResponse(KnowledgeBaseChunkResponse chunk, double score) {

    public static KnowledgeBaseSearchResultResponse from(KnowledgeBaseService.ScoredChunk scored) {
        return new KnowledgeBaseSearchResultResponse(
                KnowledgeBaseChunkResponse.from(scored.chunk()), scored.score());
    }
}

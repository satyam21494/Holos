package com.holos.knowledgebase;

import java.util.List;

/** {@code question} is already bounded (see {@link KnowledgeBaseFallbackGateway}); {@code contextChunks}
 * are the top-scoring retrieved passages, in descending relevance order, as plain text -- no
 * chunk metadata (source, score) crosses this boundary, the same "just the content, not the
 * provenance" shape {@code PostCallExtractionPort}'s request carries. */
public record KnowledgeBaseAnswerRequest(String question, List<String> contextChunks) {
}

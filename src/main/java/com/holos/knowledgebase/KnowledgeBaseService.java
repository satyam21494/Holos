package com.holos.knowledgebase;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.Comparator;
import java.util.List;
import org.springframework.stereotype.Service;

/**
 * Create, populate, and search knowledge bases — tenant-scoped on every call, the same
 * non-negotiable rule every other tenant-owned resource in this codebase already follows.
 *
 * <p>Similarity search runs entirely in application code: load every chunk for the knowledge base,
 * score each against the query embedding, sort. That is the right amount of engineering for what
 * this slice needs to prove — that retrieval and ranking are correct — and the wrong amount for
 * production scale. A real deployment reaches for pgvector's HNSW index specifically because this
 * does not scale past a modest chunk count; swapping to it is a new adapter behind the same
 * {@link EmbeddingPort}/repository seam, not a rewrite of the logic here.
 */
@Service
public class KnowledgeBaseService {

    private final KnowledgeBaseRepository knowledgeBaseRepository;
    private final KnowledgeBaseChunkRepository chunkRepository;
    private final EmbeddingPort embeddingPort;
    private final ObjectMapper objectMapper;

    public KnowledgeBaseService(
            KnowledgeBaseRepository knowledgeBaseRepository,
            KnowledgeBaseChunkRepository chunkRepository,
            EmbeddingPort embeddingPort,
            ObjectMapper objectMapper
    ) {
        this.knowledgeBaseRepository = knowledgeBaseRepository;
        this.chunkRepository = chunkRepository;
        this.embeddingPort = embeddingPort;
        this.objectMapper = objectMapper;
    }

    public KnowledgeBase createKnowledgeBase(String tenantId, String name, KnowledgeBaseSourceType sourceType) {
        return knowledgeBaseRepository.save(new KnowledgeBase(tenantId, name, sourceType));
    }

    /** Embeds and stores one chunk. Called by {@code KnowledgeBaseIngestService} once per chunk it produces. */
    public KnowledgeBaseChunk addChunk(String tenantId, String knowledgeBaseId, String content, String sourceRef) {
        KnowledgeBase knowledgeBase = requireOwnedByTenant(tenantId, knowledgeBaseId);
        double[] embedding = embeddingPort.embed(content);
        KnowledgeBaseChunk chunk = new KnowledgeBaseChunk(
                knowledgeBase, content, writeJson(embedding), embedding.length, sourceRef);
        return chunkRepository.save(chunk);
    }

    /** Marks a knowledge base as freshly synced. Called once per ingest run, not once per chunk. */
    public void recordSync(String tenantId, String knowledgeBaseId) {
        KnowledgeBase knowledgeBase = requireOwnedByTenant(tenantId, knowledgeBaseId);
        knowledgeBase.recordSync();
        knowledgeBaseRepository.save(knowledgeBase);
    }

    public List<ScoredChunk> search(String tenantId, String knowledgeBaseId, String query, int topK) {
        KnowledgeBase knowledgeBase = requireOwnedByTenant(tenantId, knowledgeBaseId);
        double[] queryEmbedding = embeddingPort.embed(query);

        return chunkRepository.findByKnowledgeBase(knowledgeBase).stream()
                .map(chunk -> new ScoredChunk(chunk, similarity(queryEmbedding, chunk)))
                .sorted(Comparator.comparingDouble(ScoredChunk::score).reversed())
                .limit(Math.max(0, topK))
                .toList();
    }

    /**
     * A cross-tenant attempt and a genuinely unknown id must be indistinguishable to the caller —
     * the same "403 that does not confirm the resource exists elsewhere" discipline
     * {@code TenantAccessResolver} already applies to every other tenant-owned resource. Filtering
     * by tenant before the {@code orElseThrow} (rather than checking tenant match afterward and
     * throwing a different message) is what makes that true, not just documented.
     */
    private KnowledgeBase requireOwnedByTenant(String tenantId, String knowledgeBaseId) {
        return knowledgeBaseRepository.findByKnowledgeBaseId(knowledgeBaseId)
                .filter(knowledgeBase -> knowledgeBase.getTenantId().equals(tenantId))
                .orElseThrow(() -> new IllegalArgumentException("Unknown knowledge base: " + knowledgeBaseId));
    }

    private double similarity(double[] queryEmbedding, KnowledgeBaseChunk chunk) {
        if (chunk.getEmbeddingDimensions() != queryEmbedding.length) {
            throw new IllegalStateException(
                    "Embedding dimension mismatch on chunk " + chunk.getChunkId() + ": chunk has "
                            + chunk.getEmbeddingDimensions() + " dimensions, the current embedding provider "
                            + "produces " + queryEmbedding.length + ". Mixing embedding providers within one "
                            + "knowledge base is not supported — re-embed the knowledge base after switching.");
        }
        return cosineSimilarity(queryEmbedding, readJson(chunk.getEmbeddingJson()));
    }

    private double cosineSimilarity(double[] a, double[] b) {
        double dot = 0;
        double normA = 0;
        double normB = 0;
        for (int i = 0; i < a.length; i++) {
            dot += a[i] * b[i];
            normA += a[i] * a[i];
            normB += b[i] * b[i];
        }
        if (normA == 0 || normB == 0) {
            return 0;
        }
        return dot / (Math.sqrt(normA) * Math.sqrt(normB));
    }

    private String writeJson(double[] embedding) {
        try {
            return objectMapper.writeValueAsString(embedding);
        } catch (JsonProcessingException exception) {
            throw new IllegalStateException("Unable to serialize embedding.", exception);
        }
    }

    private double[] readJson(String embeddingJson) {
        try {
            return objectMapper.readValue(embeddingJson, double[].class);
        } catch (JsonProcessingException exception) {
            throw new IllegalStateException("Unable to deserialize embedding.", exception);
        }
    }

    public record ScoredChunk(KnowledgeBaseChunk chunk, double score) {
    }
}

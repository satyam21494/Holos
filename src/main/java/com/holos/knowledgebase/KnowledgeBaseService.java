package com.holos.knowledgebase;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.persistence.EntityNotFoundException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.springframework.scheduling.support.CronExpression;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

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

    public List<KnowledgeBase> listKnowledgeBases(String tenantId) {
        return knowledgeBaseRepository.findByTenantId(tenantId);
    }

    /** Public entry point for a tenant-scoped lookup by id — the same "unknown or not yours" 404
     * every method below already gets via {@link #requireOwnedByTenant}, exposed for callers (the
     * REST controller) that need just the knowledge base itself, not one of the operations on it. */
    public KnowledgeBase getKnowledgeBase(String tenantId, String knowledgeBaseId) {
        return requireOwnedByTenant(tenantId, knowledgeBaseId);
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

    /**
     * Diffs freshly chunked content against what is already stored, so re-ingesting an unchanged
     * source is a no-op rather than a full re-embed: a chunk whose exact content already exists is
     * kept as-is (its embedding, chunk id, and creation timestamp untouched — no embedding-provider
     * call spent on it), a chunk present before but absent now is deleted (the source dropped that
     * content, so retrieval should stop surfacing it), and only genuinely new content is embedded.
     * The single path both {@link KnowledgeBaseIngestService}'s first-time ingest and
     * {@link KnowledgeBaseResyncScheduler}'s later re-syncs go through — a first-time ingest is just
     * a diff against an empty existing set, not a separate code path.
     *
     * <p>{@code sourceRef} is recorded on the knowledge base itself (not only per-chunk) when
     * non-null, so a scheduled re-sync later knows where this content came from — see
     * {@link KnowledgeBase#recordSourceRef}.
     */
    @Transactional
    public List<KnowledgeBaseChunk> syncChunks(
            String tenantId, String knowledgeBaseId, List<String> freshContents, String sourceRef
    ) {
        KnowledgeBase knowledgeBase = requireOwnedByTenant(tenantId, knowledgeBaseId);
        List<KnowledgeBaseChunk> existing = chunkRepository.findByKnowledgeBase(knowledgeBase);
        Map<String, KnowledgeBaseChunk> existingByContent = new LinkedHashMap<>();
        for (KnowledgeBaseChunk chunk : existing) {
            existingByContent.putIfAbsent(chunk.getContent(), chunk);
        }

        Set<String> freshContentSet = new LinkedHashSet<>(freshContents);
        List<KnowledgeBaseChunk> stale = existing.stream()
                .filter(chunk -> !freshContentSet.contains(chunk.getContent()))
                .toList();
        if (!stale.isEmpty()) {
            chunkRepository.deleteAll(stale);
        }

        List<KnowledgeBaseChunk> result = new ArrayList<>();
        for (String content : freshContentSet) {
            KnowledgeBaseChunk unchanged = existingByContent.get(content);
            result.add(unchanged != null ? unchanged : addChunk(tenantId, knowledgeBaseId, content, sourceRef));
        }

        if (sourceRef != null) {
            knowledgeBase.recordSourceRef(sourceRef);
        }
        knowledgeBase.recordSync();
        knowledgeBaseRepository.save(knowledgeBase);
        return result;
    }

    /** Opts a knowledge base into periodic re-sync — {@link KnowledgeBaseResyncScheduler} picks up
     * any {@link KnowledgeBaseSourceType#URL} knowledge base with a non-null schedule from here on.
     * {@code cronSchedule} is validated eagerly (Spring's own six-field cron syntax, the same one
     * {@code CronExpression} already parses) so a typo fails this call immediately rather than
     * silently never firing on a schedule the scheduler can't parse later. */
    @Transactional
    public void enableScheduledSync(String tenantId, String knowledgeBaseId, String cronSchedule) {
        KnowledgeBase knowledgeBase = requireOwnedByTenant(tenantId, knowledgeBaseId);
        if (knowledgeBase.getSourceType() != KnowledgeBaseSourceType.URL) {
            throw new IllegalArgumentException(
                    "Scheduled re-sync only applies to URL knowledge bases, not " + knowledgeBase.getSourceType());
        }
        if (knowledgeBase.getSourceRef() == null) {
            // IllegalArgumentException, not IllegalStateException: this is caller-fixable ("ingest
            // first, then enable the schedule"), the same kind of bad-input problem the sourceType
            // check just above already reports this way — not the internal-failure case
            // ApiExceptionHandler's own javadoc reserves a bare IllegalStateException for, which
            // would otherwise surface to a REST caller as an opaque 500 instead of an actionable 400.
            throw new IllegalArgumentException(
                    "Knowledge base " + knowledgeBaseId + " has no recorded source URL yet — ingest it at least once first.");
        }
        try {
            CronExpression.parse(cronSchedule);
        } catch (IllegalArgumentException exception) {
            throw new IllegalArgumentException("Invalid cron schedule: " + cronSchedule, exception);
        }
        knowledgeBase.enableScheduledSync(cronSchedule);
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
     *
     * <p>{@link EntityNotFoundException}, not {@code IllegalArgumentException} — the same "unknown
     * or not yours" 404 {@code AgentVersionService.requireAgent} already throws for the identical
     * shape of lookup, and what {@code ApiExceptionHandler} maps to 404 rather than 400.
     */
    private KnowledgeBase requireOwnedByTenant(String tenantId, String knowledgeBaseId) {
        return knowledgeBaseRepository.findByKnowledgeBaseId(knowledgeBaseId)
                .filter(knowledgeBase -> knowledgeBase.getTenantId().equals(tenantId))
                .orElseThrow(() -> new EntityNotFoundException("Unknown knowledge base: " + knowledgeBaseId));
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

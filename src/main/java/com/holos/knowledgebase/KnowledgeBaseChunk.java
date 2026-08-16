package com.holos.knowledgebase;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/**
 * One retrievable passage of a {@link KnowledgeBase}, with its embedding.
 *
 * <p>{@code embeddingJson} is a plain serialized array, not a native vector column — see the
 * migration and {@link KnowledgeBaseService} for why. {@code embeddingDimensions} is stored
 * alongside it so a similarity search can refuse to compare embeddings from two different
 * providers (a real BGE-M3 adapter and the mock will never produce comparable vectors) with a clear
 * error instead of a wrong answer.
 */
@Entity
@Table(name = "knowledge_base_chunk")
public class KnowledgeBaseChunk {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "chunk_id", nullable = false, unique = true, updatable = false, length = 80)
    private String chunkId;

    @ManyToOne(optional = false)
    @JoinColumn(name = "knowledge_base_id", nullable = false, updatable = false)
    private KnowledgeBase knowledgeBase;

    @Column(nullable = false, updatable = false, length = 4000)
    private String content;

    @Column(name = "embedding_json", nullable = false, updatable = false, length = 20000)
    private String embeddingJson;

    @Column(name = "embedding_dimensions", nullable = false, updatable = false)
    private int embeddingDimensions;

    @Column(name = "source_ref", length = 500)
    private String sourceRef;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    protected KnowledgeBaseChunk() {
    }

    public KnowledgeBaseChunk(
            KnowledgeBase knowledgeBase, String content, String embeddingJson, int embeddingDimensions, String sourceRef
    ) {
        this.chunkId = "chk_" + UUID.randomUUID();
        this.knowledgeBase = Objects.requireNonNull(knowledgeBase, "knowledgeBase");
        this.content = Objects.requireNonNull(content, "content");
        this.embeddingJson = Objects.requireNonNull(embeddingJson, "embeddingJson");
        this.embeddingDimensions = embeddingDimensions;
        this.sourceRef = sourceRef;
    }

    @PrePersist
    void prePersist() {
        this.createdAt = Instant.now();
    }

    public Long getId() {
        return id;
    }

    public String getChunkId() {
        return chunkId;
    }

    public KnowledgeBase getKnowledgeBase() {
        return knowledgeBase;
    }

    public String getContent() {
        return content;
    }

    public String getEmbeddingJson() {
        return embeddingJson;
    }

    public int getEmbeddingDimensions() {
        return embeddingDimensions;
    }

    public String getSourceRef() {
        return sourceRef;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}

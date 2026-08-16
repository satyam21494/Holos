package com.holos.knowledgebase;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * Splits ingested text into passages sized for embedding and retrieval.
 *
 * <p>Packs whole sentences into each chunk up to {@code maxChunkChars}, rather than cutting at a
 * fixed character offset, so a chunk never ends mid-thought. Consecutive chunks share up to
 * {@code overlapChars} of trailing context from the previous one — a chunk boundary that fell in
 * the middle of the one relevant sentence would otherwise leave that sentence findable by neither
 * neighbour.
 *
 * <p>Not a port: chunking is pure, deterministic text processing, not an external system with a
 * production and a mock implementation — the swappable, provider-shaped seam in this subsystem is
 * {@link EmbeddingPort}, not this.
 *
 * <p>Character count, not a real tokenizer, is what bounds a chunk here. That is a real
 * approximation, not a precise budget against any particular embedding model's actual token limit —
 * a starting point to refine once a real {@link EmbeddingPort} adapter's own limits are known, the
 * same "starting point, not a permanent decision" caveat {@link ChunkingProperties} already states.
 */
@Component
@EnableConfigurationProperties(ChunkingProperties.class)
public class TextChunker {

    private static final Pattern SENTENCE_BOUNDARY = Pattern.compile("(?<=[.!?])\\s+");
    private static final Pattern WHITESPACE = Pattern.compile("\\s+");

    private final ChunkingProperties properties;

    public TextChunker(ChunkingProperties properties) {
        if (properties.getOverlapChars() >= properties.getMaxChunkChars()) {
            throw new IllegalStateException(
                    "agent.knowledge-base.chunking.overlap-chars (" + properties.getOverlapChars()
                            + ") must be smaller than max-chunk-chars (" + properties.getMaxChunkChars()
                            + "), or every chunk after the first would be mostly overlap.");
        }
        this.properties = properties;
    }

    public List<String> chunk(String text) {
        if (text == null || text.isBlank()) {
            return List.of();
        }

        String normalized = WHITESPACE.matcher(text.strip()).replaceAll(" ");
        List<String> chunks = new ArrayList<>();
        StringBuilder current = new StringBuilder();

        for (String sentence : SENTENCE_BOUNDARY.split(normalized)) {
            if (sentence.isBlank()) {
                continue;
            }
            for (String piece : sentence.length() > properties.getMaxChunkChars()
                    ? hardSplit(sentence)
                    : List.of(sentence)) {
                if (!current.isEmpty() && current.length() + 1 + piece.length() > properties.getMaxChunkChars()) {
                    chunks.add(current.toString());
                    current = new StringBuilder(overlapTail(current.toString()));
                }
                if (!current.isEmpty()) {
                    current.append(' ');
                }
                current.append(piece);
            }
        }
        if (!current.isEmpty()) {
            chunks.add(current.toString());
        }
        return chunks;
    }

    private String overlapTail(String text) {
        int overlap = properties.getOverlapChars();
        return overlap <= 0 || text.length() <= overlap ? "" : text.substring(text.length() - overlap);
    }

    /** A single sentence longer than the max is hard-split rather than dropped or left oversized. */
    private List<String> hardSplit(String text) {
        List<String> pieces = new ArrayList<>();
        int maxLen = properties.getMaxChunkChars();
        for (int i = 0; i < text.length(); i += maxLen) {
            pieces.add(text.substring(i, Math.min(text.length(), i + maxLen)));
        }
        return pieces;
    }
}

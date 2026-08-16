package com.holos.knowledgebase;

import java.util.Locale;
import java.util.regex.Pattern;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

/**
 * Default {@link EmbeddingPort}: a deterministic hashed bag-of-words vector, not a no-op.
 *
 * <p>Real embeddings capture meaning; this captures only shared vocabulary. That is a genuine
 * difference, not a detail — two chunks about the same topic in different words will not score as
 * similar here the way a real model would place them. What this mock preserves, deliberately, is
 * enough to prove {@link KnowledgeBaseService}'s retrieval and ranking logic actually works:
 * queries sharing more words with a chunk score higher than ones that do not, the same property a
 * real embedding also has, just derived a cheaper way. Retrieval quality itself is not something a
 * mock can stand in for and was never the point of testing against one.
 */
@Component
@ConditionalOnProperty(name = "agent.knowledge-base.embedding-provider", havingValue = "mock", matchIfMissing = true)
public class MockEmbeddingProvider implements EmbeddingPort {

    private static final int DIMENSIONS = 64;
    private static final Pattern WORD = Pattern.compile("[a-z0-9]+");

    @Override
    public double[] embed(String text) {
        double[] vector = new double[DIMENSIONS];
        if (text == null || text.isBlank()) {
            return vector;
        }

        var matcher = WORD.matcher(text.toLowerCase(Locale.ROOT));
        while (matcher.find()) {
            int bucket = Math.floorMod(matcher.group().hashCode(), DIMENSIONS);
            vector[bucket] += 1.0;
        }

        double norm = Math.sqrt(java.util.Arrays.stream(vector).map(v -> v * v).sum());
        if (norm > 0) {
            for (int i = 0; i < vector.length; i++) {
                vector[i] /= norm;
            }
        }
        return vector;
    }

    @Override
    public int dimensions() {
        return DIMENSIONS;
    }
}

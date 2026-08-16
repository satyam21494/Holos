package com.holos.knowledgebase;

import org.springframework.boot.context.properties.ConfigurationProperties;

/** Tuning for {@link TextChunker}. A starting point, not a permanent design decision — see its javadoc. */
@ConfigurationProperties(prefix = "agent.knowledge-base.chunking")
public class ChunkingProperties {

    private int maxChunkChars = 1000;
    private int overlapChars = 100;

    public int getMaxChunkChars() {
        return maxChunkChars;
    }

    public void setMaxChunkChars(int maxChunkChars) {
        this.maxChunkChars = maxChunkChars;
    }

    public int getOverlapChars() {
        return overlapChars;
    }

    public void setOverlapChars(int overlapChars) {
        this.overlapChars = overlapChars;
    }
}

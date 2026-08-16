package com.holos.knowledgebase;

/**
 * Turns text into a vector for similarity search. Real adapters (Sarvam, self-hosted BGE-M3) are
 * later, separate work — see docs/technology-stack.md §8; this is the seam they attach to.
 */
public interface EmbeddingPort {

    double[] embed(String text);

    int dimensions();
}

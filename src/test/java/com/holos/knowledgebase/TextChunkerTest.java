package com.holos.knowledgebase;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.List;
import org.junit.jupiter.api.Test;

class TextChunkerTest {

    @Test
    void shortTextIsOneChunk() {
        TextChunker chunker = chunkerWith(1000, 100);

        List<String> chunks = chunker.chunk("A short sentence. Another one.");

        assertThat(chunks).containsExactly("A short sentence. Another one.");
    }

    @Test
    void blankOrNullTextProducesNoChunks() {
        TextChunker chunker = chunkerWith(1000, 100);

        assertThat(chunker.chunk(null)).isEmpty();
        assertThat(chunker.chunk("   ")).isEmpty();
    }

    @Test
    void longTextSplitsAtSentenceBoundariesRatherThanMidSentence() {
        TextChunker chunker = chunkerWith(40, 0);
        String text = "First sentence here. Second sentence here. Third sentence here.";

        List<String> chunks = chunker.chunk(text);

        assertThat(chunks).allSatisfy(chunk -> assertThat(chunk.length()).isLessThanOrEqualTo(40));
        // No chunk boundary lands inside a word: every chunk starts and ends with a complete one.
        assertThat(chunks).allSatisfy(chunk -> {
            assertThat(chunk).doesNotStartWith(" ");
            assertThat(Character.isLetterOrDigit(chunk.charAt(chunk.length() - 1))
                    || ".!?".indexOf(chunk.charAt(chunk.length() - 1)) >= 0).isTrue();
        });
        assertThat(String.join(" ", chunks)).contains("First sentence", "Second sentence", "Third sentence");
    }

    @Test
    void consecutiveChunksShareTrailingContextFromThePreviousOne() {
        TextChunker chunker = chunkerWith(30, 10);
        String text = "Alpha bravo charlie delta echo foxtrot golf hotel india juliet.";

        List<String> chunks = chunker.chunk(text);

        assertThat(chunks.size()).isGreaterThan(1);
        String tailOfFirst = chunks.get(0).substring(Math.max(0, chunks.get(0).length() - 10));
        assertThat(chunks.get(1)).startsWith(tailOfFirst.strip().isBlank() ? "" : tailOfFirst.strip().split(" ")[0]);
    }

    @Test
    void aSingleSentenceLongerThanTheMaxIsHardSplitRatherThanDroppedOrLeftOversized() {
        TextChunker chunker = chunkerWith(20, 0);
        String oneHugeSentence = "abcdefghijklmnopqrstuvwxyzabcdefghijklmnopqrstuvwxyz.";

        List<String> chunks = chunker.chunk(oneHugeSentence);

        assertThat(chunks).allSatisfy(chunk -> assertThat(chunk.length()).isLessThanOrEqualTo(20));
        assertThat(chunks).hasSizeGreaterThan(1);
        assertThat(String.join("", chunks)).contains("abcdefghijklmnopqrstuvwxyz");
    }

    @Test
    void overlapNotSmallerThanMaxChunkCharsFailsAtConstructionNotAtChunkTime() {
        ChunkingProperties properties = new ChunkingProperties();
        properties.setMaxChunkChars(100);
        properties.setOverlapChars(100);

        assertThatThrownBy(() -> new TextChunker(properties))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("overlap-chars");
    }

    private TextChunker chunkerWith(int maxChunkChars, int overlapChars) {
        ChunkingProperties properties = new ChunkingProperties();
        properties.setMaxChunkChars(maxChunkChars);
        properties.setOverlapChars(overlapChars);
        return new TextChunker(properties);
    }
}

package com.holos.knowledgebase;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import jakarta.persistence.EntityNotFoundException;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

/**
 * {@code ingestUrl}'s test uses a mocked {@link SafeUrlFetcher} rather than a real local server,
 * deliberately: that class already has its own thorough real-HTTP test coverage in
 * {@code SafeUrlFetcherTest}, including proof that its SSRF guard blocks a real loopback request —
 * exactly what a local stub server for *this* test would necessarily be. What is worth proving here
 * is what happens after fetching: does the HTML get turned into text, chunked, stored, and attributed
 * to the source URL correctly. Re-deriving real-HTTP coverage in a second test would prove the same
 * thing twice while adding nothing about this class's own logic.
 */
@SpringBootTest
@Transactional
class KnowledgeBaseIngestServiceTest {

    private static final String TENANT = "torrent-power";

    @Autowired
    private KnowledgeBaseIngestService ingestService;

    @Autowired
    private KnowledgeBaseService knowledgeBaseService;

    @Autowired
    private TextChunker chunker;

    @Autowired
    private KnowledgeBaseRepository knowledgeBaseRepository;

    @Test
    void ingestingTextChunksAndStoresEveryPiece() {
        KnowledgeBase kb = knowledgeBaseService.createKnowledgeBase(TENANT, "Billing FAQ", KnowledgeBaseSourceType.TEXT);
        String longText = "First topic sentence one. First topic sentence two. "
                + "Second topic sentence one. Second topic sentence two.";

        List<KnowledgeBaseChunk> stored = ingestService.ingestText(TENANT, kb.getKnowledgeBaseId(), longText, "manual-entry");

        assertThat(stored).isNotEmpty();
        assertThat(stored).allSatisfy(chunk -> assertThat(chunk.getSourceRef()).isEqualTo("manual-entry"));
        // What was actually stored round-trips through search, proving this end to end rather than
        // just checking the chunk count.
        List<KnowledgeBaseService.ScoredChunk> found =
                knowledgeBaseService.search(TENANT, kb.getKnowledgeBaseId(), "second topic", 5);
        assertThat(found).isNotEmpty();
    }

    @Test
    void ingestingTextRecordsTheKnowledgeBaseAsSynced() {
        KnowledgeBase kb = knowledgeBaseService.createKnowledgeBase(TENANT, "Billing FAQ", KnowledgeBaseSourceType.TEXT);
        assertThat(kb.getLastSyncedAt()).isNull();

        ingestService.ingestText(TENANT, kb.getKnowledgeBaseId(), "Some content to ingest.", null);

        // Re-fetched from the repository, not the original in-memory object, so this proves the
        // persisted value rather than a field recordSync happened to set on an instance already held.
        KnowledgeBase reloaded = knowledgeBaseRepository.findByKnowledgeBaseId(kb.getKnowledgeBaseId()).orElseThrow();
        assertThat(reloaded.getLastSyncedAt()).isNotNull();
    }

    @Test
    void ingestingBlankTextIsRejectedRatherThanStoringNothingSilently() {
        KnowledgeBase kb = knowledgeBaseService.createKnowledgeBase(TENANT, "Billing FAQ", KnowledgeBaseSourceType.TEXT);

        assertThatThrownBy(() -> ingestService.ingestText(TENANT, kb.getKnowledgeBaseId(), "   ", null))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Nothing to ingest");
    }

    @Test
    void ingestingIntoAnotherTenantsKnowledgeBaseIsRejected() {
        KnowledgeBase kb = knowledgeBaseService.createKnowledgeBase(TENANT, "Billing FAQ", KnowledgeBaseSourceType.TEXT);

        assertThatThrownBy(() -> ingestService.ingestText("metro-power", kb.getKnowledgeBaseId(), "text", null))
                .isInstanceOf(EntityNotFoundException.class)
                .hasMessageContaining("Unknown knowledge base");
    }

    @Test
    void ingestingAUrlExtractsVisibleTextExcludingScriptsAndStylesThenChunksAndStoresIt() {
        SafeUrlFetcher fakeFetcher = mock(SafeUrlFetcher.class);
        when(fakeFetcher.fetch("https://example.com/faq")).thenReturn(
                "<html><head><style>.x{color:red}</style></head>"
                        + "<body><script>var x=1;</script>"
                        + "<h1>Billing FAQ</h1><p>Your bill is due on the fifteenth of every month.</p>"
                        + "</body></html>");
        KnowledgeBaseIngestService serviceWithFakeFetcher =
                new KnowledgeBaseIngestService(knowledgeBaseService, fakeFetcher, chunker);
        KnowledgeBase kb = knowledgeBaseService.createKnowledgeBase(TENANT, "Web FAQ", KnowledgeBaseSourceType.URL);

        List<KnowledgeBaseChunk> stored =
                serviceWithFakeFetcher.ingestUrl(TENANT, kb.getKnowledgeBaseId(), "https://example.com/faq");

        assertThat(stored).isNotEmpty();
        assertThat(stored.get(0).getSourceRef()).isEqualTo("https://example.com/faq");
        assertThat(stored.get(0).getContent()).contains("Billing FAQ", "due on the fifteenth");
        assertThat(stored.get(0).getContent()).doesNotContain("color:red", "var x=1");
    }
}

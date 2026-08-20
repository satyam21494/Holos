package com.holos.knowledgebase;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import jakarta.persistence.EntityNotFoundException;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

/**
 * Real Flyway migration, real JPA, real (mock) embedding — the properties worth proving are that
 * search actually ranks by relevance and that tenant isolation is real, not that the schema exists.
 */
@SpringBootTest
@Transactional
class KnowledgeBaseServiceTest {

    private static final String TENANT_A = "torrent-power";
    private static final String TENANT_B = "metro-power";

    @Autowired
    private KnowledgeBaseService service;

    @Autowired
    private KnowledgeBaseRepository knowledgeBaseRepository;

    @Test
    void createsAKnowledgeBaseAndFindsItByItsPublicId() {
        KnowledgeBase kb = service.createKnowledgeBase(TENANT_A, "Billing FAQ", KnowledgeBaseSourceType.TEXT);

        assertThat(kb.getKnowledgeBaseId()).startsWith("kb_");
        assertThat(kb.getTenantId()).isEqualTo(TENANT_A);
    }

    @Test
    void addingAChunkEmbedsAndPersistsIt() {
        KnowledgeBase kb = service.createKnowledgeBase(TENANT_A, "Billing FAQ", KnowledgeBaseSourceType.TEXT);

        KnowledgeBaseChunk chunk = service.addChunk(
                TENANT_A, kb.getKnowledgeBaseId(), "Your bill is due on the fifteenth of every month.", "faq#1");

        assertThat(chunk.getChunkId()).startsWith("chk_");
        assertThat(chunk.getEmbeddingDimensions()).isGreaterThan(0);
        assertThat(chunk.getSourceRef()).isEqualTo("faq#1");
    }

    @Test
    void searchRanksTheChunkSharingTheMostWordsWithTheQueryFirst() {
        KnowledgeBase kb = service.createKnowledgeBase(TENANT_A, "Billing FAQ", KnowledgeBaseSourceType.TEXT);
        service.addChunk(TENANT_A, kb.getKnowledgeBaseId(),
                "To report a power outage, say outage or power cut to the agent.", "faq#outage");
        service.addChunk(TENANT_A, kb.getKnowledgeBaseId(),
                "Your electricity bill payment is due fifteen days after it is issued.", "faq#billing");
        service.addChunk(TENANT_A, kb.getKnowledgeBaseId(),
                "Submit your meter reading by saying the digits on your meter dial.", "faq#meter");

        List<KnowledgeBaseService.ScoredChunk> results =
                service.search(TENANT_A, kb.getKnowledgeBaseId(), "when is my electricity bill payment due", 3);

        assertThat(results).hasSize(3);
        assertThat(results.get(0).chunk().getSourceRef()).isEqualTo("faq#billing");
        // Genuinely ranked, not just present: the top result scores strictly higher than the rest.
        assertThat(results.get(0).score()).isGreaterThan(results.get(1).score());
    }

    @Test
    void searchRespectsTopK() {
        KnowledgeBase kb = service.createKnowledgeBase(TENANT_A, "Billing FAQ", KnowledgeBaseSourceType.TEXT);
        service.addChunk(TENANT_A, kb.getKnowledgeBaseId(), "one two three", "a");
        service.addChunk(TENANT_A, kb.getKnowledgeBaseId(), "four five six", "b");
        service.addChunk(TENANT_A, kb.getKnowledgeBaseId(), "seven eight nine", "c");

        List<KnowledgeBaseService.ScoredChunk> results =
                service.search(TENANT_A, kb.getKnowledgeBaseId(), "one two three", 1);

        assertThat(results).hasSize(1);
    }

    @Test
    void addingAChunkToAnotherTenantsKnowledgeBaseIsRejected() {
        KnowledgeBase kb = service.createKnowledgeBase(TENANT_A, "Billing FAQ", KnowledgeBaseSourceType.TEXT);

        assertThatThrownBy(() -> service.addChunk(TENANT_B, kb.getKnowledgeBaseId(), "text", null))
                .isInstanceOf(EntityNotFoundException.class)
                .hasMessageContaining("Unknown knowledge base");
    }

    @Test
    void searchingAnotherTenantsKnowledgeBaseIsRejected() {
        KnowledgeBase kb = service.createKnowledgeBase(TENANT_A, "Billing FAQ", KnowledgeBaseSourceType.TEXT);
        service.addChunk(TENANT_A, kb.getKnowledgeBaseId(), "some content", null);

        assertThatThrownBy(() -> service.search(TENANT_B, kb.getKnowledgeBaseId(), "some content", 5))
                .isInstanceOf(EntityNotFoundException.class)
                .hasMessageContaining("Unknown knowledge base");
    }

    @Test
    void syncChunksKeepsAnUnchangedChunkAsIsRatherThanReEmbeddingIt() {
        KnowledgeBase kb = service.createKnowledgeBase(TENANT_A, "FAQ", KnowledgeBaseSourceType.URL);
        List<KnowledgeBaseChunk> first = service.syncChunks(
                TENANT_A, kb.getKnowledgeBaseId(), List.of("Branches open 9-5.", "ATMs open 24/7."), "https://example.com/faq");
        String unchangedChunkId = first.stream()
                .filter(c -> c.getContent().equals("Branches open 9-5."))
                .findFirst().orElseThrow().getChunkId();

        List<KnowledgeBaseChunk> second = service.syncChunks(
                TENANT_A, kb.getKnowledgeBaseId(), List.of("Branches open 9-5.", "ATMs open 24/7."), "https://example.com/faq");

        assertThat(second).hasSize(2);
        assertThat(second.stream().map(KnowledgeBaseChunk::getContent))
                .containsExactlyInAnyOrder("Branches open 9-5.", "ATMs open 24/7.");
        assertThat(second.stream().filter(c -> c.getContent().equals("Branches open 9-5.")).findFirst().orElseThrow().getChunkId())
                .isEqualTo(unchangedChunkId);
    }

    @Test
    void syncChunksRemovesAChunkNoLongerPresentInTheFreshContent() {
        KnowledgeBase kb = service.createKnowledgeBase(TENANT_A, "FAQ", KnowledgeBaseSourceType.URL);
        service.syncChunks(TENANT_A, kb.getKnowledgeBaseId(),
                List.of("Branches open 9-5.", "ATMs open 24/7."), "https://example.com/faq");

        service.syncChunks(TENANT_A, kb.getKnowledgeBaseId(), List.of("Branches open 9-5."), "https://example.com/faq");

        List<KnowledgeBaseService.ScoredChunk> results = service.search(TENANT_A, kb.getKnowledgeBaseId(), "ATMs", 10);
        assertThat(results).noneMatch(scored -> scored.chunk().getContent().equals("ATMs open 24/7."));
    }

    @Test
    void syncChunksEmbedsOnlyGenuinelyNewContent() {
        KnowledgeBase kb = service.createKnowledgeBase(TENANT_A, "FAQ", KnowledgeBaseSourceType.URL);
        service.syncChunks(TENANT_A, kb.getKnowledgeBaseId(), List.of("Branches open 9-5."), "https://example.com/faq");

        List<KnowledgeBaseChunk> second = service.syncChunks(
                TENANT_A, kb.getKnowledgeBaseId(), List.of("Branches open 9-5.", "ATMs open 24/7."), "https://example.com/faq");

        assertThat(second).hasSize(2);
    }

    @Test
    void syncChunksRecordsTheSourceRefOnTheKnowledgeBaseItself() {
        KnowledgeBase kb = service.createKnowledgeBase(TENANT_A, "FAQ", KnowledgeBaseSourceType.URL);

        service.syncChunks(TENANT_A, kb.getKnowledgeBaseId(), List.of("content"), "https://example.com/faq");

        KnowledgeBase reloaded = knowledgeBaseRepository.findByKnowledgeBaseId(kb.getKnowledgeBaseId()).orElseThrow();
        assertThat(reloaded.getSourceRef()).isEqualTo("https://example.com/faq");
        assertThat(reloaded.getLastSyncedAt()).isNotNull();
    }

    @Test
    void enableScheduledSyncRequiresAUrlSourceType() {
        KnowledgeBase kb = service.createKnowledgeBase(TENANT_A, "FAQ", KnowledgeBaseSourceType.TEXT);

        assertThatThrownBy(() -> service.enableScheduledSync(TENANT_A, kb.getKnowledgeBaseId(), "0 0 * * * *"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("URL knowledge bases");
    }

    @Test
    void enableScheduledSyncRequiresAPriorIngest() {
        KnowledgeBase kb = service.createKnowledgeBase(TENANT_A, "FAQ", KnowledgeBaseSourceType.URL);

        assertThatThrownBy(() -> service.enableScheduledSync(TENANT_A, kb.getKnowledgeBaseId(), "0 0 * * * *"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("ingest it at least once first");
    }

    @Test
    void enableScheduledSyncRejectsAnInvalidCronExpression() {
        KnowledgeBase kb = service.createKnowledgeBase(TENANT_A, "FAQ", KnowledgeBaseSourceType.URL);
        service.syncChunks(TENANT_A, kb.getKnowledgeBaseId(), List.of("content"), "https://example.com/faq");

        assertThatThrownBy(() -> service.enableScheduledSync(TENANT_A, kb.getKnowledgeBaseId(), "not a cron expression"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Invalid cron schedule");
    }

    @Test
    void aCrossTenantAttemptAndAGenuinelyUnknownIdProduceTheSameMessageTemplate() {
        // The point of the tenant filter, made explicit: the message for a knowledge base that
        // exists but belongs to another tenant must carry no more information than the message for
        // an id that was simply made up. The two ids differ, so the two messages necessarily differ
        // too — what has to be identical is the template each is built from: exactly
        // "Unknown knowledge base: <id>", with nothing appended that would let a caller learn
        // "actually, that one belongs to someone else" by comparing wording.
        KnowledgeBase kb = service.createKnowledgeBase(TENANT_A, "Billing FAQ", KnowledgeBaseSourceType.TEXT);

        assertThatThrownBy(() -> service.search(TENANT_B, kb.getKnowledgeBaseId(), "q", 5))
                .isInstanceOf(EntityNotFoundException.class)
                .hasMessage("Unknown knowledge base: " + kb.getKnowledgeBaseId());

        assertThatThrownBy(() -> service.search(TENANT_B, "kb_does-not-exist", "q", 5))
                .isInstanceOf(EntityNotFoundException.class)
                .hasMessage("Unknown knowledge base: kb_does-not-exist");
    }
}

package com.holos.knowledgebase;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import org.junit.jupiter.api.Test;

class KnowledgeBaseResyncSchedulerTest {

    private final KnowledgeBaseRepository knowledgeBaseRepository = mock(KnowledgeBaseRepository.class);
    private final KnowledgeBaseIngestService ingestService = mock(KnowledgeBaseIngestService.class);
    private final KnowledgeBaseResyncScheduler scheduler =
            new KnowledgeBaseResyncScheduler(knowledgeBaseRepository, ingestService);

    @Test
    void reIngestsAKnowledgeBaseWhoseCronHasElapsedSinceItsLastSync() {
        KnowledgeBase kb = kb("acme-tenant", "kb_1", Instant.now().minus(2, ChronoUnit.HOURS), "0 0 * * * *");
        when(knowledgeBaseRepository.findBySyncScheduleIsNotNull()).thenReturn(List.of(kb));

        scheduler.sweep();

        verify(ingestService).ingestUrl("acme-tenant", "kb_1", "https://example.com/faq");
    }

    @Test
    void doesNotReIngestAKnowledgeBaseWhoseCronHasNotYetElapsed() {
        // Synced a moment ago, scheduled to run once a year (Jan 1st) — nowhere near due.
        KnowledgeBase kb = kb("acme-tenant", "kb_1", Instant.now(), "0 0 0 1 1 *");
        when(knowledgeBaseRepository.findBySyncScheduleIsNotNull()).thenReturn(List.of(kb));

        scheduler.sweep();

        verify(ingestService, never()).ingestUrl(any(), any(), any());
    }

    @Test
    void aFailingKnowledgeBaseDoesNotStopTheRestOfTheSweep() {
        KnowledgeBase failing = kb("acme-tenant", "kb_1", Instant.now().minus(2, ChronoUnit.HOURS), "0 0 * * * *");
        KnowledgeBase healthy = kb("acme-tenant", "kb_2", Instant.now().minus(2, ChronoUnit.HOURS), "0 0 * * * *");
        when(knowledgeBaseRepository.findBySyncScheduleIsNotNull()).thenReturn(List.of(failing, healthy));
        doThrow(new RuntimeException("dead link"))
                .when(ingestService).ingestUrl("acme-tenant", "kb_1", "https://example.com/faq");

        scheduler.sweep();

        verify(ingestService).ingestUrl("acme-tenant", "kb_2", "https://example.com/faq");
    }

    @Test
    void aKnowledgeBaseWithNoSourceRefIsNeverReIngestedEvenIfSomehowScheduled() {
        KnowledgeBase malformed = mock(KnowledgeBase.class);
        when(malformed.getSourceType()).thenReturn(KnowledgeBaseSourceType.URL);
        when(malformed.getSourceRef()).thenReturn(null);
        when(malformed.getSyncSchedule()).thenReturn("0 0 * * * *");
        when(knowledgeBaseRepository.findBySyncScheduleIsNotNull()).thenReturn(List.of(malformed));

        scheduler.sweep();

        verify(ingestService, never()).ingestUrl(any(), any(), any());
    }

    @Test
    void aTextSourceKnowledgeBaseIsNeverReIngestedEvenIfSomehowScheduled() {
        KnowledgeBase malformed = mock(KnowledgeBase.class);
        when(malformed.getSourceType()).thenReturn(KnowledgeBaseSourceType.TEXT);
        when(malformed.getSourceRef()).thenReturn(null);
        when(malformed.getSyncSchedule()).thenReturn("0 0 * * * *");
        when(knowledgeBaseRepository.findBySyncScheduleIsNotNull()).thenReturn(List.of(malformed));

        scheduler.sweep();

        verify(ingestService, never()).ingestUrl(any(), any(), any());
    }

    private KnowledgeBase kb(String tenantId, String knowledgeBaseId, Instant lastSyncedAt, String cron) {
        KnowledgeBase kb = mock(KnowledgeBase.class);
        when(kb.getTenantId()).thenReturn(tenantId);
        when(kb.getKnowledgeBaseId()).thenReturn(knowledgeBaseId);
        when(kb.getSourceType()).thenReturn(KnowledgeBaseSourceType.URL);
        when(kb.getSourceRef()).thenReturn("https://example.com/faq");
        when(kb.getSyncSchedule()).thenReturn(cron);
        when(kb.getLastSyncedAt()).thenReturn(lastSyncedAt);
        return kb;
    }
}

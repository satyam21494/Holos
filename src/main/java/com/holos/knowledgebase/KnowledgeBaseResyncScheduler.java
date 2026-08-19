package com.holos.knowledgebase;

import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.scheduling.support.CronExpression;
import org.springframework.stereotype.Component;

/**
 * Periodically re-ingests every {@link KnowledgeBaseSourceType#URL} knowledge base that has opted
 * into a schedule via {@link KnowledgeBaseService#enableScheduledSync} — the "scheduled re-sync"
 * half of {@code docs/holos-rebuild-plan.md}'s Stage 3 gap; {@link KnowledgeBaseService#syncChunks}
 * is the "diffing" half (don't re-embed unchanged chunks), reused here unchanged: a scheduled
 * re-sync is just {@link KnowledgeBaseIngestService#ingestUrl} called again, not a separate code
 * path.
 *
 * <p>Disabled by default — the same reasoning as {@code CampaignDispatcher}: this re-fetches a
 * real, tenant-supplied URL and calls a real (if configured) embedding-provider API for every new
 * chunk it finds, a cost- and traffic-incurring action against a live external source, not
 * something that should run automatically without an operator opting in.
 *
 * <p>One sweep interval for the whole process, not a per-knowledge-base scheduled task: a fixed
 * sweep (default 15 minutes) checks every scheduled knowledge base's own cron against its last sync
 * time using {@link CronExpression}, the same class Spring's own {@code @Scheduled(cron=...)}
 * parses with — one dynamically-registered {@code TaskScheduler} trigger per knowledge base would
 * let each fire at its exact configured minute, but a periodic sweep is materially simpler and, for
 * a knowledge-base re-sync (not a latency-sensitive operation), the sweep-interval-sized slop this
 * trades for that simplicity is a real, acceptable, named limitation.
 */
@Component
@ConditionalOnProperty(prefix = "agent.knowledge-base.resync", name = "enabled", havingValue = "true")
@EnableConfigurationProperties(KnowledgeBaseResyncProperties.class)
public class KnowledgeBaseResyncScheduler {

    private static final Logger log = LoggerFactory.getLogger(KnowledgeBaseResyncScheduler.class);

    private final KnowledgeBaseRepository knowledgeBaseRepository;
    private final KnowledgeBaseIngestService ingestService;

    public KnowledgeBaseResyncScheduler(
            KnowledgeBaseRepository knowledgeBaseRepository, KnowledgeBaseIngestService ingestService
    ) {
        this.knowledgeBaseRepository = knowledgeBaseRepository;
        this.ingestService = ingestService;
    }

    @Scheduled(fixedDelayString = "${agent.knowledge-base.resync.sweep-interval:PT15M}")
    public void sweep() {
        Instant now = Instant.now();
        List<KnowledgeBase> scheduled = knowledgeBaseRepository.findBySyncScheduleIsNotNull();
        for (KnowledgeBase knowledgeBase : scheduled) {
            if (!isDue(knowledgeBase, now)) {
                continue;
            }
            resync(knowledgeBase);
        }
    }

    private boolean isDue(KnowledgeBase knowledgeBase, Instant now) {
        if (knowledgeBase.getSourceType() != KnowledgeBaseSourceType.URL || knowledgeBase.getSourceRef() == null) {
            // enableScheduledSync itself refuses this combination, but a row could in principle
            // have been left in this state some other way (a direct DB edit, a future migration) --
            // the sweep must not act on a knowledge base it cannot actually re-ingest.
            return false;
        }
        Instant last = knowledgeBase.getLastSyncedAt() != null ? knowledgeBase.getLastSyncedAt() : knowledgeBase.getCreatedAt();
        CronExpression cron = CronExpression.parse(knowledgeBase.getSyncSchedule());
        LocalDateTime next = cron.next(LocalDateTime.ofInstant(last, ZoneOffset.UTC));
        return next != null && !next.isAfter(LocalDateTime.ofInstant(now, ZoneOffset.UTC));
    }

    private void resync(KnowledgeBase knowledgeBase) {
        try {
            ingestService.ingestUrl(knowledgeBase.getTenantId(), knowledgeBase.getKnowledgeBaseId(), knowledgeBase.getSourceRef());
        } catch (RuntimeException exception) {
            // One knowledge base's source going unreachable (a dead link, a provider outage) must
            // not stop the sweep from re-syncing every other scheduled knowledge base.
            log.warn(
                    "Scheduled re-sync failed for knowledge base {} (tenant {})",
                    knowledgeBase.getKnowledgeBaseId(), knowledgeBase.getTenantId(), exception);
        }
    }
}

package com.holos.knowledgebase;

import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;

/** Tuning for {@link KnowledgeBaseResyncScheduler}. */
@ConfigurationProperties(prefix = "agent.knowledge-base.resync")
public class KnowledgeBaseResyncProperties {

    private boolean enabled = false;
    /** How often the sweep itself runs -- not the per-knowledge-base schedule, which is each
     * knowledge base's own {@code sync_schedule} cron. A sweep interval finer than any real cron a
     * tenant would configure (hourly at the coarsest end) so a due knowledge base is never kept
     * waiting past its own schedule by more than this. */
    private Duration sweepInterval = Duration.ofMinutes(15);

    public boolean isEnabled() {
        return enabled;
    }

    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }

    public Duration getSweepInterval() {
        return sweepInterval;
    }

    public void setSweepInterval(Duration sweepInterval) {
        this.sweepInterval = sweepInterval;
    }
}

package com.holos.campaign;

import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "agent.campaign-dispatcher")
public class CampaignDispatcherProperties {

    private boolean enabled = false;
    private Duration fixedDelay = Duration.ofSeconds(10);
    private int claimBatchSize = 20;
    private int convertedMinDurationSeconds = 30;

    public boolean isEnabled() {
        return enabled;
    }

    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }

    public Duration getFixedDelay() {
        return fixedDelay;
    }

    public void setFixedDelay(Duration fixedDelay) {
        this.fixedDelay = fixedDelay;
    }

    public int getClaimBatchSize() {
        return claimBatchSize;
    }

    public void setClaimBatchSize(int claimBatchSize) {
        this.claimBatchSize = claimBatchSize;
    }

    public int getConvertedMinDurationSeconds() {
        return convertedMinDurationSeconds;
    }

    public void setConvertedMinDurationSeconds(int convertedMinDurationSeconds) {
        this.convertedMinDurationSeconds = convertedMinDurationSeconds;
    }
}

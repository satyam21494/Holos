package com.holos.postcall;

import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;

/** Tuning for {@link PostCallAnalysisDeliveryRelay}. Mirrors {@code OutboxRelayProperties}'s shape. */
@ConfigurationProperties(prefix = "agent.post-call.delivery")
public class PostCallAnalysisDeliveryProperties {

    private boolean enabled = false;
    private int batchSize = 25;
    private Duration fixedDelay = Duration.ofSeconds(5);
    private Duration deliveryTimeout = Duration.ofSeconds(5);
    private int maxAttempts = 5;

    public boolean isEnabled() {
        return enabled;
    }

    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }

    public int getBatchSize() {
        return batchSize;
    }

    public void setBatchSize(int batchSize) {
        this.batchSize = batchSize;
    }

    public Duration getFixedDelay() {
        return fixedDelay;
    }

    public void setFixedDelay(Duration fixedDelay) {
        this.fixedDelay = fixedDelay;
    }

    public Duration getDeliveryTimeout() {
        return deliveryTimeout;
    }

    public void setDeliveryTimeout(Duration deliveryTimeout) {
        this.deliveryTimeout = deliveryTimeout;
    }

    public int getMaxAttempts() {
        return maxAttempts;
    }

    public void setMaxAttempts(int maxAttempts) {
        this.maxAttempts = maxAttempts;
    }
}

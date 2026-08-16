package com.holos.postcall.extraction;

import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;

/** Tuning for {@link PostCallExtractionGateway}. A starting point, not a permanent design decision. */
@ConfigurationProperties(prefix = "agent.post-call.extraction")
public class PostCallExtractionProperties {

    private String provider = "disabled";
    private Duration timeout = Duration.ofSeconds(8);
    private int maxTranscriptCharacters = 12_000;

    public String getProvider() {
        return provider;
    }

    public void setProvider(String provider) {
        this.provider = provider;
    }

    public Duration getTimeout() {
        return timeout;
    }

    public void setTimeout(Duration timeout) {
        this.timeout = timeout;
    }

    public int getMaxTranscriptCharacters() {
        return maxTranscriptCharacters;
    }

    public void setMaxTranscriptCharacters(int maxTranscriptCharacters) {
        this.maxTranscriptCharacters = maxTranscriptCharacters;
    }
}

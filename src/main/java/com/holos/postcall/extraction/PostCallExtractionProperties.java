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

    private Openai openai = new Openai();

    public Openai getOpenai() {
        return openai;
    }

    public void setOpenai(Openai openai) {
        this.openai = openai;
    }

    /** Config specific to {@link OpenAiPostCallExtractionPort}, mirroring {@code AgentProperties.Realtime}'s shape. */
    public static class Openai {

        private String apiKey = "";
        private String model = "gpt-4o-mini";
        private String url = "https://api.openai.com/v1/chat/completions";

        public String getApiKey() {
            return apiKey;
        }

        public void setApiKey(String apiKey) {
            this.apiKey = apiKey;
        }

        public String getModel() {
            return model;
        }

        public void setModel(String model) {
            this.model = model;
        }

        public String getUrl() {
            return url;
        }

        public void setUrl(String url) {
            this.url = url;
        }
    }
}

package com.holos.qa.scoring;

import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;

/** Tuning for {@link QaScoringGateway}. A starting point, not a permanent design decision. */
@ConfigurationProperties(prefix = "agent.qa.scoring")
public class QaScoringProperties {

    private String provider = "disabled";
    private Duration timeout = Duration.ofSeconds(8);
    private int maxTranscriptCharacters = 12_000;
    private Openai openai = new Openai();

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

    public Openai getOpenai() {
        return openai;
    }

    public void setOpenai(Openai openai) {
        this.openai = openai;
    }

    /** Config specific to a future OpenAI-backed {@link QaScoringPort}, mirroring the extraction gateway's shape. */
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

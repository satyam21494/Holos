package com.holos.conductor;

import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;

/** Tuning for {@link ConductorService}. Mirrors {@code PostCallExtractionProperties}'s shape.
 * {@code timeout} defaults longer than post-call extraction's 8s: drafting a full agent prompt is a
 * bigger generation than extracting a handful of fields, and a signup-flow caller is actively
 * waiting on this one rather than it running in the background. */
@ConfigurationProperties(prefix = "agent.conductor.draft")
public class ConductorProperties {

    private String provider = "disabled";
    private Duration timeout = Duration.ofSeconds(20);
    private int maxWebsiteCharacters = 6_000;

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

    public int getMaxWebsiteCharacters() {
        return maxWebsiteCharacters;
    }

    public void setMaxWebsiteCharacters(int maxWebsiteCharacters) {
        this.maxWebsiteCharacters = maxWebsiteCharacters;
    }

    private Openai openai = new Openai();

    public Openai getOpenai() {
        return openai;
    }

    public void setOpenai(Openai openai) {
        this.openai = openai;
    }

    /** Config specific to {@link OpenAiAgentDraftPort}, mirroring {@code PostCallExtractionProperties.Openai}'s shape. */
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

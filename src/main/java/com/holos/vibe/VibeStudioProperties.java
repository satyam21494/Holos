package com.holos.vibe;

import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Provider settings for Vibe Agent Studio. The local deterministic provider is the safe default:
 * it composes only registered workflows and requires no external credentials. OpenAI is opt-in.
 */
@ConfigurationProperties(prefix = "agent.vibe-studio")
public class VibeStudioProperties {

    private String provider = "deterministic";
    private int maxObjectiveCharacters = 4000;
    private int maxContextCharacters = 4000;
    private Duration timeout = Duration.ofSeconds(20);
    private OpenAi openai = new OpenAi();

    public String getProvider() {
        return provider;
    }

    public void setProvider(String provider) {
        this.provider = provider;
    }

    public int getMaxObjectiveCharacters() {
        return maxObjectiveCharacters;
    }

    public void setMaxObjectiveCharacters(int maxObjectiveCharacters) {
        this.maxObjectiveCharacters = maxObjectiveCharacters;
    }

    public int getMaxContextCharacters() {
        return maxContextCharacters;
    }

    public void setMaxContextCharacters(int maxContextCharacters) {
        this.maxContextCharacters = maxContextCharacters;
    }

    public Duration getTimeout() {
        return timeout;
    }

    public void setTimeout(Duration timeout) {
        this.timeout = timeout;
    }

    public OpenAi getOpenai() {
        return openai;
    }

    public void setOpenai(OpenAi openai) {
        this.openai = openai;
    }

    public static class OpenAi {
        private String apiKey;
        private String model = "gpt-4.1-mini";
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

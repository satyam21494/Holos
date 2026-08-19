package com.holos.knowledgebase;

import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;

/** Tuning for {@link KnowledgeBaseFallbackGateway} and {@link OpenAiKnowledgeBaseAnswerPort}.
 * Mirrors {@code PostCallExtractionProperties}'s shape. */
@ConfigurationProperties(prefix = "agent.knowledge-base.answer")
public class KnowledgeBaseAnswerProperties {

    private String provider = "disabled";
    private Duration timeout = Duration.ofSeconds(6);
    private int maxQuestionCharacters = 400;
    /** How many top-scoring chunks (across every knowledge base the tenant has) are sent as
     * context. */
    private int topK = 4;
    /** A retrieved chunk scoring below this cosine similarity is treated as "not actually
     * relevant" and excluded — an unvalidated heuristic default, not a value tuned against real
     * retrieval quality (no real embedding provider has been run against real tenant content in
     * this environment to tune it against). */
    private double minimumSimilarity = 0.5;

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

    public int getMaxQuestionCharacters() {
        return maxQuestionCharacters;
    }

    public void setMaxQuestionCharacters(int maxQuestionCharacters) {
        this.maxQuestionCharacters = maxQuestionCharacters;
    }

    public int getTopK() {
        return topK;
    }

    public void setTopK(int topK) {
        this.topK = topK;
    }

    public double getMinimumSimilarity() {
        return minimumSimilarity;
    }

    public void setMinimumSimilarity(double minimumSimilarity) {
        this.minimumSimilarity = minimumSimilarity;
    }

    private Openai openai = new Openai();

    public Openai getOpenai() {
        return openai;
    }

    public void setOpenai(Openai openai) {
        this.openai = openai;
    }

    /** Config specific to {@link OpenAiKnowledgeBaseAnswerPort}. */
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

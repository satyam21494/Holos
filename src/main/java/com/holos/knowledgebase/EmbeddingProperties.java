package com.holos.knowledgebase;

import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;

/** Tuning for {@link OpenAiEmbeddingProvider}. Mirrors {@code PostCallExtractionProperties.Openai}'s
 * shape -- see that class for the convention this follows.
 *
 * <p>{@code agent.knowledge-base.embedding-provider} (a flat key, checked directly by
 * {@link MockEmbeddingProvider}/{@link OpenAiEmbeddingProvider}'s own {@code @ConditionalOnProperty})
 * decides which bean is active; this class holds the real provider's own tuning, not that switch. */
@ConfigurationProperties(prefix = "agent.knowledge-base.embedding")
public class EmbeddingProperties {

    private Duration timeout = Duration.ofSeconds(8);
    private String apiKey = "";
    private String model = "text-embedding-3-small";
    private String url = "https://api.openai.com/v1/embeddings";
    /** OpenAI's embedding models support a `dimensions` request parameter that truncates the
     * embedding without materially harming its concept-representing properties (OpenAI's own
     * documented behavior) -- 512 trades some retrieval quality for a quarter of
     * {@code text-embedding-3-small}'s native 1536, cheaper to store and to compare at query time. */
    private int dimensions = 512;

    public Duration getTimeout() {
        return timeout;
    }

    public void setTimeout(Duration timeout) {
        this.timeout = timeout;
    }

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

    public int getDimensions() {
        return dimensions;
    }

    public void setDimensions(int dimensions) {
        this.dimensions = dimensions;
    }
}

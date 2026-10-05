package com.holos.knowledgebase;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

/**
 * Real embeddings via OpenAI's {@code /v1/embeddings} endpoint — confirmed directly against
 * OpenAI's own API reference before writing this: {@code POST /v1/embeddings},
 * {@code Authorization: Bearer <key>}, JSON body {@code {model, input, dimensions}}, response
 * {@code {data: [{embedding: [...]}]}}. The same "send text, get a real result back" shape
 * {@code OpenAiPostCallExtractionPort} already established for chat completions.
 *
 * <p>Chosen over the two options {@code docs/holos-rebuild-plan.md} originally named — Sarvam has
 * no embeddings API (confirmed absent from its own published API list: Chat Completion, Translation,
 * STT, STT-Translate, TTS, Transliteration, Language Identification — no embeddings endpoint among
 * them), and self-hosting BGE-M3 is a genuinely separate infrastructure project (a model-serving
 * process, the same class of new component {@code media-runtime} itself is, not a small addition to
 * this class) rather than a small provider swap. OpenAI is already a real, wired-in vendor in this
 * codebase for {@link com.holos.postcall.extraction.OpenAiPostCallExtractionPort}, so this reuses the
 * same account/auth rather than adding a fourth vendor relationship just for embeddings.
 *
 * <p>Unlike {@code IntentInferencePort}/{@code PostCallExtractionPort}, this does not degrade to
 * {@code Optional.empty()} on failure — {@link EmbeddingPort#embed} has no way to signal "try
 * again" or "use the deterministic fallback" the way an inference proposal does; ingest and search
 * are synchronous, user-facing calls where silently returning a zero vector (indistinguishable from
 * "nothing in common with anything") would corrupt every future similarity score against it far more
 * quietly than a clear, immediate failure. A missing key or a provider outage throws.
 */
@Component
@ConditionalOnProperty(name = "agent.knowledge-base.embedding-provider", havingValue = "openai")
public class OpenAiEmbeddingProvider implements EmbeddingPort {

    private final EmbeddingProperties properties;
    private final ObjectMapper objectMapper;
    private final HttpClient httpClient;

    public OpenAiEmbeddingProvider(EmbeddingProperties properties, ObjectMapper objectMapper) {
        this(properties, objectMapper, HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build());
    }

    /** Test-visible: lets a test point this at a client aimed at a local stub server. */
    OpenAiEmbeddingProvider(EmbeddingProperties properties, ObjectMapper objectMapper, HttpClient httpClient) {
        this.properties = properties;
        this.objectMapper = objectMapper;
        this.httpClient = httpClient;
    }

    @Override
    public double[] embed(String text) {
        String apiKey = properties.getApiKey();
        if (apiKey == null || apiKey.isBlank()) {
            throw new IllegalStateException(
                    "Knowledge base embedding provider is openai but agent.knowledge-base.embedding.api-key is not configured.");
        }
        try {
            return callOpenAi(text == null ? "" : text, apiKey);
        } catch (IOException exception) {
            throw new IllegalStateException("Unable to call OpenAI embeddings API", exception);
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("OpenAI embeddings API call interrupted", exception);
        }
    }

    @Override
    public int dimensions() {
        return properties.getDimensions();
    }

    private double[] callOpenAi(String text, String apiKey) throws IOException, InterruptedException {
        ObjectNode root = objectMapper.createObjectNode();
        root.put("model", properties.getModel());
        root.put("input", text);
        root.put("dimensions", properties.getDimensions());

        HttpRequest request = HttpRequest.newBuilder(URI.create(properties.getUrl()))
                .timeout(properties.getTimeout())
                .header("Content-Type", "application/json")
                .header("Authorization", "Bearer " + apiKey)
                .POST(HttpRequest.BodyPublishers.ofString(root.toString()))
                .build();

        HttpResponse<String> response = httpClient.send(request, com.holos.net.BoundedBody.ofString(com.holos.net.BoundedBody.API_LIMIT_BYTES));
        if (response.statusCode() != 200) {
            throw new IllegalStateException(
                    "OpenAI embeddings API returned status " + response.statusCode());
        }
        return parseEmbedding(response.body());
    }

    private double[] parseEmbedding(String body) throws IOException {
        JsonNode root = objectMapper.readTree(body);
        JsonNode embeddingNode = root.path("data").path(0).path("embedding");
        if (!embeddingNode.isArray()) {
            throw new IllegalStateException("OpenAI embeddings API response had no usable embedding array");
        }
        double[] embedding = new double[embeddingNode.size()];
        for (int i = 0; i < embedding.length; i++) {
            embedding[i] = embeddingNode.get(i).asDouble();
        }
        return embedding;
    }
}

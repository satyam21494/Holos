package com.holos.knowledgebase;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

/**
 * Real knowledge-base-grounded answer generation via OpenAI's chat completions API — the same
 * request/response shape {@code OpenAiPostCallExtractionPort} already established (this codebase's
 * first "send text, get structured JSON back" LLM client), used here for plain text instead of a
 * JSON-object extraction.
 *
 * <p>The system prompt instructs the model to answer using only the supplied context and to say so
 * plainly when the context does not contain an answer, rather than inventing one — the model is
 * generating words a real customer hears, and {@link KnowledgeBaseFallbackGateway} has already
 * filtered context down to chunks that scored above a real similarity threshold, so an
 * "I don't know" from the model is a more honest outcome than a plausible-sounding fabrication.
 *
 * <p>Per {@link KnowledgeBaseAnswerPort}'s contract, nothing here may throw — a single outer catch
 * degrades any failure to {@link Optional#empty()}, the same discipline
 * {@code OpenAiPostCallExtractionPort} already uses.
 */
@Component
@ConditionalOnProperty(name = "agent.knowledge-base.answer.provider", havingValue = "openai")
public class OpenAiKnowledgeBaseAnswerPort implements KnowledgeBaseAnswerPort {

    private static final Logger log = LoggerFactory.getLogger(OpenAiKnowledgeBaseAnswerPort.class);

    private static final String SYSTEM_PROMPT =
            "You answer a customer's question using ONLY the context passages provided below. "
                    + "If the answer is not contained in the context, say plainly that you don't have that "
                    + "information rather than guessing. Keep the answer concise and in plain language, "
                    + "suitable to be read aloud on a phone call.";

    private final KnowledgeBaseAnswerProperties properties;
    private final ObjectMapper objectMapper;
    private final HttpClient httpClient;

    /** {@code @Autowired} is load-bearing — see {@code OpenAiAgentDraftPort}'s identical
     * constructor for the full explanation of why two unannotated constructors fail Spring's
     * container boot the moment {@code agent.knowledge-base.answer.provider=openai} is actually
     * set. */
    @Autowired
    public OpenAiKnowledgeBaseAnswerPort(KnowledgeBaseAnswerProperties properties, ObjectMapper objectMapper) {
        this(properties, objectMapper, HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build());
    }

    /** Test-visible: lets a test point this at a client aimed at a local stub server. */
    OpenAiKnowledgeBaseAnswerPort(
            KnowledgeBaseAnswerProperties properties, ObjectMapper objectMapper, HttpClient httpClient
    ) {
        this.properties = properties;
        this.objectMapper = objectMapper;
        this.httpClient = httpClient;
    }

    @Override
    public Optional<String> answer(KnowledgeBaseAnswerRequest request) {
        String apiKey = properties.getOpenai().getApiKey();
        if (apiKey == null || apiKey.isBlank()) {
            log.warn("Knowledge base answer provider is openai but no API key is configured.");
            return Optional.empty();
        }
        try {
            return callOpenAi(request, apiKey);
        } catch (IOException | InterruptedException | RuntimeException exception) {
            if (exception instanceof InterruptedException) {
                Thread.currentThread().interrupt();
            }
            log.debug("OpenAI knowledge base answer call failed.", exception);
            return Optional.empty();
        }
    }

    private Optional<String> callOpenAi(KnowledgeBaseAnswerRequest request, String apiKey)
            throws IOException, InterruptedException {
        HttpRequest httpRequest = HttpRequest.newBuilder(URI.create(properties.getOpenai().getUrl()))
                .timeout(properties.getTimeout())
                .header("Content-Type", "application/json")
                .header("Authorization", "Bearer " + apiKey)
                .POST(HttpRequest.BodyPublishers.ofString(requestBody(request)))
                .build();

        HttpResponse<String> response = httpClient.send(httpRequest, com.holos.net.BoundedBody.ofString(com.holos.net.BoundedBody.API_LIMIT_BYTES));
        if (response.statusCode() != 200) {
            log.debug("OpenAI knowledge base answer call returned status {}.", response.statusCode());
            return Optional.empty();
        }
        return parseResponse(response.body());
    }

    private String requestBody(KnowledgeBaseAnswerRequest request) {
        ObjectNode root = objectMapper.createObjectNode();
        root.put("model", properties.getOpenai().getModel());

        ArrayNode messages = root.putArray("messages");
        messages.addObject().put("role", "system").put("content", SYSTEM_PROMPT);
        messages.addObject().put("role", "user").put("content", userPrompt(request));

        return root.toString();
    }

    private String userPrompt(KnowledgeBaseAnswerRequest request) {
        StringBuilder prompt = new StringBuilder("Context:\n");
        int index = 1;
        for (String chunk : request.contextChunks()) {
            prompt.append(index++).append(". ").append(chunk).append('\n');
        }
        prompt.append("\nQuestion: ").append(request.question());
        return prompt.toString();
    }

    private Optional<String> parseResponse(String body) throws IOException {
        JsonNode root = objectMapper.readTree(body);
        JsonNode content = root.path("choices").path(0).path("message").path("content");
        if (!content.isTextual() || content.asText().isBlank()) {
            return Optional.empty();
        }
        return Optional.of(content.asText().strip());
    }

    @Override
    public String providerName() {
        return "openai";
    }
}

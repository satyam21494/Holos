package com.holos.conductor;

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
 * Real agent drafting via OpenAI's chat completions API — same request/response shape
 * {@code OpenAiPostCallExtractionPort} established, structured JSON out instead of plain text,
 * same as that class rather than {@code OpenAiKnowledgeBaseAnswerPort}'s free-text reply.
 *
 * <p>The generated {@code promptText} deliberately mirrors {@code PromptPolicyService}'s own
 * platform-default prompt in register — short, phone-suitable sentences, told explicitly not to
 * invent facts the source material didn't contain — rather than inventing a different voice for
 * AI-authored agents than hand-authored ones get.
 *
 * <p>Per {@link AgentDraftPort}'s contract, nothing here may throw: degrades to
 * {@link Optional#empty()} on any failure, the same single-outer-catch discipline every OpenAI port
 * in this codebase already uses.
 */
@Component
@ConditionalOnProperty(name = "agent.conductor.draft.provider", havingValue = "openai")
public class OpenAiAgentDraftPort implements AgentDraftPort {

    private static final Logger log = LoggerFactory.getLogger(OpenAiAgentDraftPort.class);

    private static final String SYSTEM_PROMPT = """
            You draft a voice agent for a business from the text of its own website. Respond with a \
            single JSON object with exactly two keys and nothing else:
            - "name": a short, human-readable name for the agent (e.g. "Acme Support Agent"), under 60 characters.
            - "promptText": the system prompt the agent will run on every call. Write it in second \
            person ("You are..."), in short sentences suitable to be read aloud on a phone call. \
            Ground every claim about the business (what it does, its hours, its policies) only in \
            the website text and description provided — if the source material does not say \
            something, the agent should offer to connect the caller to a person rather than guess. \
            End with an instruction to escalate anything it cannot confidently answer.
            """;

    private final ConductorProperties properties;
    private final ObjectMapper objectMapper;
    private final HttpClient httpClient;

    /**
     * {@code @Autowired} is load-bearing, not decorative: with two constructors and neither
     * annotated, Spring's implicit-constructor-injection falls back to trying a no-arg constructor
     * that does not exist, and this bean fails to start the moment {@code
     * agent.conductor.draft.provider=openai} is actually set in a real Spring context — never caught
     * by {@code OpenAiAgentDraftPortTest} because that test constructs the object directly with
     * {@code new}, bypassing Spring's constructor resolution entirely. Found only by booting the app
     * for real with the property set, not by any test in this codebase.
     */
    @Autowired
    public OpenAiAgentDraftPort(ConductorProperties properties, ObjectMapper objectMapper) {
        this(properties, objectMapper, HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build());
    }

    /** Test-visible: lets a test point this at a client aimed at a local stub server. */
    OpenAiAgentDraftPort(ConductorProperties properties, ObjectMapper objectMapper, HttpClient httpClient) {
        this.properties = properties;
        this.objectMapper = objectMapper;
        this.httpClient = httpClient;
    }

    @Override
    public Optional<AgentDraft> draft(AgentDraftRequest request) {
        String apiKey = properties.getOpenai().getApiKey();
        if (apiKey == null || apiKey.isBlank()) {
            log.warn("Conductor draft provider is openai but no API key is configured.");
            return Optional.empty();
        }
        try {
            return callOpenAi(request, apiKey);
        } catch (IOException | InterruptedException | RuntimeException exception) {
            if (exception instanceof InterruptedException) {
                Thread.currentThread().interrupt();
            }
            log.debug("OpenAI agent draft call failed.", exception);
            return Optional.empty();
        }
    }

    private Optional<AgentDraft> callOpenAi(AgentDraftRequest request, String apiKey)
            throws IOException, InterruptedException {
        HttpRequest httpRequest = HttpRequest.newBuilder(URI.create(properties.getOpenai().getUrl()))
                .timeout(properties.getTimeout())
                .header("Content-Type", "application/json")
                .header("Authorization", "Bearer " + apiKey)
                .POST(HttpRequest.BodyPublishers.ofString(requestBody(request)))
                .build();

        HttpResponse<String> response = httpClient.send(httpRequest, HttpResponse.BodyHandlers.ofString());
        if (response.statusCode() != 200) {
            log.debug("OpenAI agent draft call returned status {}.", response.statusCode());
            return Optional.empty();
        }
        return parseResponse(response.body());
    }

    private String requestBody(AgentDraftRequest request) {
        ObjectNode root = objectMapper.createObjectNode();
        root.put("model", properties.getOpenai().getModel());
        root.putObject("response_format").put("type", "json_object");

        ArrayNode messages = root.putArray("messages");
        messages.addObject().put("role", "system").put("content", SYSTEM_PROMPT);
        messages.addObject().put("role", "user").put("content", userPrompt(request));

        return root.toString();
    }

    private String userPrompt(AgentDraftRequest request) {
        StringBuilder prompt = new StringBuilder();
        if (request.businessDescription() != null && !request.businessDescription().isBlank()) {
            prompt.append("Business description: ").append(request.businessDescription()).append("\n\n");
        }
        prompt.append("Website text:\n").append(
                request.websiteText() == null || request.websiteText().isBlank()
                        ? "(none — the site had no extractable text)"
                        : request.websiteText());
        return prompt.toString();
    }

    private Optional<AgentDraft> parseResponse(String body) throws IOException {
        JsonNode root = objectMapper.readTree(body);
        JsonNode content = root.path("choices").path(0).path("message").path("content");
        if (!content.isTextual()) {
            return Optional.empty();
        }
        JsonNode draft = objectMapper.readTree(content.asText());
        String name = draft.path("name").asText("");
        String promptText = draft.path("promptText").asText("");
        if (name.isBlank() || promptText.isBlank()) {
            return Optional.empty();
        }
        return Optional.of(new AgentDraft(name.strip(), promptText.strip()));
    }

    @Override
    public String providerName() {
        return "openai";
    }
}

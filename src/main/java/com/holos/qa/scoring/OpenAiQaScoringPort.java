package com.holos.qa.scoring;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.holos.qa.RubricCriterion;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

/**
 * Real AI QA scoring via OpenAI's chat completions API — the second synchronous "send text, get
 * structured JSON back" LLM client in this codebase, following {@code OpenAiPostCallExtractionPort}'s
 * exact shape for the same reason that class already gave: no other convention for this exists to
 * deviate from.
 *
 * <p>Deliberately does none of {@link QaScoringGateway}'s job over again: it does not truncate the
 * transcript or enforce its own timeout beyond the request-level one below (the gateway's
 * hard-timeout-via-{@code Future} already bounds the whole call), and it does not validate a
 * returned score's range or evidence citation (the gateway does that per criterion, independently,
 * after this returns). This class only translates a rubric and a numbered transcript into a prompt,
 * and a model's raw JSON reply into a {@link QaScoringProposal} — an untrusted proposal, exactly
 * like every other provider in this codebase produces.
 *
 * <p>Per {@link QaScoringPort}'s contract, nothing here may throw: a network failure, a non-2xx
 * response, or a malformed/non-JSON reply all degrade to {@link Optional#empty()} rather than
 * propagating — enforced with a single outer catch, not scattered per-failure-mode handling. A
 * per-criterion reply that isn't shaped as expected (not itself a JSON object) is skipped
 * individually while the rest of the response is still parsed — the same "one bad entry costs that
 * entry, not the whole call" handling the gateway's own field-level validation already applies one
 * layer up.
 */
@Component
@ConditionalOnProperty(name = "agent.qa.scoring.provider", havingValue = "openai")
public class OpenAiQaScoringPort implements QaScoringPort {

    private static final Logger log = LoggerFactory.getLogger(OpenAiQaScoringPort.class);

    private final QaScoringProperties properties;
    private final ObjectMapper objectMapper;
    private final HttpClient httpClient;

    public OpenAiQaScoringPort(QaScoringProperties properties, ObjectMapper objectMapper) {
        this(properties, objectMapper, HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build());
    }

    /** Test-visible: lets a test point this at a client aimed at a local stub server. */
    OpenAiQaScoringPort(QaScoringProperties properties, ObjectMapper objectMapper, HttpClient httpClient) {
        this.properties = properties;
        this.objectMapper = objectMapper;
        this.httpClient = httpClient;
    }

    @Override
    public Optional<QaScoringProposal> score(QaScoringRequest request) {
        String apiKey = properties.getOpenai().getApiKey();
        if (apiKey == null || apiKey.isBlank()) {
            log.warn("AI QA scoring provider is openai but no API key is configured.");
            return Optional.empty();
        }
        try {
            return callOpenAi(request, apiKey);
        } catch (IOException | InterruptedException | RuntimeException exception) {
            if (exception instanceof InterruptedException) {
                Thread.currentThread().interrupt();
            }
            log.debug("OpenAI AI QA scoring call failed.", exception);
            return Optional.empty();
        }
    }

    private Optional<QaScoringProposal> callOpenAi(QaScoringRequest request, String apiKey)
            throws IOException, InterruptedException {
        HttpRequest httpRequest = HttpRequest.newBuilder(URI.create(properties.getOpenai().getUrl()))
                .timeout(properties.getTimeout())
                .header("Content-Type", "application/json")
                .header("Authorization", "Bearer " + apiKey)
                .POST(HttpRequest.BodyPublishers.ofString(requestBody(request)))
                .build();

        HttpResponse<String> response = httpClient.send(httpRequest, com.holos.net.BoundedBody.ofString(com.holos.net.BoundedBody.API_LIMIT_BYTES));
        if (response.statusCode() != 200) {
            log.debug("OpenAI AI QA scoring call returned status {}.", response.statusCode());
            return Optional.empty();
        }
        return parseResponse(response.body());
    }

    private String requestBody(QaScoringRequest request) {
        ObjectNode root = objectMapper.createObjectNode();
        root.put("model", properties.getOpenai().getModel());
        root.putObject("response_format").put("type", "json_object");

        ArrayNode messages = root.putArray("messages");
        messages.addObject().put("role", "system").put("content", systemPrompt(request.criteria()));
        messages.addObject().put("role", "user")
                .put("content", "Numbered call transcript:\n" + numberedTranscript(request.transcript()));

        return root.toString();
    }

    private String systemPrompt(List<RubricCriterion> criteria) {
        StringBuilder prompt = new StringBuilder(
                "You review a customer service call transcript and score it against a rubric. Respond "
                        + "with a single JSON object whose keys are exactly the criterion keys listed below "
                        + "and nothing else. Each value must itself be a JSON object with three fields: "
                        + "\"score\" (an integer from 0 up to that criterion's max score), \"evidence\" "
                        + "(the line number from the numbered transcript your score is grounded in), and "
                        + "\"rationale\" (a short explanation). Criteria:\n");
        for (RubricCriterion criterion : criteria) {
            prompt.append("- ").append(criterion.key())
                    .append(" (max score ").append(criterion.maxScore()).append("): ")
                    .append(criterion.label())
                    .append('\n');
        }
        return prompt.toString();
    }

    private String numberedTranscript(List<TranscriptLine> transcript) {
        StringBuilder text = new StringBuilder();
        for (TranscriptLine line : transcript) {
            text.append(line.sequenceNumber()).append(". ").append(line.speaker())
                    .append(": ").append(line.text()).append('\n');
        }
        return text.toString();
    }

    private Optional<QaScoringProposal> parseResponse(String body) throws JsonProcessingException {
        JsonNode root = objectMapper.readTree(body);
        JsonNode content = root.path("choices").path(0).path("message").path("content");
        if (!content.isTextual()) {
            return Optional.empty();
        }

        JsonNode criteriaNode = objectMapper.readTree(content.asText());
        if (!criteriaNode.isObject()) {
            return Optional.empty();
        }

        Map<String, RawCriterionScore> scores = new HashMap<>();
        Iterator<Map.Entry<String, JsonNode>> fields = criteriaNode.fields();
        while (fields.hasNext()) {
            Map.Entry<String, JsonNode> entry = fields.next();
            JsonNode value = entry.getValue();
            if (!value.isObject()) {
                // Not shaped as {"score":..., "evidence":..., "rationale":...} — skip this criterion
                // only; the rest of the response may still be well-formed.
                continue;
            }
            scores.put(entry.getKey(), new RawCriterionScore(
                    textOrNull(value.get("score")),
                    textOrNull(value.get("evidence")),
                    textOrNull(value.get("rationale"))
            ));
        }
        return Optional.of(new QaScoringProposal(scores));
    }

    private String textOrNull(JsonNode node) {
        if (node == null || node.isNull()) {
            return null;
        }
        return node.isTextual() ? node.asText() : node.toString();
    }

    @Override
    public String providerName() {
        return "openai";
    }
}

package com.holos.postcall.extraction;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.holos.postcall.AnalysisField;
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
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

/**
 * Real post-call extraction via OpenAI's chat completions API — the first synchronous "send text,
 * get structured JSON back" LLM client in this codebase; every other provider boundary so far has
 * either shipped a disabled stub only ({@code IntentInferencePort}) or is a WebSocket speech-to-speech
 * stream ({@code OpenAiRealtimeSessionClient}), not a request/response text call.
 *
 * <p>Deliberately does none of {@link PostCallExtractionGateway}'s job over again: it does not
 * truncate the transcript (already bounded by the time this is called), does not enforce its own
 * timeout beyond the request-level one below (the gateway's hard-timeout-via-{@code Future} already
 * bounds the whole call), and does not validate a returned value against its field's declared type
 * (the gateway does that per field, independently, after this returns). This class only translates a
 * schema into a prompt and a model's raw JSON reply into an {@link ExtractionProposal} — an untrusted
 * proposal, exactly like every other provider in this codebase produces.
 *
 * <p>Per {@link PostCallExtractionPort}'s contract, nothing here may throw: a network failure, a
 * non-2xx response, or a malformed/non-JSON reply all degrade to {@link Optional#empty()} rather
 * than propagating — enforced with a single outer catch, not scattered per-failure-mode handling.
 */
@Component
@ConditionalOnProperty(name = "agent.post-call.extraction.provider", havingValue = "openai")
public class OpenAiPostCallExtractionPort implements PostCallExtractionPort {

    private static final Logger log = LoggerFactory.getLogger(OpenAiPostCallExtractionPort.class);

    private final PostCallExtractionProperties properties;
    private final ObjectMapper objectMapper;
    private final HttpClient httpClient;

    /**
     * {@code @Autowired} is load-bearing here, not decorative — see
     * {@code OpenAiAgentDraftPort}'s identical constructor for the full explanation: with two
     * constructors and neither annotated, Spring's implicit-constructor-injection falls back to a
     * no-arg constructor that does not exist, and this bean fails to start the moment {@code
     * agent.post-call.extraction.provider=openai} is actually set — a real, confirmed failure found
     * only by booting the app for real with the property set, never caught by
     * {@code OpenAiPostCallExtractionPortTest} because that test constructs the object directly
     * with {@code new}, bypassing Spring's constructor resolution entirely.
     */
    @Autowired
    public OpenAiPostCallExtractionPort(PostCallExtractionProperties properties, ObjectMapper objectMapper) {
        this(properties, objectMapper, HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build());
    }

    /** Test-visible: lets a test point this at a client aimed at a local stub server. */
    OpenAiPostCallExtractionPort(
            PostCallExtractionProperties properties, ObjectMapper objectMapper, HttpClient httpClient
    ) {
        this.properties = properties;
        this.objectMapper = objectMapper;
        this.httpClient = httpClient;
    }

    @Override
    public Optional<ExtractionProposal> extract(ExtractionEvaluationRequest request) {
        String apiKey = properties.getOpenai().getApiKey();
        if (apiKey == null || apiKey.isBlank()) {
            log.warn("Post-call extraction provider is openai but no API key is configured.");
            return Optional.empty();
        }
        try {
            return callOpenAi(request, apiKey);
        } catch (IOException | InterruptedException | RuntimeException exception) {
            if (exception instanceof InterruptedException) {
                Thread.currentThread().interrupt();
            }
            log.debug("OpenAI post-call extraction call failed.", exception);
            return Optional.empty();
        }
    }

    private Optional<ExtractionProposal> callOpenAi(ExtractionEvaluationRequest request, String apiKey)
            throws IOException, InterruptedException {
        HttpRequest httpRequest = HttpRequest.newBuilder(URI.create(properties.getOpenai().getUrl()))
                .timeout(properties.getTimeout())
                .header("Content-Type", "application/json")
                .header("Authorization", "Bearer " + apiKey)
                .POST(HttpRequest.BodyPublishers.ofString(requestBody(request)))
                .build();

        HttpResponse<String> response = httpClient.send(httpRequest, HttpResponse.BodyHandlers.ofString());
        if (response.statusCode() != 200) {
            log.debug("OpenAI post-call extraction call returned status {}.", response.statusCode());
            return Optional.empty();
        }
        return parseResponse(response.body());
    }

    private String requestBody(ExtractionEvaluationRequest request) {
        ObjectNode root = objectMapper.createObjectNode();
        root.put("model", properties.getOpenai().getModel());
        root.putObject("response_format").put("type", "json_object");

        ArrayNode messages = root.putArray("messages");
        messages.addObject().put("role", "system").put("content", systemPrompt(request.fields()));
        messages.addObject().put("role", "user").put("content", "Call transcript:\n" + request.redactedTranscript());

        return root.toString();
    }

    private String systemPrompt(List<AnalysisField> fields) {
        StringBuilder prompt = new StringBuilder(
                "You review a customer service call transcript and extract specific fields from it. "
                        + "Respond with a single JSON object whose keys are exactly the field keys listed "
                        + "below, and nothing else. Fields:\n");
        for (AnalysisField field : fields) {
            prompt.append("- ").append(field.key())
                    .append(" (").append(field.type()).append("): ").append(field.label());
            if (!field.options().isEmpty()) {
                prompt.append(" [one of: ").append(String.join(", ", field.options())).append("]");
            }
            if (field.required()) prompt.append(" [required; do not invent missing information]");
            if (field.constraints() != null) {
                prompt.append(" [constraints: ").append(field.constraints()).append("]");
            }
            prompt.append('\n');
        }
        return prompt.toString();
    }

    private Optional<ExtractionProposal> parseResponse(String body) throws JsonProcessingException {
        JsonNode root = objectMapper.readTree(body);
        JsonNode content = root.path("choices").path(0).path("message").path("content");
        if (!content.isTextual()) {
            return Optional.empty();
        }

        JsonNode fieldsNode = objectMapper.readTree(content.asText());
        if (!fieldsNode.isObject()) {
            return Optional.empty();
        }

        Map<String, String> values = new HashMap<>();
        Iterator<Map.Entry<String, JsonNode>> fields = fieldsNode.fields();
        while (fields.hasNext()) {
            Map.Entry<String, JsonNode> entry = fields.next();
            JsonNode value = entry.getValue();
            values.put(entry.getKey(), value.isTextual() ? value.asText() : value.toString());
        }
        return Optional.of(new ExtractionProposal(values, null));
    }

    @Override
    public String providerName() {
        return "openai";
    }
}

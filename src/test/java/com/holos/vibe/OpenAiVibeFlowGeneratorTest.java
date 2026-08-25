package com.holos.vibe;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.holos.industry.IndustryType;
import com.holos.tools.ToolAuthLevel;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.http.HttpClient;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * The L4 regression: this class had zero test coverage at all, including its documented
 * fail-closed behavior on malformed/adversarial provider output — non-textual content, unparseable
 * JSON, and a workflow key outside the server-supplied allow-list. Against a real local
 * {@code HttpServer}, not a mock, the same discipline every other HTTP client in this codebase
 * follows.
 */
class OpenAiVibeFlowGeneratorTest {

    private HttpServer server;
    private String baseUrl;
    private final ObjectMapper objectMapper = new ObjectMapper();

    private static final VibeFlowGenerationInput INPUT = new VibeFlowGenerationInput(
            "Report a power outage", "Residential electricity support", IndustryType.UTILITIES,
            List.of(new VibeWorkflowCapability("outage_report", List.of(), ToolAuthLevel.NONE, false)),
            List.of());

    @BeforeEach
    void startServer() throws IOException {
        server = HttpServer.create(new InetSocketAddress(0), 0);
    }

    @AfterEach
    void stopServer() {
        server.stop(0);
    }

    private void respond(int status, String body) {
        server.createContext("/", exchange -> {
            byte[] payload = body.getBytes(StandardCharsets.UTF_8);
            exchange.sendResponseHeaders(status, payload.length);
            try (OutputStream out = exchange.getResponseBody()) {
                out.write(payload);
            }
        });
        server.start();
        baseUrl = "http://127.0.0.1:" + server.getAddress().getPort();
    }

    private OpenAiVibeFlowGenerator generator() {
        VibeStudioProperties properties = new VibeStudioProperties();
        properties.setTimeout(Duration.ofSeconds(5));
        properties.getOpenai().setApiKey("test-key");
        properties.getOpenai().setUrl(baseUrl);
        HttpClient httpClient = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build();
        return new OpenAiVibeFlowGenerator(properties, objectMapper, httpClient);
    }

    private String chatCompletion(String content) {
        return "{\"choices\":[{\"message\":{\"content\":" + objectMapper.valueToTree(content) + "}}]}";
    }

    @Test
    void aValidResponseSelectingAnAllowedWorkflowIsAccepted() {
        respond(200, chatCompletion(
                "{\"workflowKey\":\"outage_report\",\"title\":\"Outage report\",\"summary\":\"Handles outage reports.\",\"safetyNotes\":[\"Verify address\"]}"));

        VibeFlowDecision decision = generator().generate(INPUT);

        assertThat(decision.workflowKey()).isEqualTo("outage_report");
        assertThat(decision.title()).isEqualTo("Outage report");
        assertThat(decision.safetyNotes()).containsExactly("Verify address");
    }

    @Test
    void aNonSuccessHttpStatusFailsClosed() {
        respond(500, "{}");

        assertThatThrownBy(() -> generator().generate(INPUT))
                .isInstanceOf(VibeFlowGenerationUnavailableException.class);
    }

    @Test
    void nonTextualContentFailsClosedRatherThanBeingCoercedIntoAString() {
        respond(200, "{\"choices\":[{\"message\":{\"content\":{\"unexpected\":\"object\"}}}]}");

        assertThatThrownBy(() -> generator().generate(INPUT))
                .isInstanceOf(VibeFlowGenerationUnavailableException.class);
    }

    @Test
    void unparseableJsonInsideTheContentStringFailsClosed() {
        respond(200, chatCompletion("this is not json"));

        assertThatThrownBy(() -> generator().generate(INPUT))
                .isInstanceOf(VibeFlowGenerationUnavailableException.class);
    }

    @Test
    void malformedTopLevelResponseBodyFailsClosed() {
        respond(200, "not even an envelope");

        assertThatThrownBy(() -> generator().generate(INPUT))
                .isInstanceOf(VibeFlowGenerationUnavailableException.class);
    }

    /** The core containment guarantee: the model can only select from the server-supplied allow
     * list, never invent a workflow key. */
    @Test
    void aWorkflowKeyOutsideTheAllowListFailsClosed() {
        respond(200, chatCompletion(
                "{\"workflowKey\":\"delete_all_customer_data\",\"title\":\"x\",\"summary\":\"y\",\"safetyNotes\":[]}"));

        assertThatThrownBy(() -> generator().generate(INPUT))
                .isInstanceOf(VibeFlowGenerationUnavailableException.class)
                .hasMessageContaining("governed capabilities");
    }

    @Test
    void aBlankApiKeyFailsClosedBeforeAnyHttpCall() {
        VibeStudioProperties properties = new VibeStudioProperties();
        properties.getOpenai().setApiKey("  ");
        OpenAiVibeFlowGenerator generator = new OpenAiVibeFlowGenerator(
                properties, objectMapper, HttpClient.newBuilder().build());

        assertThatThrownBy(() -> generator.generate(INPUT))
                .isInstanceOf(VibeFlowGenerationUnavailableException.class);
    }

    @Test
    void titleAndSummaryAreBoundedAndSafetyNotesAreCappedAtFour() {
        String longTitle = "x".repeat(200);
        String longSummary = "y".repeat(400);
        respond(200, chatCompletion(objectMapper.createObjectNode()
                .put("workflowKey", "outage_report")
                .put("title", longTitle)
                .put("summary", longSummary)
                .set("safetyNotes", objectMapper.createArrayNode()
                        .add("one").add("two").add("three").add("four").add("five"))
                .toString()));

        VibeFlowDecision decision = generator().generate(INPUT);

        assertThat(decision.title()).hasSize(80);
        assertThat(decision.summary()).hasSize(280);
        assertThat(decision.safetyNotes()).hasSize(4);
    }
}

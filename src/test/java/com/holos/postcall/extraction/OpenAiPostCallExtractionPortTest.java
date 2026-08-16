package com.holos.postcall.extraction;

import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.holos.postcall.AnalysisField;
import com.holos.postcall.AnalysisFieldType;
import com.sun.net.httpserver.HttpServer;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.http.HttpClient;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * Same local-stub-server discipline already used twice in this codebase
 * ({@code WebhookToolInvokerTest}, {@code SafeUrlFetcherTest}): real HTTP mechanics, no live API
 * call. Unlike those two, there is no SSRF guard to route around here — the OpenAI URL is operator
 * config, not a tenant-supplied address — so the stub server is pointed at directly.
 */
class OpenAiPostCallExtractionPortTest {

    private static final List<AnalysisField> FIELDS = List.of(
            new AnalysisField("offered_refund", "Offered a refund?", AnalysisFieldType.BOOLEAN, List.of()));

    private HttpServer server;
    private PostCallExtractionProperties properties;
    private ObjectMapper objectMapper;

    @BeforeEach
    void startServer() throws IOException {
        server = HttpServer.create(new InetSocketAddress(0), 0);
        objectMapper = new ObjectMapper();
        properties = new PostCallExtractionProperties();
        properties.setProvider("openai");
        properties.setTimeout(Duration.ofSeconds(5));
        properties.getOpenai().setApiKey("test-key");
        properties.getOpenai().setUrl("http://127.0.0.1:" + server.getAddress().getPort() + "/v1/chat/completions");
    }

    @AfterEach
    void stopServer() {
        server.stop(0);
    }

    @Test
    void aWellFormedReplyIsParsedIntoAProposal() {
        stubChatCompletion(200, "{\"offered_refund\":\"true\"}");
        OpenAiPostCallExtractionPort port = port();

        Optional<ExtractionProposal> proposal = port.extract(
                new ExtractionEvaluationRequest("customer: I want a refund.\nagent: sure", FIELDS));

        assertThat(proposal).isPresent();
        assertThat(proposal.get().values()).containsEntry("offered_refund", "true");
    }

    @Test
    void theRequestCarriesTheFieldPromptAndTheTranscript() throws IOException {
        StringBuilder receivedBody = new StringBuilder();
        server.createContext("/v1/chat/completions", exchange -> {
            receivedBody.append(readBody(exchange.getRequestBody()));
            respond(exchange, 200, chatCompletionBody("{\"offered_refund\":\"true\"}"));
        });
        server.start();
        OpenAiPostCallExtractionPort port = port();

        port.extract(new ExtractionEvaluationRequest("the transcript text", FIELDS));

        assertThat(receivedBody.toString())
                .contains("offered_refund")
                .contains("Offered a refund?")
                .contains("the transcript text")
                .contains("json_object");
    }

    @Test
    void aNonTwoHundredStatusYieldsAnEmptyResultRatherThanThrowing() {
        stubChatCompletion(500, "");
        OpenAiPostCallExtractionPort port = port();

        Optional<ExtractionProposal> proposal = port.extract(
                new ExtractionEvaluationRequest("transcript", FIELDS));

        assertThat(proposal).isEmpty();
    }

    @Test
    void aNonJsonHttpResponseBodyYieldsAnEmptyResultRatherThanThrowing() {
        server.createContext("/v1/chat/completions", exchange -> respond(exchange, 200, "<html>not json</html>"));
        server.start();
        OpenAiPostCallExtractionPort port = port();

        Optional<ExtractionProposal> proposal = port.extract(
                new ExtractionEvaluationRequest("transcript", FIELDS));

        assertThat(proposal).isEmpty();
    }

    @Test
    void aReplyWhoseContentIsNotValidJsonYieldsAnEmptyResultRatherThanThrowing() {
        stubChatCompletion(200, "not json at all");
        OpenAiPostCallExtractionPort port = port();

        Optional<ExtractionProposal> proposal = port.extract(
                new ExtractionEvaluationRequest("transcript", FIELDS));

        assertThat(proposal).isEmpty();
    }

    @Test
    void aReplyWhoseContentIsAJsonArrayNotAJsonObjectYieldsAnEmptyResult() {
        stubChatCompletion(200, "[]");
        OpenAiPostCallExtractionPort port = port();

        Optional<ExtractionProposal> proposal = port.extract(
                new ExtractionEvaluationRequest("transcript", FIELDS));

        assertThat(proposal).isEmpty();
    }

    @Test
    void aBlankApiKeyIsRefusedWithoutEverCallingTheServer() {
        properties.getOpenai().setApiKey("  ");
        OpenAiPostCallExtractionPort port = port();

        Optional<ExtractionProposal> proposal = port.extract(
                new ExtractionEvaluationRequest("transcript", FIELDS));

        assertThat(proposal).isEmpty();
    }

    @Test
    void providerNameIsOpenai() {
        assertThat(port().providerName()).isEqualTo("openai");
    }

    private OpenAiPostCallExtractionPort port() {
        return new OpenAiPostCallExtractionPort(properties, objectMapper, HttpClient.newHttpClient());
    }

    private void stubChatCompletion(int status, String contentJson) {
        server.createContext("/v1/chat/completions", exchange ->
                respond(exchange, status, status == 200 ? chatCompletionBody(contentJson) : "error"));
        server.start();
    }

    private String chatCompletionBody(String contentJson) {
        return "{\"choices\":[{\"message\":{\"content\":" + jsonQuote(contentJson) + "}}]}";
    }

    private String jsonQuote(String raw) {
        return "\"" + raw.replace("\\", "\\\\").replace("\"", "\\\"") + "\"";
    }

    private void respond(com.sun.net.httpserver.HttpExchange exchange, int status, String body) throws IOException {
        byte[] payload = body.getBytes(StandardCharsets.UTF_8);
        exchange.sendResponseHeaders(status, payload.length);
        try (OutputStream out = exchange.getResponseBody()) {
            out.write(payload);
        }
    }

    private String readBody(InputStream in) throws IOException {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        in.transferTo(out);
        return out.toString(StandardCharsets.UTF_8);
    }
}

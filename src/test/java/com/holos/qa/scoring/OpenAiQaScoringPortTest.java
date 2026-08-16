package com.holos.qa.scoring;

import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.holos.qa.RubricCriterion;
import com.sun.net.httpserver.HttpExchange;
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
 * Same local-stub-server discipline already used for {@code OpenAiPostCallExtractionPortTest}: real
 * HTTP mechanics, no live API call, no SSRF guard to route around since the URL is operator config.
 */
class OpenAiQaScoringPortTest {

    private static final List<RubricCriterion> CRITERIA = List.of(
            new RubricCriterion("identity_verified", "Verified identity?", 2.0, 5));

    private static final List<TranscriptLine> TRANSCRIPT = List.of(
            new TranscriptLine(1, "customer", "Here is my reference number."),
            new TranscriptLine(2, "agent", "Verified, thank you."));

    private HttpServer server;
    private QaScoringProperties properties;
    private ObjectMapper objectMapper;

    @BeforeEach
    void startServer() throws IOException {
        server = HttpServer.create(new InetSocketAddress(0), 0);
        objectMapper = new ObjectMapper();
        properties = new QaScoringProperties();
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
        stubChatCompletion(200, "{\"identity_verified\":{\"score\":5,\"evidence\":2,\"rationale\":\"confirmed\"}}");
        OpenAiQaScoringPort port = port();

        Optional<QaScoringProposal> proposal = port.score(new QaScoringRequest(TRANSCRIPT, CRITERIA));

        assertThat(proposal).isPresent();
        RawCriterionScore raw = proposal.get().scores().get("identity_verified");
        assertThat(raw.score()).isEqualTo("5");
        assertThat(raw.evidenceSequenceNumber()).isEqualTo("2");
    }

    @Test
    void theRequestCarriesTheCriterionPromptAndTheNumberedTranscript() throws IOException {
        StringBuilder receivedBody = new StringBuilder();
        server.createContext("/v1/chat/completions", exchange -> {
            receivedBody.append(readBody(exchange.getRequestBody()));
            respond(exchange, 200, chatCompletionBody(
                    "{\"identity_verified\":{\"score\":5,\"evidence\":2,\"rationale\":\"ok\"}}"));
        });
        server.start();
        OpenAiQaScoringPort port = port();

        port.score(new QaScoringRequest(TRANSCRIPT, CRITERIA));

        assertThat(receivedBody.toString())
                .contains("identity_verified")
                .contains("Verified identity?")
                .contains("max score 5")
                .contains("2. agent: Verified, thank you.")
                .contains("json_object");
    }

    @Test
    void aCriterionReplyThatIsNotAnObjectIsSkippedWhileOthersStillParse() {
        stubChatCompletion(200, "{"
                + "\"identity_verified\":{\"score\":5,\"evidence\":2,\"rationale\":\"ok\"},"
                + "\"resolved_issue\":\"not an object\""
                + "}");
        OpenAiQaScoringPort port = port();

        Optional<QaScoringProposal> proposal = port.score(new QaScoringRequest(TRANSCRIPT, CRITERIA));

        assertThat(proposal).isPresent();
        assertThat(proposal.get().scores()).containsKey("identity_verified");
        assertThat(proposal.get().scores()).doesNotContainKey("resolved_issue");
    }

    @Test
    void aNonTwoHundredStatusYieldsAnEmptyResultRatherThanThrowing() {
        stubChatCompletion(500, "");
        OpenAiQaScoringPort port = port();

        Optional<QaScoringProposal> proposal = port.score(new QaScoringRequest(TRANSCRIPT, CRITERIA));

        assertThat(proposal).isEmpty();
    }

    @Test
    void aNonJsonHttpResponseBodyYieldsAnEmptyResultRatherThanThrowing() {
        server.createContext("/v1/chat/completions", exchange -> respond(exchange, 200, "<html>not json</html>"));
        server.start();
        OpenAiQaScoringPort port = port();

        Optional<QaScoringProposal> proposal = port.score(new QaScoringRequest(TRANSCRIPT, CRITERIA));

        assertThat(proposal).isEmpty();
    }

    @Test
    void aReplyWhoseContentIsNotValidJsonYieldsAnEmptyResultRatherThanThrowing() {
        stubChatCompletion(200, "not json at all");
        OpenAiQaScoringPort port = port();

        Optional<QaScoringProposal> proposal = port.score(new QaScoringRequest(TRANSCRIPT, CRITERIA));

        assertThat(proposal).isEmpty();
    }

    @Test
    void aReplyWhoseContentIsAJsonArrayNotAJsonObjectYieldsAnEmptyResult() {
        stubChatCompletion(200, "[]");
        OpenAiQaScoringPort port = port();

        Optional<QaScoringProposal> proposal = port.score(new QaScoringRequest(TRANSCRIPT, CRITERIA));

        assertThat(proposal).isEmpty();
    }

    @Test
    void aBlankApiKeyIsRefusedWithoutEverCallingTheServer() {
        properties.getOpenai().setApiKey("  ");
        OpenAiQaScoringPort port = port();

        Optional<QaScoringProposal> proposal = port.score(new QaScoringRequest(TRANSCRIPT, CRITERIA));

        assertThat(proposal).isEmpty();
    }

    @Test
    void providerNameIsOpenai() {
        assertThat(port().providerName()).isEqualTo("openai");
    }

    private OpenAiQaScoringPort port() {
        return new OpenAiQaScoringPort(properties, objectMapper, HttpClient.newHttpClient());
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

    private void respond(HttpExchange exchange, int status, String body) throws IOException {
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

package com.holos.knowledgebase;

import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.databind.ObjectMapper;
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

/** Same local-stub-server discipline {@code OpenAiPostCallExtractionPortTest} already established. */
class OpenAiKnowledgeBaseAnswerPortTest {

    private HttpServer server;
    private KnowledgeBaseAnswerProperties properties;
    private ObjectMapper objectMapper;

    @BeforeEach
    void startServer() throws IOException {
        server = HttpServer.create(new InetSocketAddress(0), 0);
        objectMapper = new ObjectMapper();
        properties = new KnowledgeBaseAnswerProperties();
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
    void aWellFormedReplyIsReturnedAsTheAnswer() {
        stubChatCompletion(200, "Branches are open 9am-5pm on weekdays.");

        Optional<String> answer = port().answer(new KnowledgeBaseAnswerRequest(
                "what are your hours", List.of("Branches are open 9am-5pm Monday to Friday.")));

        assertThat(answer).contains("Branches are open 9am-5pm on weekdays.");
    }

    @Test
    void theRequestCarriesTheContextChunksAndTheQuestion() throws IOException {
        StringBuilder receivedBody = new StringBuilder();
        server.createContext("/v1/chat/completions", exchange -> {
            receivedBody.append(readBody(exchange.getRequestBody()));
            respond(exchange, 200, chatCompletionBody("an answer"));
        });
        server.start();

        port().answer(new KnowledgeBaseAnswerRequest(
                "what are your hours", List.of("Branches are open 9am-5pm.", "ATMs are available 24/7.")));

        assertThat(receivedBody.toString())
                .contains("what are your hours")
                .contains("Branches are open 9am-5pm.")
                .contains("ATMs are available 24/7.")
                .contains("ONLY the context");
    }

    @Test
    void aNonTwoHundredStatusYieldsAnEmptyResultRatherThanThrowing() {
        stubChatCompletion(500, "");

        Optional<String> answer = port().answer(new KnowledgeBaseAnswerRequest("q", List.of("context")));

        assertThat(answer).isEmpty();
    }

    @Test
    void anEmptyReplyContentYieldsAnEmptyResult() {
        stubChatCompletion(200, "");

        Optional<String> answer = port().answer(new KnowledgeBaseAnswerRequest("q", List.of("context")));

        assertThat(answer).isEmpty();
    }

    @Test
    void aBlankApiKeyIsRefusedWithoutEverCallingTheServer() {
        properties.getOpenai().setApiKey(" ");

        Optional<String> answer = port().answer(new KnowledgeBaseAnswerRequest("q", List.of("context")));

        assertThat(answer).isEmpty();
    }

    @Test
    void providerNameIsOpenai() {
        assertThat(port().providerName()).isEqualTo("openai");
    }

    private OpenAiKnowledgeBaseAnswerPort port() {
        return new OpenAiKnowledgeBaseAnswerPort(properties, objectMapper, HttpClient.newHttpClient());
    }

    private void stubChatCompletion(int status, String content) {
        server.createContext("/v1/chat/completions", exchange ->
                respond(exchange, status, status == 200 ? chatCompletionBody(content) : "error"));
        server.start();
    }

    private String chatCompletionBody(String content) {
        return "{\"choices\":[{\"message\":{\"content\":" + jsonQuote(content) + "}}]}";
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

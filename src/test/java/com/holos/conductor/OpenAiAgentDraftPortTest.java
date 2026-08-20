package com.holos.conductor;

import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.sun.net.httpserver.HttpServer;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.http.HttpClient;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Optional;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** Same local-stub-server discipline as {@code OpenAiPostCallExtractionPortTest}: real HTTP
 * mechanics, no live API call. */
class OpenAiAgentDraftPortTest {

    private HttpServer server;
    private ConductorProperties properties;
    private ObjectMapper objectMapper;

    @BeforeEach
    void startServer() throws IOException {
        server = HttpServer.create(new InetSocketAddress(0), 0);
        objectMapper = new ObjectMapper();
        properties = new ConductorProperties();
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
    void aWellFormedReplyIsParsedIntoADraft() {
        stubChatCompletion(200, "{\"name\":\"Acme Support Agent\",\"promptText\":\"You are Acme's support agent.\"}");
        OpenAiAgentDraftPort port = port();

        Optional<AgentDraft> draft = port.draft(new AgentDraftRequest("Acme sells widgets.", null));

        assertThat(draft).isPresent();
        assertThat(draft.get().name()).isEqualTo("Acme Support Agent");
        assertThat(draft.get().promptText()).isEqualTo("You are Acme's support agent.");
    }

    @Test
    void theRequestCarriesTheWebsiteTextAndDescriptionAndAsksForJson() throws IOException {
        StringBuilder receivedBody = new StringBuilder();
        server.createContext("/v1/chat/completions", exchange -> {
            receivedBody.append(readBody(exchange.getRequestBody()));
            respond(exchange, 200, chatCompletionBody("{\"name\":\"N\",\"promptText\":\"P\"}"));
        });
        server.start();
        OpenAiAgentDraftPort port = port();

        port.draft(new AgentDraftRequest("the scraped website text", "a bakery in Pune"));

        assertThat(receivedBody.toString())
                .contains("the scraped website text")
                .contains("a bakery in Pune")
                .contains("json_object");
    }

    @Test
    void aNonTwoHundredStatusYieldsAnEmptyResultRatherThanThrowing() {
        stubChatCompletion(500, "");
        OpenAiAgentDraftPort port = port();

        assertThat(port.draft(new AgentDraftRequest("text", null))).isEmpty();
    }

    @Test
    void aReplyMissingNameYieldsAnEmptyResult() {
        stubChatCompletion(200, "{\"promptText\":\"You are helpful.\"}");
        OpenAiAgentDraftPort port = port();

        assertThat(port.draft(new AgentDraftRequest("text", null))).isEmpty();
    }

    @Test
    void aReplyMissingPromptTextYieldsAnEmptyResult() {
        stubChatCompletion(200, "{\"name\":\"Agent\"}");
        OpenAiAgentDraftPort port = port();

        assertThat(port.draft(new AgentDraftRequest("text", null))).isEmpty();
    }

    @Test
    void aReplyWhoseContentIsNotValidJsonYieldsAnEmptyResultRatherThanThrowing() {
        stubChatCompletion(200, "not json at all");
        OpenAiAgentDraftPort port = port();

        assertThat(port.draft(new AgentDraftRequest("text", null))).isEmpty();
    }

    @Test
    void aBlankApiKeyIsRefusedWithoutEverCallingTheServer() {
        properties.getOpenai().setApiKey("  ");
        OpenAiAgentDraftPort port = port();

        assertThat(port.draft(new AgentDraftRequest("text", null))).isEmpty();
    }

    @Test
    void providerNameIsOpenai() {
        assertThat(port().providerName()).isEqualTo("openai");
    }

    private OpenAiAgentDraftPort port() {
        return new OpenAiAgentDraftPort(properties, objectMapper, HttpClient.newHttpClient());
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

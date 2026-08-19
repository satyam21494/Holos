package com.holos.knowledgebase;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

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
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** Same local-stub-server discipline {@code OpenAiPostCallExtractionPortTest} already established:
 * real HTTP mechanics, no live API call. */
class OpenAiEmbeddingProviderTest {

    private HttpServer server;
    private EmbeddingProperties properties;
    private ObjectMapper objectMapper;

    @BeforeEach
    void startServer() throws IOException {
        server = HttpServer.create(new InetSocketAddress(0), 0);
        objectMapper = new ObjectMapper();
        properties = new EmbeddingProperties();
        properties.setTimeout(Duration.ofSeconds(5));
        properties.setApiKey("test-key");
        properties.setDimensions(3);
        properties.setUrl("http://127.0.0.1:" + server.getAddress().getPort() + "/v1/embeddings");
    }

    @AfterEach
    void stopServer() {
        server.stop(0);
    }

    @Test
    void aWellFormedReplyIsParsedIntoAVector() {
        stubEmbeddings(200, "[0.1,0.2,0.3]");

        double[] embedding = provider().embed("what is my balance");

        assertThat(embedding).containsExactly(0.1, 0.2, 0.3);
    }

    @Test
    void theRequestCarriesTheTextTheModelAndTheConfiguredDimensions() throws IOException {
        StringBuilder receivedBody = new StringBuilder();
        StringBuilder receivedAuth = new StringBuilder();
        server.createContext("/v1/embeddings", exchange -> {
            receivedBody.append(readBody(exchange.getRequestBody()));
            receivedAuth.append(exchange.getRequestHeaders().getFirst("Authorization"));
            respond(exchange, 200, embeddingsBody("[0.1,0.2,0.3]"));
        });
        server.start();

        provider().embed("branch hours");

        assertThat(receivedBody.toString())
                .contains("\"input\":\"branch hours\"")
                .contains("\"dimensions\":3")
                .contains("text-embedding-3-small");
        assertThat(receivedAuth.toString()).isEqualTo("Bearer test-key");
    }

    @Test
    void dimensionsReturnsTheConfiguredValue() {
        assertThat(provider().dimensions()).isEqualTo(3);
    }

    @Test
    void aNonTwoHundredStatusThrowsRatherThanReturningAZeroVector() {
        stubEmbeddings(500, "");
        EmbeddingPort provider = provider();

        assertThatThrownBy(() -> provider.embed("branch hours"))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("500");
    }

    @Test
    void aMalformedResponseBodyThrows() {
        server.createContext("/v1/embeddings", exchange -> respond(exchange, 200, "not json"));
        server.start();
        EmbeddingPort provider = provider();

        assertThatThrownBy(() -> provider.embed("branch hours")).isInstanceOf(IllegalStateException.class);
    }

    @Test
    void aBlankApiKeyThrowsWithoutEverCallingTheServer() {
        properties.setApiKey(" ");
        EmbeddingPort provider = provider();

        assertThatThrownBy(() -> provider.embed("branch hours"))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("api-key");
    }

    private OpenAiEmbeddingProvider provider() {
        return new OpenAiEmbeddingProvider(properties, objectMapper, HttpClient.newHttpClient());
    }

    private void stubEmbeddings(int status, String embeddingJson) {
        server.createContext("/v1/embeddings", exchange ->
                respond(exchange, status, status == 200 ? embeddingsBody(embeddingJson) : "error"));
        server.start();
    }

    private String embeddingsBody(String embeddingJson) {
        return "{\"data\":[{\"embedding\":" + embeddingJson + "}]}";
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

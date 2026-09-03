package com.holos.provider.mcp;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.Proxy;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.Future;
import java.util.concurrent.Semaphore;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import okhttp3.Call;
import okhttp3.MediaType;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;
import org.springframework.stereotype.Component;

/** Bounded Streamable HTTP POST transport. No cookies, proxies, redirects, or automatic retries. */
@Component
public class McpTransport {
    static final int MAX_BODY = 512 * 1024;
    private static final int MAX_REQUEST = 64 * 1024;
    private final ObjectMapper mapper;
    private final McpEndpointPolicy policy;
    private final OkHttpClient client;
    private final Semaphore inFlight = new Semaphore(16);
    private static final ThreadPoolExecutor DNS = new ThreadPoolExecutor(2, 4, 30, TimeUnit.SECONDS,
            new ArrayBlockingQueue<>(16), Thread.ofPlatform().daemon().name("mcp-dns-", 0).factory(),
            new ThreadPoolExecutor.AbortPolicy());

    public McpTransport(ObjectMapper mapper, McpEndpointPolicy policy) {
        this.mapper = mapper.copy();
        this.mapper.getFactory().setStreamReadConstraints(com.fasterxml.jackson.core.StreamReadConstraints.builder()
                .maxNestingDepth(64).maxStringLength(MAX_BODY).build());
        this.policy = policy;
        this.client = new OkHttpClient.Builder()
                .dns(host -> {
                    Future<java.util.List<java.net.InetAddress>> lookup;
                    try {
                        lookup = DNS.submit(() -> policy.resolvePublic(host));
                    } catch (java.util.concurrent.RejectedExecutionException exception) {
                        throw new java.net.UnknownHostException("MCP DNS capacity exceeded");
                    }
                    try {
                        return lookup.get(3, TimeUnit.SECONDS);
                    } catch (Exception exception) {
                        lookup.cancel(true);
                        if (exception instanceof InterruptedException) Thread.currentThread().interrupt();
                        throw new java.net.UnknownHostException("MCP DNS lookup refused or unavailable");
                    }
                })
                .proxy(Proxy.NO_PROXY)
                .followRedirects(false).followSslRedirects(false).retryOnConnectionFailure(false)
                .connectTimeout(Duration.ofSeconds(5)).readTimeout(Duration.ofSeconds(10))
                .writeTimeout(Duration.ofSeconds(5)).callTimeout(Duration.ofSeconds(10))
                .connectionPool(new okhttp3.ConnectionPool(0, 1, TimeUnit.SECONDS))
                .build();
    }

    public Reply exchange(String endpoint, String bearer, String sessionId, String protocolVersion,
                          ObjectNode message, Duration timeout) {
        URI uri = policy.validate(endpoint);
        if (!inFlight.tryAcquire()) throw new McpFailure("BUSY");
        try {
            return exchangeRaw(uri, bearer, sessionId, protocolVersion, message, timeout, client);
        } finally {
            inFlight.release();
        }
    }

    public void terminate(String endpoint, String bearer, String sessionId, String protocolVersion) {
        if (sessionId == null || !inFlight.tryAcquire()) return;
        try {
            Request.Builder request = new Request.Builder().url(policy.validate(endpoint).toString())
                    .header("Mcp-Session-Id", sessionId).delete();
            if (protocolVersion != null) request.header("MCP-Protocol-Version", protocolVersion);
            if (bearer != null) request.header("Authorization", "Bearer " + bearer);
            Call call = client.newCall(request.build());
            call.timeout().timeout(2, TimeUnit.SECONDS);
            try (Response ignored = call.execute()) { /* Session deletion is optional on the server. */ }
        } catch (IOException | RuntimeException ignored) {
            // Never retry an action or hide its result because optional session cleanup failed.
        } finally {
            inFlight.release();
        }
    }

    // Only tests in this package can use local HTTP; production always enters through exchange().
    Reply exchangeRaw(URI uri, String bearer, String sessionId, String protocolVersion,
                      ObjectNode message, Duration timeout, OkHttpClient http) {
        byte[] body;
        try {
            body = mapper.writeValueAsBytes(message);
        } catch (JsonProcessingException exception) {
            throw new McpFailure("INVALID_REQUEST");
        }
        if (body.length > MAX_REQUEST) throw new McpFailure("REQUEST_TOO_LARGE");
        Request.Builder request = new Request.Builder().url(uri.toString())
                .header("Accept", "application/json, text/event-stream")
                .header("User-Agent", "HolosMcp/1.0")
                .post(RequestBody.create(body, MediaType.get("application/json; charset=utf-8")));
        if (bearer != null) request.header("Authorization", "Bearer " + bearer);
        if (sessionId != null) request.header("Mcp-Session-Id", sessionId);
        if (protocolVersion != null) request.header("MCP-Protocol-Version", protocolVersion);
        Call call = http.newCall(request.build());
        call.timeout().timeout(Math.max(1, Math.min(10_000, timeout.toMillis())), TimeUnit.MILLISECONDS);
        try (Response response = call.execute()) {
            if (response.code() >= 300 && response.code() < 400) throw new McpFailure("REDIRECT_REFUSED");
            if (!response.isSuccessful()) throw new McpFailure("HTTP_" + response.code());
            String session = response.header("Mcp-Session-Id");
            if (session != null && (session.length() > 512 || !session.matches("[!-~]+"))) {
                throw new McpFailure("INVALID_SESSION_ID");
            }
            if (!message.has("id")) {
                if (response.code() != 202) throw new McpFailure("INVALID_NOTIFICATION_RESPONSE");
                return new Reply(null, session);
            }
            if (response.body() == null) throw new McpFailure("EMPTY_RESPONSE");
            if (response.body().contentLength() > MAX_BODY) throw new McpFailure("RESPONSE_TOO_LARGE");
            String type = response.header("Content-Type", "").split(";", 2)[0].trim();
            JsonNode result;
            try (InputStream input = response.body().byteStream()) {
                if (type.equalsIgnoreCase("application/json")) {
                    result = parse(readBounded(input));
                } else if (type.equalsIgnoreCase("text/event-stream")) {
                    result = readSse(input, message.get("id"));
                } else {
                    throw new McpFailure("UNSUPPORTED_CONTENT_TYPE");
                }
            }
            validateEnvelope(result, message.get("id"));
            return new Reply(result.get("result"), session);
        } catch (java.io.InterruptedIOException exception) {
            throw new McpFailure("TIMEOUT");
        } catch (IOException exception) {
            throw new McpFailure("TRANSPORT_FAILED");
        }
    }

    private byte[] readBounded(InputStream input) throws IOException {
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        byte[] buffer = new byte[4096];
        int count;
        while ((count = input.read(buffer)) != -1) {
            if (output.size() + count > MAX_BODY) throw new McpFailure("RESPONSE_TOO_LARGE");
            output.write(buffer, 0, count);
        }
        return output.toByteArray();
    }

    private JsonNode readSse(InputStream input, JsonNode id) throws IOException {
        ByteArrayOutputStream line = new ByteArrayOutputStream();
        StringBuilder data = new StringBuilder();
        int read;
        int total = 0;
        boolean previousCr = false;
        while ((read = input.read()) != -1) {
            if (++total > MAX_BODY) throw new McpFailure("RESPONSE_TOO_LARGE");
            if (read == '\n' && previousCr) { previousCr = false; continue; }
            previousCr = read == '\r';
            if (read != '\n' && read != '\r') { line.write(read); continue; }
            String value = line.toString(StandardCharsets.UTF_8);
            line.reset();
            if (value.isEmpty()) {
                if (!data.isEmpty() && !data.toString().isBlank()) {
                    JsonNode event = parse(data.toString().getBytes(StandardCharsets.UTF_8));
                    data.setLength(0);
                    if (event.has("id") && event.has("method")) throw new McpFailure("SERVER_REQUEST_UNSUPPORTED");
                    if (id.equals(event.get("id"))) return event;
                } else data.setLength(0);
            } else if (value.startsWith("data:")) {
                String field = value.substring(5);
                if (field.startsWith(" ")) field = field.substring(1);
                data.append(field).append('\n');
            }
        }
        throw new McpFailure("INCOMPLETE_STREAM");
    }

    private JsonNode parse(byte[] bytes) {
        try {
            JsonNode value = mapper.readTree(bytes);
            if (value == null || !value.isObject()) throw new McpFailure("INVALID_JSON_RPC");
            return value;
        } catch (IOException exception) {
            throw new McpFailure("INVALID_JSON_RPC");
        }
    }

    private void validateEnvelope(JsonNode value, JsonNode id) {
        if (!"2.0".equals(value.path("jsonrpc").asText()) || !id.equals(value.get("id"))
                || value.has("method") || value.has("error") == value.has("result")) {
            throw new McpFailure("INVALID_JSON_RPC");
        }
        if (value.has("error")) throw new McpFailure("REMOTE_RPC_ERROR");
        if (!value.path("result").isObject()) throw new McpFailure("INVALID_RESULT");
    }

    public record Reply(JsonNode result, String sessionId) {}
}

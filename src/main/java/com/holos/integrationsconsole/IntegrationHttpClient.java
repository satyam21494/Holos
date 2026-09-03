package com.holos.integrationsconsole;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.Map;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

@Component
public class IntegrationHttpClient {
    private final HttpClient client;
    private final IntegrationUrlPolicy urls;
    private final ObjectMapper mapper;

    @Autowired
    public IntegrationHttpClient(IntegrationUrlPolicy urls, ObjectMapper mapper) {
        this(urls, mapper, HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5))
                .followRedirects(HttpClient.Redirect.NEVER).build());
    }
    IntegrationHttpClient(IntegrationUrlPolicy urls, ObjectMapper mapper, HttpClient client) {
        this.urls = urls; this.mapper = mapper; this.client = client;
    }

    public int read(String url, Map<String, String> headers) {
        urls.validatePublic(url);
        HttpRequest.Builder request = HttpRequest.newBuilder(URI.create(url)).timeout(Duration.ofSeconds(10)).GET();
        headers.forEach(request::header);
        try {
            return client.send(request.build(), HttpResponse.BodyHandlers.discarding()).statusCode();
        } catch (IOException exception) {
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "Provider could not be reached");
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "Provider request interrupted");
        }
    }

    public JsonNode exchange(String endpoint, Map<String, String> form) {
        if (!java.util.Set.of("https://oauth2.googleapis.com/token", "https://login.salesforce.com/services/oauth2/token").contains(endpoint))
            throw new IllegalArgumentException("Unsupported OAuth token endpoint");
        urls.validatePublic(endpoint);
        String body = form.entrySet().stream().map(e -> encode(e.getKey()) + "=" + encode(e.getValue())).collect(java.util.stream.Collectors.joining("&"));
        HttpRequest request = HttpRequest.newBuilder(URI.create(endpoint)).timeout(Duration.ofSeconds(15))
                .header("Content-Type", "application/x-www-form-urlencoded")
                .POST(HttpRequest.BodyPublishers.ofString(body)).build();
        try {
            var response = client.send(request, HttpResponse.BodyHandlers.ofInputStream());
            try (var input = response.body()) {
                byte[] bytes = input.readNBytes(32769);
                if (response.statusCode() < 200 || response.statusCode() >= 300 || bytes.length > 32768)
                    throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "OAuth token exchange was rejected; restart authorization");
                JsonNode token = mapper.readTree(bytes);
                if (token == null || token.path("access_token").asText().isBlank() || token.path("access_token").asText().length() > 2800)
                    throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "OAuth provider returned an invalid token response");
                return token;
            }
        } catch (IOException exception) {
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "OAuth exchange failed; restart authorization");
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "OAuth exchange interrupted; restart authorization");
        }
    }

    static String encode(String text) { return java.net.URLEncoder.encode(text, java.nio.charset.StandardCharsets.UTF_8); }
}

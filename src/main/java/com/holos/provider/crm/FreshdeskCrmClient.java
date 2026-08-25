package com.holos.provider.crm;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.Map;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

/** Writes a redacted Holos interaction to Freshdesk as a private support ticket. */
@Component
public class FreshdeskCrmClient {

    private final ObjectMapper objectMapper;
    private final HttpClient httpClient;
    private final String baseUrl;

    @Autowired
    public FreshdeskCrmClient(ObjectMapper objectMapper) {
        this(objectMapper, null);
    }

    FreshdeskCrmClient(ObjectMapper objectMapper, String baseUrl) {
        this.objectMapper = objectMapper;
        this.baseUrl = baseUrl;
        this.httpClient = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build();
    }

    /**
     * Freshdesk's {@code POST /api/v2/tickets} takes the requester's identity as top-level fields
     * ({@code name}/{@code phone}/{@code email}), not a nested {@code requester} object — that shape
     * is Zendesk's, not Freshdesk's, and Freshdesk silently ignores unrecognized keys rather than
     * rejecting the request, so the earlier nested version would "succeed" while dropping the
     * customer's identity from every ticket it created. See the H3 finding in
     * {@code docs/post-pr60-production-readiness-review.md}.
     */
    public void sync(CrmConnection connection, CrmInteraction interaction) {
        String endpoint = resolveBaseUrl(connection) + "/api/v2/tickets";
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("subject", "Holos conversation: " + safe(interaction.customerName(), "Customer"));
        body.put("description", interaction.summary());
        body.put("priority", 2);
        body.put("status", 2);
        body.put("source", 1);
        body.put("name", safe(interaction.customerName(), "Customer"));
        body.put("phone", interaction.customerPhoneNumber());
        send(endpoint, body, connection);
    }

    private String resolveBaseUrl(CrmConnection connection) {
        if (baseUrl != null) {
            return baseUrl;
        }
        if (connection.getApiDomain() == null || connection.getApiDomain().isBlank()) {
            throw new IllegalArgumentException("Freshdesk apiDomain must be the tenant domain URL");
        }
        return connection.getApiDomain().replaceAll("/$", "");
    }

    private void send(String endpoint, Map<String, Object> body, CrmConnection connection) {
        try {
            String basic = Base64.getEncoder().encodeToString(
                    (connection.getAccessToken() + ":X").getBytes(StandardCharsets.UTF_8));
            HttpRequest request = HttpRequest.newBuilder(URI.create(endpoint))
                    .timeout(Duration.ofSeconds(20))
                    .header("Authorization", "Basic " + basic)
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(objectMapper.writeValueAsString(body)))
                    .build();
            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() < 200 || response.statusCode() >= 300) {
                throw new CrmApiException(response.statusCode(), "Freshdesk sync failed with HTTP " + response.statusCode());
            }
        } catch (IOException ex) {
            throw new IllegalStateException("Unable to call Freshdesk API", ex);
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Freshdesk API call interrupted", ex);
        }
    }

    private String safe(String value, String fallback) {
        return value == null || value.isBlank() ? fallback : value;
    }
}

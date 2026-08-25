package com.holos.provider.crm;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.Map;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

/** Writes a redacted Holos interaction to Zendesk as a support ticket. */
@Component
public class ZendeskCrmClient {

    private final ObjectMapper objectMapper;
    private final HttpClient httpClient;
    private final String baseUrl;

    @Autowired
    public ZendeskCrmClient(ObjectMapper objectMapper) {
        this(objectMapper, null);
    }

    ZendeskCrmClient(ObjectMapper objectMapper, String baseUrl) {
        this.objectMapper = objectMapper;
        this.baseUrl = baseUrl;
        this.httpClient = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build();
    }

    /**
     * Known, deliberate gap (M7 in {@code docs/post-pr60-production-readiness-review.md}): the
     * inline {@code requester} object below sends {@code phone} with no {@code email}.
     * {@link CrmInteraction} carries no email field to send even if this were changed — Zendesk's
     * standard ticket-requester path typically expects {@code name}+{@code email}, and phone-only
     * requester creation generally needs Talk/Text channel provisioning on the tenant's own Zendesk
     * account, which this codebase cannot verify or configure on their behalf. Left unchanged
     * rather than guessed at, since a live/sandbox Zendesk instance is the only way to confirm the
     * actual behavior — a plausible failure mode is a real one, but not a confirmed bug, and
     * "fixing" it without that verification risks trading a real gap for a different, equally
     * unverified one.
     */
    public void sync(CrmConnection connection, CrmInteraction interaction) {
        String endpoint = resolveBaseUrl(connection) + "/api/v2/tickets.json";
        Map<String, Object> comment = Map.of("body", interaction.summary(), "public", false);
        Map<String, Object> ticket = new LinkedHashMap<>();
        ticket.put("subject", "Holos conversation: " + safe(interaction.customerName(), "Customer"));
        ticket.put("comment", comment);
        ticket.put("requester", Map.of(
                "name", safe(interaction.customerName(), "Customer"),
                "phone", interaction.customerPhoneNumber()));
        send(endpoint, Map.of("ticket", ticket), connection);
    }

    private String resolveBaseUrl(CrmConnection connection) {
        if (baseUrl != null) {
            return baseUrl;
        }
        if (connection.getApiDomain() == null || connection.getApiDomain().isBlank()) {
            throw new IllegalArgumentException("Zendesk apiDomain must be the tenant subdomain URL");
        }
        return connection.getApiDomain().replaceAll("/$", "");
    }

    private void send(String endpoint, Map<String, Object> body, CrmConnection connection) {
        try {
            HttpRequest request = HttpRequest.newBuilder(URI.create(endpoint))
                    .timeout(Duration.ofSeconds(20))
                    .header("Authorization", "Bearer " + connection.getAccessToken())
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(objectMapper.writeValueAsString(body)))
                    .build();
            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() < 200 || response.statusCode() >= 300) {
                throw new CrmApiException(response.statusCode(), "Zendesk sync failed with HTTP " + response.statusCode());
            }
        } catch (IOException ex) {
            throw new IllegalStateException("Unable to call Zendesk API", ex);
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Zendesk API call interrupted", ex);
        }
    }

    private String safe(String value, String fallback) {
        return value == null || value.isBlank() ? fallback : value;
    }
}

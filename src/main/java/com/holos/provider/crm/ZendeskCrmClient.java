package com.holos.provider.crm;

import com.fasterxml.jackson.databind.JsonNode;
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

/**
 * Writes a redacted Holos interaction to Zendesk as a support ticket.
 *
 * <p>Previously an open, named gap (M7 in {@code docs/post-pr60-production-readiness-review.md}):
 * an inline {@code requester} object sending {@code phone} with no {@code email}, unverified
 * against a live/sandbox instance. Resolved by reading Zendesk's own developer docs directly
 * (developer.zendesk.com) rather than guessing further — two real findings closed it:
 *
 * <ol>
 *   <li>The ticket-creation {@code requester} object's own documented shape is {@code {name, email}}
 *       — {@code phone} is not a documented field there at all, confirming the original gap's
 *       suspicion was correct, not paranoid.
 *   <li>{@code POST /api/v2/users/create_or_update} — Zendesk's real upsert endpoint — matches an
 *       existing user "by e-mail address or external ID" only; there is no phone-based match, so a
 *       tenant's repeat callers could never reliably resolve to the same Zendesk end user by phone
 *       alone, the same way every other {@link CrmSyncPort} implementation in this codebase does.
 * </ol>
 *
 * <p>The fix: use {@code external_id} (a free-form, tenant-settable matching key Zendesk's own docs
 * confirm {@code create_or_update} matches on) set to the customer's phone number — the same "no
 * native phone match, so key off a field the platform lets us own" shape
 * {@link SalesforceCrmClient} already uses via a custom External ID field, just using Zendesk's
 * built-in {@code external_id} instead of a tenant-provisioned custom field. The upserted user's
 * real {@code id} is then passed as the ticket's {@code requester_id} — confirmed a real, documented,
 * optional integer field on the ticket JSON format — sidestepping the original inline-{@code
 * requester}-with-phone ambiguity entirely rather than continuing to guess at it.
 */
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

    public void sync(CrmConnection connection, CrmInteraction interaction) {
        long requesterId = upsertRequester(connection, interaction);
        createTicket(connection, interaction, requesterId);
    }

    private long upsertRequester(CrmConnection connection, CrmInteraction interaction) {
        String endpoint = resolveBaseUrl(connection) + "/api/v2/users/create_or_update";
        Map<String, Object> user = new LinkedHashMap<>();
        user.put("name", safe(interaction.customerName(), "Customer"));
        user.put("phone", interaction.customerPhoneNumber());
        // Zendesk's own docs: create_or_update matches an existing user "by e-mail address or
        // external ID" -- no phone match -- so external_id is what makes the *same* caller resolve
        // to the *same* Zendesk end user across repeat interactions, not a fresh one each time.
        user.put("external_id", interaction.customerPhoneNumber());

        JsonNode json = send(endpoint, Map.of("user", user), connection);
        return json.path("user").path("id").asLong();
    }

    private void createTicket(CrmConnection connection, CrmInteraction interaction, long requesterId) {
        String endpoint = resolveBaseUrl(connection) + "/api/v2/tickets.json";
        Map<String, Object> comment = Map.of("body", interaction.summary(), "public", false);
        Map<String, Object> ticket = new LinkedHashMap<>();
        ticket.put("subject", "Holos conversation: " + safe(interaction.customerName(), "Customer"));
        ticket.put("comment", comment);
        ticket.put("requester_id", requesterId);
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

    private JsonNode send(String endpoint, Map<String, Object> body, CrmConnection connection) {
        try {
            HttpRequest request = HttpRequest.newBuilder(URI.create(endpoint))
                    .timeout(Duration.ofSeconds(20))
                    .header("Authorization", "Bearer " + connection.getAccessToken())
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(objectMapper.writeValueAsString(body)))
                    .build();
            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() < 200 || response.statusCode() >= 300) {
                throw new CrmApiException(response.statusCode(), errorMessage(response.statusCode(), response.body()));
            }
            return objectMapper.readTree(response.body());
        } catch (IOException ex) {
            throw new IllegalStateException("Unable to call Zendesk API", ex);
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Zendesk API call interrupted", ex);
        }
    }

    private String errorMessage(int statusCode, String body) {
        try {
            JsonNode json = objectMapper.readTree(body);
            String message = json.path("error").asText(json.path("description").asText(""));
            if (!message.isBlank()) {
                return "Zendesk sync failed: " + message;
            }
        } catch (IOException ignored) {
            // Fall through to a generic message; do not include raw provider responses in logs.
        }
        return "Zendesk sync failed with HTTP " + statusCode;
    }

    private String safe(String value, String fallback) {
        return value == null || value.isBlank() ? fallback : value;
    }
}

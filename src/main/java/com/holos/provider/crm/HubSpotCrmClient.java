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
import java.util.List;
import java.util.Map;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

/**
 * HubSpot's real CRM API — search-then-create-or-update against {@code /crm/v3/objects/contacts}
 * (one leg of the Global side of {@link TenantRoutedCrmSyncPort}, alongside
 * {@link SalesforceCrmClient}).
 *
 * <p>Deliberately not HubSpot's own {@code contacts/batch/upsert} + {@code idProperty: "phone"}
 * endpoint, despite that being the more obvious "upsert" call — confirmed by reading HubSpot's own
 * docs that {@code idProperty} only works on a property the tenant's own HubSpot portal admin has
 * separately marked as unique first (HubSpot rejects the call otherwise). That's a real
 * prerequisite beyond an access token — exactly what a tenant bringing only their own token should
 * never have to do. The CRM Search API has no such requirement (confirmed against its own docs:
 * {@code phone} is filterable with no uniqueness constraint), so this client searches by
 * {@code phone} first, then creates or updates by the real contact id search returns —
 * {@code POST /crm/v3/objects/contacts} to create, {@code PATCH /crm/v3/objects/contacts/{id}} to
 * update, both HubSpot's standard single-object endpoints.
 */
@Component
public class HubSpotCrmClient {

    private static final String BASE_URL = "https://api.hubapi.com";
    private static final int NOTE_TO_CONTACT_ASSOCIATION_TYPE_ID = 202;

    private final ObjectMapper objectMapper;
    private final HttpClient httpClient;
    private final String baseUrl;

    @Autowired
    public HubSpotCrmClient(ObjectMapper objectMapper) {
        this(objectMapper, BASE_URL);
    }

    /** Package-private: lets tests point this at a real local {@code HttpServer} instead of the
     * real HubSpot API, the same discipline every other HTTP client in this codebase follows. */
    HubSpotCrmClient(ObjectMapper objectMapper, String baseUrl) {
        this.objectMapper = objectMapper;
        this.baseUrl = baseUrl;
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(10))
                .build();
    }

    public void sync(CrmConnection connection, CrmInteraction interaction) {
        String contactId = upsertContact(connection, interaction);
        addNote(connection, contactId, interaction);
    }

    private String upsertContact(CrmConnection connection, CrmInteraction interaction) {
        Map<String, Object> properties = new LinkedHashMap<>();
        properties.put("phone", interaction.customerPhoneNumber());
        if (interaction.customerName() != null && !interaction.customerName().isBlank()) {
            properties.put("firstname", interaction.customerName());
        }

        String existingId = searchContact(connection, interaction);
        if (existingId != null) {
            send(baseUrl + "/crm/v3/objects/contacts/" + existingId, "PATCH",
                    Map.of("properties", properties), connection);
            return existingId;
        }

        JsonNode json = send(baseUrl + "/crm/v3/objects/contacts", "POST",
                Map.of("properties", properties), connection);
        return json.path("id").asText();
    }

    private String searchContact(CrmConnection connection, CrmInteraction interaction) {
        String endpoint = baseUrl + "/crm/v3/objects/contacts/search";
        Map<String, Object> filter = Map.of(
                "propertyName", "phone", "operator", "EQ", "value", interaction.customerPhoneNumber());
        Map<String, Object> body = Map.of("filterGroups", List.of(Map.of("filters", List.of(filter))));

        JsonNode json = send(endpoint, "POST", body, connection);
        JsonNode results = json.path("results");
        return results.isArray() && !results.isEmpty() ? results.get(0).path("id").asText() : null;
    }

    private void addNote(CrmConnection connection, String contactId, CrmInteraction interaction) {
        String endpoint = baseUrl + "/crm/v3/objects/notes";

        Map<String, Object> properties = new LinkedHashMap<>();
        properties.put("hs_timestamp", interaction.occurredAt().toString());
        properties.put("hs_note_body", interaction.summary());

        Map<String, Object> association = Map.of(
                "to", Map.of("id", contactId),
                "types", List.of(Map.of(
                        "associationCategory", "HUBSPOT_DEFINED",
                        "associationTypeId", NOTE_TO_CONTACT_ASSOCIATION_TYPE_ID
                ))
        );

        Map<String, Object> body = new LinkedHashMap<>();
        body.put("properties", properties);
        body.put("associations", List.of(association));

        send(endpoint, "POST", body, connection);
    }

    private JsonNode send(String endpoint, String method, Map<String, Object> body, CrmConnection connection) {
        try {
            String requestBody = objectMapper.writeValueAsString(body);
            HttpRequest.Builder builder = HttpRequest.newBuilder(URI.create(endpoint))
                    .timeout(Duration.ofSeconds(20))
                    .header("Authorization", "Bearer " + connection.getAccessToken())
                    .header("Content-Type", "application/json");
            builder = switch (method) {
                case "PATCH" -> builder.method("PATCH", HttpRequest.BodyPublishers.ofString(requestBody));
                default -> builder.POST(HttpRequest.BodyPublishers.ofString(requestBody));
            };

            HttpResponse<String> response = httpClient.send(builder.build(), HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() < 200 || response.statusCode() >= 300) {
                throw new CrmApiException(response.statusCode(), errorMessage(response.statusCode(), response.body()));
            }
            return objectMapper.readTree(response.body());
        } catch (IOException ex) {
            throw new IllegalStateException("Unable to call HubSpot API", ex);
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("HubSpot API call interrupted", ex);
        }
    }

    private String errorMessage(int statusCode, String body) {
        try {
            JsonNode json = objectMapper.readTree(body);
            String message = json.path("message").asText("");
            if (!message.isBlank()) {
                return "HubSpot sync failed: " + message;
            }
        } catch (IOException ignored) {
            // Fall through to a generic message; do not include raw provider responses in logs.
        }
        return "HubSpot sync failed with HTTP " + statusCode;
    }
}

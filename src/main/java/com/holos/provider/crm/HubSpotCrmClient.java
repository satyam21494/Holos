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
 * HubSpot's real CRM API — {@code POST /crm/v3/objects/contacts/batch/upsert} (one leg of the
 * Global side of {@link TenantRoutedCrmSyncPort}, alongside {@link SalesforceCrmClient}). Matches
 * on {@code idProperty: "phone"} — confirmed against HubSpot's own published API reference that
 * {@code idProperty} accepts any unique property, not only {@code email}.
 *
 * <p><b>A real, named prerequisite, not silently assumed.</b> HubSpot's {@code phone} property is
 * not unique by default; matching on it via {@code idProperty} requires the tenant's own HubSpot
 * portal admin to have marked it (or a custom phone field) as a unique property first. Without
 * that, HubSpot rejects the upsert rather than silently creating duplicate contacts — an honest
 * failure this client does not attempt to route around.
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
        String endpoint = baseUrl + "/crm/v3/objects/contacts/batch/upsert";

        Map<String, Object> properties = new LinkedHashMap<>();
        properties.put("phone", interaction.customerPhoneNumber());
        if (interaction.customerName() != null && !interaction.customerName().isBlank()) {
            properties.put("firstname", interaction.customerName());
        }

        Map<String, Object> input = new LinkedHashMap<>();
        input.put("id", interaction.customerPhoneNumber());
        input.put("idProperty", "phone");
        input.put("properties", properties);

        Map<String, Object> body = Map.of("inputs", List.of(input));

        JsonNode json = send(endpoint, body, connection);
        return json.path("results").path(0).path("id").asText();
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

        send(endpoint, body, connection);
    }

    private JsonNode send(String endpoint, Map<String, Object> body, CrmConnection connection) {
        try {
            String requestBody = objectMapper.writeValueAsString(body);
            HttpRequest request = HttpRequest.newBuilder(URI.create(endpoint))
                    .timeout(Duration.ofSeconds(20))
                    .header("Authorization", "Bearer " + connection.getAccessToken())
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(requestBody))
                    .build();

            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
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

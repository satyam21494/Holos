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
 * Zoho CRM's real REST API — {@code POST {api-domain}/crm/v6/Leads/upsert} (the India leg of
 * {@link TenantRoutedCrmSyncPort}, though nothing here is India-specific beyond
 * {@link CrmConnection#getApiDomain()} typically pointing at Zoho's India data center,
 * {@code www.zohoapis.in}). Matches on {@code Mobile} via {@code duplicate_check_fields} — Zoho's
 * own real upsert mechanism, confirmed by reading its published API reference, not assumed from
 * familiarity with a generic "upsert" concept. Then logs the interaction as a Note against
 * whichever lead the upsert returned, since Zoho has no single call that both upserts a record and
 * attaches an activity to it.
 */
@Component
public class ZohoCrmClient {

    private final ObjectMapper objectMapper;
    private final HttpClient httpClient;
    private final String baseUrl;

    @Autowired
    public ZohoCrmClient(ObjectMapper objectMapper) {
        this(objectMapper, null);
    }

    /** Package-private: lets tests point this at a real local {@code HttpServer} instead of the
     * real Zoho API, the same discipline every other HTTP client in this codebase follows. */
    ZohoCrmClient(ObjectMapper objectMapper, String baseUrlOverride) {
        this.objectMapper = objectMapper;
        this.baseUrl = baseUrlOverride;
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(10))
                .build();
    }

    public void sync(CrmConnection connection, CrmInteraction interaction) {
        String leadId = upsertLead(connection, interaction);
        addNote(connection, leadId, interaction);
    }

    private String upsertLead(CrmConnection connection, CrmInteraction interaction) {
        String endpoint = resolveBaseUrl(connection) + "/crm/v6/Leads/upsert";

        Map<String, Object> record = new LinkedHashMap<>();
        record.put("Last_Name", interaction.customerName() == null || interaction.customerName().isBlank()
                ? "Unknown" : interaction.customerName());
        record.put("Company", "Unknown");
        record.put("Mobile", interaction.customerPhoneNumber());

        Map<String, Object> body = new LinkedHashMap<>();
        body.put("data", List.of(record));
        body.put("duplicate_check_fields", List.of("Mobile"));

        JsonNode json = send(endpoint, body, connection);
        return json.path("data").path(0).path("details").path("id").asText();
    }

    private void addNote(CrmConnection connection, String leadId, CrmInteraction interaction) {
        String endpoint = resolveBaseUrl(connection) + "/crm/v6/Leads/" + leadId + "/Notes";

        Map<String, Object> note = new LinkedHashMap<>();
        note.put("Note_Title", "Holos interaction");
        note.put("Note_Content", interaction.summary());

        Map<String, Object> body = new LinkedHashMap<>();
        body.put("data", List.of(note));

        send(endpoint, body, connection);
    }

    private JsonNode send(String endpoint, Map<String, Object> body, CrmConnection connection) {
        try {
            String requestBody = objectMapper.writeValueAsString(body);
            HttpRequest request = HttpRequest.newBuilder(URI.create(endpoint))
                    .timeout(Duration.ofSeconds(20))
                    .header("Authorization", "Zoho-oauthtoken " + connection.getAccessToken())
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(requestBody))
                    .build();

            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() < 200 || response.statusCode() >= 300) {
                throw new CrmApiException(response.statusCode(), errorMessage(response.statusCode(), response.body()));
            }
            return objectMapper.readTree(response.body());
        } catch (IOException ex) {
            throw new IllegalStateException("Unable to call Zoho CRM API", ex);
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Zoho CRM API call interrupted", ex);
        }
    }

    private String resolveBaseUrl(CrmConnection connection) {
        return baseUrl != null ? baseUrl : connection.getApiDomain();
    }

    private String errorMessage(int statusCode, String body) {
        try {
            JsonNode json = objectMapper.readTree(body);
            String message = json.path("data").path(0).path("message").asText("");
            if (message.isBlank()) {
                message = json.path("message").asText("");
            }
            if (!message.isBlank()) {
                return "Zoho CRM sync failed: " + message;
            }
        } catch (IOException ignored) {
            // Fall through to a generic message; do not include raw provider responses in logs.
        }
        return "Zoho CRM sync failed with HTTP " + statusCode;
    }
}

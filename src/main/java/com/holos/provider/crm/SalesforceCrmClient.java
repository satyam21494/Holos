package com.holos.provider.crm;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.Map;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

/**
 * Salesforce's real REST API — {@code PATCH /services/data/v{version}/sobjects/Lead/{externalIdField}/{externalIdValue}}
 * (the other Global leg of {@link TenantRoutedCrmSyncPort}, alongside {@link HubSpotCrmClient}).
 *
 * <p><b>A real, named prerequisite, not silently assumed.</b> Salesforce's "sObject Rows by
 * External ID" upsert resource has no built-in phone-number match the way Zoho's
 * {@code duplicate_check_fields} or LeadSquared's default matching do — it upserts strictly by a
 * custom field the org admin has already created and marked "External ID" (e.g.
 * {@code Phone_Number__c}), confirmed against Salesforce's own published REST API reference.
 * {@link CrmConnection#getSecondaryCredential()} must name that field's real API name; there is no
 * safe default to fall back to, since Salesforce ships no such field out of the box.
 */
@Component
public class SalesforceCrmClient {

    private static final String API_VERSION = "v59.0";

    private final ObjectMapper objectMapper;
    private final HttpClient httpClient;
    private final String baseUrlOverride;

    @Autowired
    public SalesforceCrmClient(ObjectMapper objectMapper) {
        this(objectMapper, null);
    }

    /** Package-private: lets tests point this at a real local {@code HttpServer} instead of the
     * real Salesforce API, the same discipline every other HTTP client in this codebase follows. */
    SalesforceCrmClient(ObjectMapper objectMapper, String baseUrlOverride) {
        this.objectMapper = objectMapper;
        this.baseUrlOverride = baseUrlOverride;
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(10))
                .build();
    }

    public void sync(CrmConnection connection, CrmInteraction interaction) {
        String leadId = upsertLead(httpClient, connection, interaction);
        logTask(httpClient, connection, leadId, interaction);
    }

    private String upsertLead(HttpClient client, CrmConnection connection, CrmInteraction interaction) {
        String externalIdField = connection.getSecondaryCredential();
        String endpoint = "%s/services/data/%s/sobjects/Lead/%s/%s".formatted(
                resolveBaseUrl(connection), API_VERSION, externalIdField, encode(interaction.customerPhoneNumber()));

        Map<String, Object> record = new LinkedHashMap<>();
        record.put("LastName", interaction.customerName() == null || interaction.customerName().isBlank()
                ? "Unknown" : interaction.customerName());
        record.put("Company", "Unknown");
        record.put("Phone", interaction.customerPhoneNumber());

        HttpResponse<String> response = send(client, "PATCH", endpoint, record, connection);
        if (response.statusCode() == 204) {
            // Update: Salesforce returns no body, so the lead id has to come from a follow-up
            // lookup by the same external id -- the one extra call this shape requires.
            return lookupLeadId(client, connection, externalIdField, interaction);
        }
        try {
            return objectMapper.readTree(response.body()).path("id").asText();
        } catch (IOException ex) {
            throw new IllegalStateException("Unable to parse Salesforce upsert response", ex);
        }
    }

    private String lookupLeadId(HttpClient client, CrmConnection connection, String externalIdField, CrmInteraction interaction) {
        String endpoint = "%s/services/data/%s/sobjects/Lead/%s/%s".formatted(
                resolveBaseUrl(connection), API_VERSION, externalIdField, encode(interaction.customerPhoneNumber()));
        HttpResponse<String> response = send(client, "GET", endpoint, null, connection);
        try {
            return objectMapper.readTree(response.body()).path("Id").asText();
        } catch (IOException ex) {
            throw new IllegalStateException("Unable to parse Salesforce lookup response", ex);
        }
    }

    private void logTask(HttpClient client, CrmConnection connection, String leadId, CrmInteraction interaction) {
        String endpoint = "%s/services/data/%s/sobjects/Task".formatted(resolveBaseUrl(connection), API_VERSION);

        Map<String, Object> task = new LinkedHashMap<>();
        task.put("Subject", "Holos interaction");
        task.put("Description", interaction.summary());
        task.put("WhoId", leadId);
        task.put("Status", "Completed");

        send(client, "POST", endpoint, task, connection);
    }

    private HttpResponse<String> send(
            HttpClient client, String method, String endpoint, Map<String, Object> body, CrmConnection connection
    ) {
        try {
            HttpRequest.Builder builder = HttpRequest.newBuilder(URI.create(endpoint))
                    .timeout(Duration.ofSeconds(20))
                    .header("Authorization", "Bearer " + connection.getAccessToken())
                    .header("Content-Type", "application/json");
            builder = switch (method) {
                case "PATCH" -> builder.method("PATCH", HttpRequest.BodyPublishers.ofString(objectMapper.writeValueAsString(body)));
                case "POST" -> builder.POST(HttpRequest.BodyPublishers.ofString(objectMapper.writeValueAsString(body)));
                default -> builder.GET();
            };
            HttpResponse<String> response = client.send(builder.build(), HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() < 200 || response.statusCode() >= 300) {
                throw new CrmApiException(response.statusCode(), errorMessage(response.statusCode(), response.body()));
            }
            return response;
        } catch (IOException ex) {
            throw new IllegalStateException("Unable to call Salesforce API", ex);
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Salesforce API call interrupted", ex);
        }
    }

    private String resolveBaseUrl(CrmConnection connection) {
        return baseUrlOverride != null ? baseUrlOverride : connection.getApiDomain();
    }

    private String encode(String value) {
        return URLEncoder.encode(value == null ? "" : value, StandardCharsets.UTF_8);
    }

    private String errorMessage(int statusCode, String body) {
        try {
            JsonNode json = objectMapper.readTree(body);
            JsonNode first = json.isArray() && json.size() > 0 ? json.get(0) : json;
            String message = first.path("message").asText("");
            if (!message.isBlank()) {
                return "Salesforce sync failed: " + message;
            }
        } catch (IOException ignored) {
            // Fall through to a generic message; do not include raw provider responses in logs.
        }
        return "Salesforce sync failed with HTTP " + statusCode;
    }
}

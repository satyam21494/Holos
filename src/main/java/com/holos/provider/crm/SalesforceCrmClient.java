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
 * Salesforce's real REST API — SOQL-query-then-create-or-update against
 * {@code /services/data/v{version}/sobjects/Lead} (the other Global leg of
 * {@link TenantRoutedCrmSyncPort}, alongside {@link HubSpotCrmClient}).
 *
 * <p>Deliberately not Salesforce's "sObject Rows by External ID" upsert resource, despite that
 * being the more obvious "upsert" call — confirmed by reading Salesforce's own docs that it has no
 * built-in phone-number match; it upserts strictly by a custom field the tenant's own org admin
 * would have to create and mark "External ID" first (e.g. {@code Phone_Number__c}), since
 * Salesforce ships no such field out of the box. That's a real prerequisite beyond an access
 * token — exactly what a tenant bringing only their own token should never have to do. Standard
 * SOQL has no such requirement: {@code Phone} is a real standard field on every Lead, queryable via
 * the ordinary {@code /services/data/v{version}/query} resource with no org-side setup at all. So
 * this client queries {@code SELECT Id FROM Lead WHERE Phone = '...'} first, then creates or
 * updates by the real record id the query returns — {@code POST .../sobjects/Lead} to create,
 * {@code PATCH .../sobjects/Lead/{id}} to update, both Salesforce's standard single-object
 * endpoints, both confirmed against Salesforce's own published REST API reference.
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
        String existingId = queryLeadIdByPhone(client, connection, interaction);

        Map<String, Object> record = new LinkedHashMap<>();
        record.put("LastName", interaction.customerName() == null || interaction.customerName().isBlank()
                ? "Unknown" : interaction.customerName());
        record.put("Company", "Unknown");
        record.put("Phone", interaction.customerPhoneNumber());

        if (existingId != null) {
            String endpoint = "%s/services/data/%s/sobjects/Lead/%s"
                    .formatted(resolveBaseUrl(connection), API_VERSION, existingId);
            send(client, "PATCH", endpoint, record, connection);
            return existingId;
        }

        String endpoint = "%s/services/data/%s/sobjects/Lead".formatted(resolveBaseUrl(connection), API_VERSION);
        HttpResponse<String> response = send(client, "POST", endpoint, record, connection);
        try {
            return objectMapper.readTree(response.body()).path("id").asText();
        } catch (IOException ex) {
            throw new IllegalStateException("Unable to parse Salesforce create response", ex);
        }
    }

    private String queryLeadIdByPhone(HttpClient client, CrmConnection connection, CrmInteraction interaction) {
        String soql = "SELECT Id FROM Lead WHERE Phone = '%s' LIMIT 1".formatted(escapeSoql(interaction.customerPhoneNumber()));
        String endpoint = "%s/services/data/%s/query?q=%s"
                .formatted(resolveBaseUrl(connection), API_VERSION, encode(soql));
        HttpResponse<String> response = send(client, "GET", endpoint, null, connection);
        try {
            JsonNode json = objectMapper.readTree(response.body());
            JsonNode records = json.path("records");
            return records.isArray() && !records.isEmpty() ? records.get(0).path("Id").asText() : null;
        } catch (IOException ex) {
            throw new IllegalStateException("Unable to parse Salesforce query response", ex);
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

    /** SOQL string literals escape a single quote as {@code \'} — the customer phone number is the
     * only caller-influenced value ever interpolated into a SOQL string here. */
    private String escapeSoql(String value) {
        return value == null ? "" : value.replace("\\", "\\\\").replace("'", "\\'");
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

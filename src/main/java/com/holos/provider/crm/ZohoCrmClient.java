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
import java.util.List;
import java.util.Map;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

/**
 * Zoho CRM's real REST API — search-then-create-or-update against {@code {api-domain}/crm/v6/Leads}
 * (the India leg of {@link TenantRoutedCrmSyncPort}, though nothing here is India-specific beyond
 * {@link CrmConnection#getApiDomain()} typically pointing at Zoho's India data center,
 * {@code www.zohoapis.in}).
 *
 * <p>Deliberately not Zoho's own {@code Leads/upsert} + {@code duplicate_check_fields} endpoint,
 * despite that being the more obvious "upsert" call — confirmed by reading Zoho's own docs that
 * {@code duplicate_check_fields} only accepts system-defined fields (like {@code Email}, which
 * {@link CrmInteraction} has no field for) or fields the tenant's own Zoho admin has separately
 * marked "Do not allow duplicate values" first. That's a real prerequisite beyond an access token —
 * exactly what a tenant bringing only their own token should never have to do. The
 * {@code Leads/search} API has no such requirement (confirmed against its own docs: any field is
 * searchable, none need to be pre-marked unique), so this client searches by {@code Mobile} first,
 * then creates or updates by the real record id search returns — {@code POST /crm/v6/Leads} to
 * create, {@code PUT /crm/v6/Leads/{id}} to update, both confirmed against Zoho's own published
 * reference. Then logs the interaction as a Note against whichever lead id resulted, since Zoho has
 * no single call that both upserts a record and attaches an activity to it.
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
        String existingId = searchLead(connection, interaction);

        Map<String, Object> record = new LinkedHashMap<>();
        record.put("Last_Name", interaction.customerName() == null || interaction.customerName().isBlank()
                ? "Unknown" : interaction.customerName());
        record.put("Company", "Unknown");
        record.put("Mobile", interaction.customerPhoneNumber());
        Map<String, Object> body = Map.of("data", List.of(record));

        if (existingId != null) {
            send("PUT", resolveBaseUrl(connection) + "/crm/v6/Leads/" + existingId, body, connection);
            return existingId;
        }
        JsonNode json = send("POST", resolveBaseUrl(connection) + "/crm/v6/Leads", body, connection);
        return json.path("data").path(0).path("details").path("id").asText();
    }

    /** Zoho's own docs: a search can return either {@code 200} with an empty {@code data} array or
     * a bare {@code 204 No Content} for zero matches (the same status Zoho's docs also describe for
     * an indexing-delay race right after a create/edit) — both are handled as "no existing lead,"
     * not an error. */
    private String searchLead(CrmConnection connection, CrmInteraction interaction) {
        String endpoint = "%s/crm/v6/Leads/search?criteria=(Mobile:equals:%s)"
                .formatted(resolveBaseUrl(connection), encode(interaction.customerPhoneNumber()));
        HttpResponse<String> response = sendRaw("GET", endpoint, null, connection);
        if (response.statusCode() == 204 || response.body() == null || response.body().isBlank()) {
            return null;
        }
        try {
            JsonNode data = objectMapper.readTree(response.body()).path("data");
            return data.isArray() && !data.isEmpty() ? data.get(0).path("id").asText() : null;
        } catch (IOException ex) {
            throw new IllegalStateException("Unable to parse Zoho search response", ex);
        }
    }

    private void addNote(CrmConnection connection, String leadId, CrmInteraction interaction) {
        String endpoint = resolveBaseUrl(connection) + "/crm/v6/Leads/" + leadId + "/Notes";

        Map<String, Object> note = new LinkedHashMap<>();
        note.put("Note_Title", "Holos interaction");
        note.put("Note_Content", interaction.summary());

        Map<String, Object> body = Map.of("data", List.of(note));

        send("POST", endpoint, body, connection);
    }

    private JsonNode send(String method, String endpoint, Map<String, Object> body, CrmConnection connection) {
        HttpResponse<String> response = sendRaw(method, endpoint, body, connection);
        try {
            return objectMapper.readTree(response.body());
        } catch (IOException ex) {
            throw new IllegalStateException("Unable to parse Zoho CRM response", ex);
        }
    }

    private HttpResponse<String> sendRaw(
            String method, String endpoint, Map<String, Object> body, CrmConnection connection
    ) {
        try {
            HttpRequest.Builder builder = HttpRequest.newBuilder(URI.create(endpoint))
                    .timeout(Duration.ofSeconds(20))
                    .header("Authorization", "Zoho-oauthtoken " + connection.getAccessToken())
                    .header("Content-Type", "application/json");
            builder = switch (method) {
                case "POST" -> builder.POST(HttpRequest.BodyPublishers.ofString(objectMapper.writeValueAsString(body)));
                case "PUT" -> builder.PUT(HttpRequest.BodyPublishers.ofString(objectMapper.writeValueAsString(body)));
                default -> builder.GET();
            };

            HttpResponse<String> response = httpClient.send(builder.build(), HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() < 200 || response.statusCode() >= 300) {
                throw new CrmApiException(response.statusCode(), errorMessage(response.statusCode(), response.body()));
            }
            return response;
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

    private String encode(String value) {
        return URLEncoder.encode(value == null ? "" : value, StandardCharsets.UTF_8);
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

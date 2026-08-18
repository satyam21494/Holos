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
 * LeadSquared's real REST API — {@code POST {api-domain}/v2/LeadManagement.svc/Lead.CreateOrUpdate},
 * accessKey/secretKey as query parameters (the India leg of {@link TenantRoutedCrmSyncPort}
 * alongside {@link ZohoCrmClient}). Phone and email are LeadSquared's own default match fields for
 * this endpoint — no explicit {@code duplicate_check_fields}-style parameter needed, confirmed by
 * reading LeadSquared's published API reference.
 *
 * <p><b>Activity logging is a real, named gap in this slice, not an oversight.</b> LeadSquared
 * documents a combined "Create a Lead and Activity" endpoint, but its exact request contract could
 * not be confirmed against a live source before writing this client — fabricating a plausible-
 * looking shape would risk silently sending malformed requests to a real account. This client
 * upserts the lead only; logging the interaction as an activity is deferred, real work, not
 * pretended to be covered here.
 */
@Component
public class LeadSquaredCrmClient {

    private final ObjectMapper objectMapper;
    private final HttpClient httpClient;
    private final String baseUrl;

    @Autowired
    public LeadSquaredCrmClient(ObjectMapper objectMapper) {
        this(objectMapper, null);
    }

    /** Package-private: lets tests point this at a real local {@code HttpServer} instead of the
     * real LeadSquared API, the same discipline every other HTTP client in this codebase
     * follows. */
    LeadSquaredCrmClient(ObjectMapper objectMapper, String baseUrlOverride) {
        this.objectMapper = objectMapper;
        this.baseUrl = baseUrlOverride;
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(10))
                .build();
    }

    public void sync(CrmConnection connection, CrmInteraction interaction) {
        String endpoint = "%s/v2/LeadManagement.svc/Lead.CreateOrUpdate?accessKey=%s&secretKey=%s"
                .formatted(
                        resolveBaseUrl(connection),
                        encode(connection.getAccessToken()),
                        encode(connection.getSecondaryCredential())
                );

        List<Map<String, String>> attributes = List.of(
                attribute("Phone", interaction.customerPhoneNumber()),
                attribute("FirstName", interaction.customerName() == null || interaction.customerName().isBlank()
                        ? "Unknown" : interaction.customerName())
        );

        try {
            String requestBody = objectMapper.writeValueAsString(attributes);
            HttpRequest request = HttpRequest.newBuilder(URI.create(endpoint))
                    .timeout(Duration.ofSeconds(20))
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(requestBody))
                    .build();

            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() < 200 || response.statusCode() >= 300) {
                throw new CrmApiException(response.statusCode(), errorMessage(response.statusCode(), response.body()));
            }
            JsonNode json = objectMapper.readTree(response.body());
            if (!"Success".equalsIgnoreCase(json.path("Status").asText())) {
                throw new CrmApiException(response.statusCode(), "LeadSquared sync failed: " + response.body());
            }
        } catch (IOException ex) {
            throw new IllegalStateException("Unable to call LeadSquared API", ex);
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("LeadSquared API call interrupted", ex);
        }
    }

    private Map<String, String> attribute(String name, String value) {
        Map<String, String> attribute = new LinkedHashMap<>();
        attribute.put("Attribute", name);
        attribute.put("Value", value);
        return attribute;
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
            String message = json.path("ExceptionMessage").asText("");
            if (!message.isBlank()) {
                return "LeadSquared sync failed: " + message;
            }
        } catch (IOException ignored) {
            // Fall through to a generic message; do not include raw provider responses in logs.
        }
        return "LeadSquared sync failed with HTTP " + statusCode;
    }
}

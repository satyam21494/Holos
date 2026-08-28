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
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

/**
 * LeadSquared's real REST API — {@code POST {api-domain}/v2/LeadManagement.svc/Lead.CreateOrUpdate}
 * to upsert the lead, then {@code POST {api-domain}/v2/ProspectActivity.svc/Create} to log the
 * interaction against it — accessKey/secretKey as query parameters on both calls (the India leg of
 * {@link TenantRoutedCrmSyncPort} alongside {@link ZohoCrmClient}). Phone and email are LeadSquared's
 * own default match fields for the upsert — no explicit {@code duplicate_check_fields}-style
 * parameter needed. Both endpoints and their exact request/response contracts confirmed against
 * LeadSquared's own published API reference (apidocs.leadsquared.com), not assumed.
 *
 * <p><b>Activity logging is real here, but opt-in per connection, not a guess.</b> LeadSquared's
 * {@code ProspectActivity.svc/Create} requires a numeric {@code ActivityEvent} code, and that code
 * is genuinely per-account — LeadSquared's own {@code ActivityTypes.Get} docs confirm custom
 * activity types are "configured in your account," not a fixed constant every account shares (the
 * {@code 201} shown in LeadSquared's own sample payload is illustrative, not portable). So this
 * client cannot hardcode one without risking silently posting a nonsense or rejected activity type
 * to a real account. Instead, {@link CrmConnection#getActivityConfig()} carries the tenant's own
 * code (looked up once via LeadSquared's UI or {@code ActivityTypes.Get}); when it is unset, this
 * client upserts the lead only, exactly as it did before activity logging existed.
 *
 * <p>{@code ActivityDateTime} is sent in UTC ({@code yyyy-MM-dd HH:mm:ss}, no offset) — LeadSquared's
 * docs show that exact format but do not state which timezone it is interpreted in. Confirmed real
 * gap, not silently guessed: worth verifying against a real account's activity timestamps before
 * relying on exact activity ordering/timing in LeadSquared's UI.
 */
@Component
public class LeadSquaredCrmClient {

    private static final Logger log = LoggerFactory.getLogger(LeadSquaredCrmClient.class);
    private static final DateTimeFormatter ACTIVITY_DATE_TIME =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss").withZone(ZoneOffset.UTC);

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
        String prospectId = upsertLead(connection, interaction);

        if (connection.getActivityConfig() == null || connection.getActivityConfig().isBlank()) {
            return;
        }
        postActivity(connection, interaction, prospectId);
    }

    private String upsertLead(CrmConnection connection, CrmInteraction interaction) {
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

        JsonNode json = post(endpoint, attributes);
        if (!"Success".equalsIgnoreCase(json.path("Status").asText())) {
            throw new CrmApiException(200, "LeadSquared sync failed: " + json);
        }
        // The lead's own ProspectId -- ProspectActivity.svc/Create's RelatedProspectId, the only
        // way to post an activity against the lead just upserted rather than some other one.
        return json.path("Message").path("Id").asText(null);
    }

    private void postActivity(CrmConnection connection, CrmInteraction interaction, String prospectId) {
        if (prospectId == null || prospectId.isBlank()) {
            log.warn("LeadSquared sync for tenant={} upserted a lead but no ProspectId came back; "
                    + "skipping activity logging", interaction.tenantId());
            return;
        }

        try {
            String endpoint = "%s/v2/ProspectActivity.svc/Create?accessKey=%s&secretKey=%s"
                    .formatted(
                            resolveBaseUrl(connection),
                            encode(connection.getAccessToken()),
                            encode(connection.getSecondaryCredential())
                    );

            Map<String, Object> body = new LinkedHashMap<>();
            body.put("RelatedProspectId", prospectId);
            body.put("ActivityEvent", Integer.parseInt(connection.getActivityConfig().trim()));
            body.put("ActivityNote", interaction.summary());
            body.put("ActivityDateTime", ACTIVITY_DATE_TIME.format(interaction.occurredAt()));

            JsonNode json = post(endpoint, body);
            if (!"Success".equalsIgnoreCase(json.path("Status").asText())) {
                throw new CrmApiException(200, "LeadSquared activity logging failed: " + json);
            }
        } catch (NumberFormatException ex) {
            // A misconfigured connection (activityConfig isn't a real LeadSquared ActivityEvent
            // code) shouldn't take down the lead upsert that already succeeded above -- logged, not
            // thrown, the same "best-effort enrichment, not the core sync" reasoning
            // BillingInvoiceService already applies to its own optional usage notes.
            log.warn("LeadSquared activityConfig for tenant={} is not a valid ActivityEvent code: {}",
                    interaction.tenantId(), connection.getActivityConfig());
        } catch (CrmApiException ex) {
            log.warn("LeadSquared activity logging failed for tenant={}: {}",
                    interaction.tenantId(), ex.getMessage());
        }
    }

    private JsonNode post(String endpoint, Object body) {
        try {
            String requestBody = objectMapper.writeValueAsString(body);
            HttpRequest request = HttpRequest.newBuilder(URI.create(endpoint))
                    .timeout(Duration.ofSeconds(20))
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(requestBody))
                    .build();

            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() < 200 || response.statusCode() >= 300) {
                throw new CrmApiException(response.statusCode(), errorMessage(response.statusCode(), response.body()));
            }
            return objectMapper.readTree(response.body());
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

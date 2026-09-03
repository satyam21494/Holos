package com.holos.provider.sms;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.holos.metering.UsageComponent;
import com.holos.metering.UsageEvent;
import com.holos.metering.UsageRecorder;
import com.holos.provider.telephony.ResolvedKaleyraCredentials;
import com.holos.provider.telephony.TelephonyCredentialSource;
import com.holos.provider.telephony.TenantTelephonyCredentialResolver;
import java.io.IOException;
import java.math.BigDecimal;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.time.Instant;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

/**
 * Kaleyra's real Send SMS API — {@code POST /v1/{sid}/sms/json}, header {@code api-key}, body
 * {@code {from, body, sms:[{to, body}], template_id, entity_id}} — confirmed directly against
 * Kaleyra's own docs (developers.kaleyra.io). The second India SMS/DLT option alongside
 * {@link ExotelSmsClient}, not a replacement for it: "Keep Kaleyra for SMS/DLT with exotel." Same
 * plain {@code java.net.http.HttpClient} shape and same resolver-driven credential lookup
 * ({@link TenantTelephonyCredentialResolver#kaleyraFor}) as every other client in this codebase.
 *
 * <p>India's DLT (Distributed Ledger Technology) requirement applies identically to Kaleyra —
 * {@code template_id}/{@code entity_id} are sent only when both are configured non-blank, same
 * discipline {@link ExotelSmsClient} follows for its {@code DltTemplateId}/{@code DltEntityId}.
 *
 * <p>A send against {@link TelephonyCredentialSource#PLATFORM_MANAGED_SUBACCOUNT} is
 * unconditionally metered back to the tenant right after it actually succeeds — same "strictly
 * enforced pay-as-you-go" obligation {@link ExotelSmsClient}/{@code TwilioSmsClient} carry.
 */
@Component
public class KaleyraSmsClient {

    private final ObjectMapper objectMapper;
    private final TenantTelephonyCredentialResolver credentialResolver;
    private final UsageRecorder usageRecorder;
    private final HttpClient httpClient;
    private final String baseUrl;

    @Autowired
    public KaleyraSmsClient(
            ObjectMapper objectMapper, TenantTelephonyCredentialResolver credentialResolver, UsageRecorder usageRecorder
    ) {
        this(objectMapper, credentialResolver, usageRecorder, null);
    }

    /** Package-private: lets tests point this at a real local {@code HttpServer} instead of the
     * real Kaleyra API, the same discipline {@link ExotelSmsClient} already uses. */
    KaleyraSmsClient(
            ObjectMapper objectMapper,
            TenantTelephonyCredentialResolver credentialResolver,
            UsageRecorder usageRecorder,
            String baseUrlOverride
    ) {
        this.objectMapper = objectMapper;
        this.credentialResolver = credentialResolver;
        this.usageRecorder = usageRecorder;
        this.baseUrl = baseUrlOverride;
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(10))
                .build();
    }

    public void send(SmsMessage message) {
        sendWithResult(message);
    }

    public SmsSendResult sendWithResult(SmsMessage message) {
        ResolvedKaleyraCredentials kaleyra = credentialResolver.kaleyraFor(message.tenantId());
        String endpoint = "%s/v1/%s/sms/json".formatted(resolveBaseUrl(kaleyra), kaleyra.sid());
        String body = jsonBody(kaleyra, message);

        HttpRequest request = HttpRequest.newBuilder(URI.create(endpoint))
                .timeout(Duration.ofSeconds(20))
                .header("api-key", kaleyra.apiKey())
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(body))
                .build();

        String responseBody;
        try {
            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
            responseBody = response.body();
            if (response.statusCode() < 200 || response.statusCode() >= 300) {
                throw new SmsApiException(response.statusCode(), errorMessage(response.statusCode(), response.body()));
            }
        } catch (IOException ex) {
            throw new IllegalStateException("Unable to call Kaleyra SMS API", ex);
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Kaleyra SMS API call interrupted", ex);
        }

        if (kaleyra.credentialSource() == TelephonyCredentialSource.PLATFORM_MANAGED_SUBACCOUNT) {
            usageRecorder.record(new UsageEvent(
                    message.tenantId(), UUID.randomUUID().toString(), UsageComponent.TELEPHONY,
                    BigDecimal.ONE, "sms", Instant.now()));
        }
        return providerResult(responseBody);
    }

    private SmsSendResult providerResult(String body) {
        try {
            JsonNode json = objectMapper.readTree(body);
            return new SmsSendResult(first(json, "message_id", "messageId", "id", "request_id"), "ACCEPTED");
        } catch (IOException ignored) {
            return new SmsSendResult(null, "ACCEPTED");
        }
    }

    private String first(JsonNode json, String... names) {
        for (String name : names) if (json.hasNonNull(name)) return json.path(name).asText();
        for (JsonNode child : json) if (child.isContainerNode()) { String found = first(child, names); if (found != null) return found; }
        return null;
    }

    private String jsonBody(ResolvedKaleyraCredentials kaleyra, SmsMessage message) {
        ObjectNode root = objectMapper.createObjectNode();
        root.put("from", prefer(message.senderId(), kaleyra.smsSenderId()));
        root.put("body", message.body());
        ArrayNode sms = root.putArray("sms");
        ObjectNode recipient = sms.addObject();
        recipient.put("to", message.toPhoneNumber());
        recipient.put("body", message.body());
        String entityId = prefer(message.dltEntityId(), kaleyra.smsDltEntityId());
        String templateId = prefer(message.dltTemplateId(), kaleyra.smsDltTemplateId());
        if (entityId != null && !entityId.isBlank() && templateId != null && !templateId.isBlank()) {
            root.put("entity_id", entityId);
            root.put("template_id", templateId);
        }
        return root.toString();
    }

    private String prefer(String override, String fallback) { return override == null || override.isBlank() ? fallback : override; }

    private String resolveBaseUrl(ResolvedKaleyraCredentials kaleyra) {
        return baseUrl != null ? baseUrl : "https://" + kaleyra.domain();
    }

    private String errorMessage(int statusCode, String body) {
        // Kaleyra's error-response field name is not confirmed against their docs (unlike the
        // request body shape above, which is) -- falls back to a generic message rather than risk
        // asserting a shape that was never actually verified for this resource.
        try {
            JsonNode json = objectMapper.readTree(body);
            String message = json.path("error").path("message").asText("");
            if (!message.isBlank()) {
                return "Kaleyra SMS send failed: " + message;
            }
        } catch (IOException ignored) {
            // Fall through to a generic message; do not include raw provider responses in logs.
        }
        return "Kaleyra SMS send failed with HTTP " + statusCode;
    }
}

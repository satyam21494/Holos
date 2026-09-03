package com.holos.provider.sms;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.holos.metering.UsageComponent;
import com.holos.metering.UsageEvent;
import com.holos.metering.UsageRecorder;
import com.holos.provider.telephony.ResolvedHolosGatewayCredentials;
import com.holos.provider.telephony.TelephonyCredentialSource;
import com.holos.provider.telephony.TenantTelephonyCredentialResolver;
import java.io.IOException;
import java.math.BigDecimal;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.StringJoiner;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

/**
 * Holos's own in-house SMS gateway -- the real default for India SMS as of the decision to move
 * off Exotel as a third-party vendor (see {@code MarketRoutedSmsProviderPort}). Deliberately
 * scaffolded to the same shape {@link ExotelSmsClient} already established (form-encoded
 * {@code POST}, Basic Auth over an api-key/api-token pair, resolver-driven per-tenant credentials,
 * the same DLT linkage discipline) so this drops into the existing routing/metering code paths
 * without special-casing, and swapping in the real endpoint/auth once the actual gateway spec is
 * final is a config change, not a rewrite.
 *
 * <p><b>Placeholder, not yet pointed at a real service:</b> {@code agent.voice.holos-gateway.*}'s
 * defaults ({@code AgentProperties.HolosGateway}) are honest placeholders, not a fabricated real
 * endpoint -- this class must not be wired into live routing (or exercised beyond
 * {@code mock}/local-fake-server tests) until the real gateway's actual URL path, auth scheme, and
 * request/response field names are confirmed against its own spec, the same "don't guess a wire
 * format, confirm it" discipline every other provider adapter in this codebase follows.
 *
 * <p>Unlike Exotel's paired {@code DltEntityId}/{@code DltTemplateId} guard (which silently drops
 * a configured-but-mandatory {@code DltEntityId} whenever {@code DltTemplateId} happens to be
 * unset), this client sends {@code DltEntityId} independently whenever it is configured, and only
 * additionally sends {@code DltTemplateId} when that is also set -- matching how India's DLT rules
 * actually work (entity registration is required per sender id; template linkage is required only
 * for template-bound sends).
 *
 * <p>A send against {@link TelephonyCredentialSource#PLATFORM_MANAGED_SUBACCOUNT} is
 * unconditionally metered back to the tenant right after it actually succeeds -- same
 * "strictly enforced pay-as-you-go" obligation every other provider client in this codebase
 * carries for a platform-paid account.
 */
@Component
public class HolosGatewaySmsClient {

    private final ObjectMapper objectMapper;
    private final TenantTelephonyCredentialResolver credentialResolver;
    private final UsageRecorder usageRecorder;
    private final HttpClient httpClient;
    private final String baseUrl;

    @Autowired
    public HolosGatewaySmsClient(
            ObjectMapper objectMapper, TenantTelephonyCredentialResolver credentialResolver, UsageRecorder usageRecorder
    ) {
        this(objectMapper, credentialResolver, usageRecorder, null);
    }

    /** Package-private: lets tests point this at a real local {@code HttpServer} instead of the
     * real gateway, the same discipline {@link ExotelSmsClient} already uses. */
    HolosGatewaySmsClient(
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
        ResolvedHolosGatewayCredentials gateway = credentialResolver.holosGatewayFor(message.tenantId());
        // Placeholder path shape -- confirm against the real gateway's own API reference before
        // this client is ever pointed at a live endpoint.
        String endpoint = "%s/v1/accounts/%s/sms/send.json"
                .formatted(resolveBaseUrl(gateway), gateway.accountId());
        String form = formBody(gateway, message);

        HttpRequest request = HttpRequest.newBuilder(URI.create(endpoint))
                .timeout(Duration.ofSeconds(20))
                .header("Authorization", basicAuth(gateway))
                .header("Content-Type", "application/x-www-form-urlencoded")
                .POST(HttpRequest.BodyPublishers.ofString(form))
                .build();

        String responseBody;
        try {
            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
            responseBody = response.body();
            if (response.statusCode() < 200 || response.statusCode() >= 300) {
                throw new SmsApiException(response.statusCode(), errorMessage(response.statusCode(), response.body()));
            }
        } catch (IOException ex) {
            throw new IllegalStateException("Unable to call Holos gateway SMS API", ex);
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Holos gateway SMS API call interrupted", ex);
        }

        if (gateway.credentialSource() == TelephonyCredentialSource.PLATFORM_MANAGED_SUBACCOUNT) {
            usageRecorder.record(new UsageEvent(
                    message.tenantId(), UUID.randomUUID().toString(), UsageComponent.TELEPHONY,
                    BigDecimal.ONE, "sms", Instant.now()));
        }
        return providerResult(responseBody);
    }

    private SmsSendResult providerResult(String body) {
        try {
            JsonNode json = objectMapper.readTree(body);
            String id = first(json, "MessageId", "message_id", "id", "Sid", "sid");
            return new SmsSendResult(id, "ACCEPTED");
        } catch (IOException ignored) {
            return new SmsSendResult(null, "ACCEPTED");
        }
    }

    private String first(JsonNode json, String... names) {
        for (String name : names) if (json.hasNonNull(name)) return json.path(name).asText();
        for (JsonNode child : json) if (child.isContainerNode()) { String found = first(child, names); if (found != null) return found; }
        return null;
    }

    private String formBody(ResolvedHolosGatewayCredentials gateway, SmsMessage message) {
        StringJoiner form = new StringJoiner("&");
        form.add("From=" + encode(prefer(message.senderId(), gateway.smsSenderId())));
        form.add("To=" + encode(message.toPhoneNumber()));
        form.add("Body=" + encode(message.body()));
        String entityId = prefer(message.dltEntityId(), gateway.smsDltEntityId());
        String templateId = prefer(message.dltTemplateId(), gateway.smsDltTemplateId());
        if (entityId != null && !entityId.isBlank()) {
            form.add("DltEntityId=" + encode(entityId));
            if (templateId != null && !templateId.isBlank()) {
                form.add("DltTemplateId=" + encode(templateId));
            }
        }
        return form.toString();
    }

    private String prefer(String override, String fallback) { return override == null || override.isBlank() ? fallback : override; }

    private String resolveBaseUrl(ResolvedHolosGatewayCredentials gateway) {
        return baseUrl != null ? baseUrl : "https://" + gateway.baseHost();
    }

    private String basicAuth(ResolvedHolosGatewayCredentials gateway) {
        String credentials = Base64.getEncoder().encodeToString(
                (gateway.apiKey() + ":" + gateway.apiToken()).getBytes(StandardCharsets.UTF_8));
        return "Basic " + credentials;
    }

    private String encode(String value) {
        return URLEncoder.encode(value == null ? "" : value, StandardCharsets.UTF_8);
    }

    private String errorMessage(int statusCode, String body) {
        // Placeholder error shape, mirroring Exotel's RestException.Message until the real
        // gateway's own error envelope is confirmed.
        try {
            JsonNode json = objectMapper.readTree(body);
            String message = json.path("RestException").path("Message").asText("");
            if (!message.isBlank()) {
                return "Holos gateway SMS send failed: " + message;
            }
        } catch (IOException ignored) {
            // Fall through to a generic message; do not include raw provider responses in logs.
        }
        return "Holos gateway SMS send failed with HTTP " + statusCode;
    }
}

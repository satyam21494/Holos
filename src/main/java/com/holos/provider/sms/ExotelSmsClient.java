package com.holos.provider.sms;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.holos.metering.UsageComponent;
import com.holos.metering.UsageEvent;
import com.holos.metering.UsageRecorder;
import com.holos.provider.telephony.ResolvedExotelCredentials;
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
 * Exotel's Send SMS API (the India leg of {@link MarketRoutedSmsProviderPort}) —
 * {@code POST /v1/Accounts/{sid}/Sms/send.json}, the same plain
 * {@code java.net.http.HttpClient} shape and account credentials
 * ({@code agent.voice.exotel.api-key}/{@code api-token}/{@code account-sid}/{@code subdomain})
 * {@code HttpExotelPhoneNumberClient} already established, since this is the same Exotel account,
 * not a separate product. Resolved per-tenant via {@link TenantTelephonyCredentialResolver} --
 * a tenant's own Exotel account, the platform's shared account with the tenant's own DLT-
 * registered sender id (see {@code TenantDltRegistrationService}), or the platform's fully
 * shared default.
 *
 * <p>India requires a commercial SMS sender id to be linked to a DLT (Distributed Ledger
 * Technology)-registered template — per Exotel's own API reference, "The Sender ID (From) should
 * be linked with the SMS template as registered on DLT portal." {@code DltEntityId} and
 * {@code DltTemplateId} are sent only when both are configured non-blank; omitting them here would
 * either fabricate values this codebase has no way to know, or silently send a message likely to
 * be rejected by the carrier without giving the operator the option to configure real ones.
 *
 * <p>A send against {@link TelephonyCredentialSource#PLATFORM_MANAGED_SUBACCOUNT} is
 * unconditionally metered back to the tenant right after it actually succeeds -- same "strictly
 * enforced pay-as-you-go" obligation {@code TwilioSmsClient} carries for a real Twilio Subaccount,
 * since Holos (not the tenant) pays Exotel for that account either way.
 */
@Component
public class ExotelSmsClient {

    private final ObjectMapper objectMapper;
    private final TenantTelephonyCredentialResolver credentialResolver;
    private final UsageRecorder usageRecorder;
    private final HttpClient httpClient;
    private final String baseUrl;

    @Autowired
    public ExotelSmsClient(
            ObjectMapper objectMapper, TenantTelephonyCredentialResolver credentialResolver, UsageRecorder usageRecorder
    ) {
        this(objectMapper, credentialResolver, usageRecorder, null);
    }

    /** Package-private: lets tests point this at a real local {@code HttpServer} instead of the
     * real Exotel API, the same discipline {@code HttpExotelPhoneNumberClient} already uses. */
    ExotelSmsClient(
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
        ResolvedExotelCredentials exotel = credentialResolver.exotelFor(message.tenantId());
        String endpoint = "%s/v1/Accounts/%s/Sms/send.json"
                .formatted(resolveBaseUrl(exotel), exotel.accountSid());
        String form = formBody(exotel, message);

        HttpRequest request = HttpRequest.newBuilder(URI.create(endpoint))
                .timeout(Duration.ofSeconds(20))
                .header("Authorization", basicAuth(exotel))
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
            throw new IllegalStateException("Unable to call Exotel SMS API", ex);
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Exotel SMS API call interrupted", ex);
        }

        if (exotel.credentialSource() == TelephonyCredentialSource.PLATFORM_MANAGED_SUBACCOUNT) {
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

    private String formBody(ResolvedExotelCredentials exotel, SmsMessage message) {
        StringJoiner form = new StringJoiner("&");
        form.add("From=" + encode(prefer(message.senderId(), exotel.smsSenderId())));
        form.add("To=" + encode(message.toPhoneNumber()));
        form.add("Body=" + encode(message.body()));
        String entityId = prefer(message.dltEntityId(), exotel.smsDltEntityId());
        String templateId = prefer(message.dltTemplateId(), exotel.smsDltTemplateId());
        if (entityId != null && !entityId.isBlank() && templateId != null && !templateId.isBlank()) {
            form.add("DltEntityId=" + encode(entityId));
            form.add("DltTemplateId=" + encode(templateId));
        }
        return form.toString();
    }

    private String prefer(String override, String fallback) { return override == null || override.isBlank() ? fallback : override; }

    private String resolveBaseUrl(ResolvedExotelCredentials exotel) {
        return baseUrl != null ? baseUrl : "https://" + exotel.subdomain();
    }

    private String basicAuth(ResolvedExotelCredentials exotel) {
        String credentials = Base64.getEncoder().encodeToString(
                (exotel.apiKey() + ":" + exotel.apiToken()).getBytes(StandardCharsets.UTF_8));
        return "Basic " + credentials;
    }

    private String encode(String value) {
        return URLEncoder.encode(value == null ? "" : value, StandardCharsets.UTF_8);
    }

    private String errorMessage(int statusCode, String body) {
        try {
            JsonNode json = objectMapper.readTree(body);
            String message = json.path("RestException").path("Message").asText("");
            if (!message.isBlank()) {
                return "Exotel SMS send failed: " + message;
            }
        } catch (IOException ignored) {
            // Fall through to a generic message; do not include raw provider responses in logs.
        }
        return "Exotel SMS send failed with HTTP " + statusCode;
    }
}

package com.holos.provider.sms;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.holos.metering.UsageComponent;
import com.holos.metering.UsageEvent;
import com.holos.metering.UsageRecorder;
import com.holos.provider.telephony.ResolvedTwilioCredentials;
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
import java.util.UUID;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

/**
 * Twilio's Messages resource (the Global SMS leg of {@link MarketRoutedSmsProviderPort}) — the
 * same plain {@code java.net.http.HttpClient} shape every other Twilio client in this codebase
 * already uses ({@code HttpTwilioOutboundCallClient}), resolved per-tenant via
 * {@link TenantTelephonyCredentialResolver} (a tenant's own Twilio account if they've connected
 * one, a platform-managed Twilio Subaccount if they had one provisioned for them, or the
 * platform's shared account otherwise).
 *
 * <p>A send against a {@link TelephonyCredentialSource#PLATFORM_MANAGED_SUBACCOUNT} is
 * unconditionally metered back to the tenant ({@link UsageRecorder}) right after the send
 * actually succeeds -- not optional, not gated behind any config flag, since Holos (not the
 * tenant) is the one paying Twilio for that account and unmetered usage against it would be a
 * real, direct cost leak. {@link TelephonyCredentialSource#TENANT_PROVIDED} and
 * {@code PLATFORM_SHARED_DEFAULT} sends are never metered here: a tenant-provided credential is
 * already the tenant's own bill with Twilio directly, and the shared-default path predates and is
 * out of scope of this metering (it has its own, separate billing story, if any).
 */
@Component
public class TwilioSmsClient {

    private final ObjectMapper objectMapper;
    private final TenantTelephonyCredentialResolver credentialResolver;
    private final UsageRecorder usageRecorder;
    private final HttpClient httpClient;
    private final String baseUrl;

    @Autowired
    public TwilioSmsClient(
            ObjectMapper objectMapper, TenantTelephonyCredentialResolver credentialResolver, UsageRecorder usageRecorder
    ) {
        this(objectMapper, credentialResolver, usageRecorder, "https://api.twilio.com");
    }

    /** Package-private: lets tests point this at a real local {@code HttpServer} instead of the
     * real Twilio API, the same discipline every other HTTP client in this codebase follows. */
    TwilioSmsClient(
            ObjectMapper objectMapper,
            TenantTelephonyCredentialResolver credentialResolver,
            UsageRecorder usageRecorder,
            String baseUrl
    ) {
        this.objectMapper = objectMapper;
        this.credentialResolver = credentialResolver;
        this.usageRecorder = usageRecorder;
        this.baseUrl = baseUrl;
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(10))
                .build();
    }

    public void send(SmsMessage message) {
        sendWithResult(message);
    }

    public SmsSendResult sendWithResult(SmsMessage message) {
        ResolvedTwilioCredentials twilio = credentialResolver.twilioFor(message.tenantId());
        String endpoint = (baseUrl + "/2010-04-01/Accounts/%s/Messages.json").formatted(twilio.accountSid());
        String form = "To=%s&From=%s&Body=%s".formatted(
                encode(message.toPhoneNumber()), encode(twilio.fromNumber()), encode(message.body()));
        String credentials = Base64.getEncoder().encodeToString(
                (twilio.accountSid() + ":" + twilio.authToken()).getBytes(StandardCharsets.UTF_8));

        HttpRequest request = HttpRequest.newBuilder(URI.create(endpoint))
                .timeout(Duration.ofSeconds(20))
                .header("Authorization", "Basic " + credentials)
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
            throw new IllegalStateException("Unable to call Twilio SMS API", ex);
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Twilio SMS API call interrupted", ex);
        }

        if (twilio.credentialSource() == TelephonyCredentialSource.PLATFORM_MANAGED_SUBACCOUNT) {
            usageRecorder.record(new UsageEvent(
                    message.tenantId(), UUID.randomUUID().toString(), UsageComponent.TELEPHONY,
                    BigDecimal.ONE, "sms", Instant.now()));
        }
        return providerResult(responseBody);
    }

    private SmsSendResult providerResult(String body) {
        try {
            JsonNode json = objectMapper.readTree(body);
            return new SmsSendResult(first(json, "sid", "message_sid", "id"), json.path("status").asText("ACCEPTED"));
        } catch (IOException ignored) {
            return new SmsSendResult(null, "ACCEPTED");
        }
    }

    private String first(JsonNode json, String... names) {
        for (String name : names) if (json.hasNonNull(name)) return json.path(name).asText();
        return null;
    }

    private String encode(String value) {
        return URLEncoder.encode(value == null ? "" : value, StandardCharsets.UTF_8);
    }

    private String errorMessage(int statusCode, String body) {
        try {
            JsonNode json = objectMapper.readTree(body);
            String message = json.path("message").asText("");
            String code = json.path("code").asText("");
            if (!message.isBlank()) {
                return code.isBlank()
                        ? "Twilio SMS send failed: " + message
                        : "Twilio SMS send failed: " + message + " (Twilio code " + code + ")";
            }
        } catch (IOException ignored) {
            // Fall through to a generic message; do not include raw provider responses in logs.
        }
        return "Twilio SMS send failed with HTTP " + statusCode;
    }
}

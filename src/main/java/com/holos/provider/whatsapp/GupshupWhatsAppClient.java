package com.holos.provider.whatsapp;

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
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * Gupshup's official BSP WhatsApp API (the India leg of {@link MarketRoutedWhatsAppProviderPort})
 * — {@code POST /wa/api/v1/msg}, a single {@code apikey} header rather than Basic Auth, and a form
 * body whose {@code message} field is itself a JSON object (not a bare string) — a genuinely
 * different shape from every other provider client in this codebase, confirmed by reading Gupshup's
 * own published API reference rather than assumed to match Twilio/Exotel's form-field conventions.
 *
 * <p>Sends only free-text ({@code {"type":"text","text":...}}). WhatsApp Business Platform policy
 * (a Meta rule, not a Gupshup one) requires a pre-approved template for any business-initiated
 * message sent more than 24 hours after the customer's last inbound message — real, unavoidable,
 * and not something this codebase can default around. A message sent outside that window is a real
 * account-policy risk this client does not attempt to detect or prevent. Template support (Gupshup
 * and Twilio both require pre-registered, Meta-approved templates for it) is deliberately deferred
 * rather than built speculatively — see {@code docs/production-readiness-delta.md}'s WhatsApp slice
 * for why.
 */
@Component
@EnableConfigurationProperties(GupshupProperties.class)
public class GupshupWhatsAppClient {

    private final ObjectMapper objectMapper;
    private final GupshupProperties properties;
    private final HttpClient httpClient;
    private final String baseUrl;

    @Autowired
    public GupshupWhatsAppClient(ObjectMapper objectMapper, GupshupProperties properties) {
        this(objectMapper, properties, "https://api.gupshup.io");
    }

    /** Package-private: lets tests point this at a real local {@code HttpServer} instead of the
     * real Gupshup API, the same discipline every other HTTP client in this codebase follows. */
    GupshupWhatsAppClient(ObjectMapper objectMapper, GupshupProperties properties, String baseUrl) {
        this.objectMapper = objectMapper;
        this.properties = properties;
        this.baseUrl = baseUrl;
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(10))
                .build();
    }

    public void send(WhatsAppMessage message) {
        String endpoint = baseUrl + "/wa/api/v1/msg";
        String form = formBody(message);

        HttpRequest request = HttpRequest.newBuilder(URI.create(endpoint))
                .timeout(Duration.ofSeconds(20))
                .header("apikey", properties.getApiKey())
                .header("Content-Type", "application/x-www-form-urlencoded")
                .POST(HttpRequest.BodyPublishers.ofString(form))
                .build();

        try {
            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() < 200 || response.statusCode() >= 300) {
                throw new WhatsAppApiException(response.statusCode(), errorMessage(response.statusCode(), response.body()));
            }
        } catch (IOException ex) {
            throw new IllegalStateException("Unable to call Gupshup WhatsApp API", ex);
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Gupshup WhatsApp API call interrupted", ex);
        }
    }

    private String formBody(WhatsAppMessage message) {
        try {
            Map<String, String> textMessage = new LinkedHashMap<>();
            textMessage.put("type", "text");
            textMessage.put("text", message.body());
            return "channel=whatsapp"
                    + "&source=" + encode(properties.getSourceNumber())
                    + "&destination=" + encode(message.toPhoneNumber())
                    + "&src.name=" + encode(properties.getAppName())
                    + "&message=" + encode(objectMapper.writeValueAsString(textMessage));
        } catch (IOException ex) {
            throw new IllegalStateException("Unable to encode WhatsApp message body", ex);
        }
    }

    private String encode(String value) {
        return URLEncoder.encode(value == null ? "" : value, StandardCharsets.UTF_8);
    }

    private String errorMessage(int statusCode, String body) {
        try {
            JsonNode json = objectMapper.readTree(body);
            String message = json.path("message").asText("");
            if (!message.isBlank()) {
                return "Gupshup WhatsApp send failed: " + message;
            }
        } catch (IOException ignored) {
            // Fall through to a generic message; do not include raw provider responses in logs.
        }
        return "Gupshup WhatsApp send failed with HTTP " + statusCode;
    }
}

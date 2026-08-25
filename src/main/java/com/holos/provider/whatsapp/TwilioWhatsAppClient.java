package com.holos.provider.whatsapp;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.holos.config.AgentProperties;
import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Base64;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

/**
 * Twilio's WhatsApp Business API (the Global leg of {@link MarketRoutedWhatsAppProviderPort}) —
 * the exact same Messages resource {@code TwilioSmsClient} already posts to
 * ({@code POST /2010-04-01/Accounts/{sid}/Messages.json}, the same account credentials), with
 * every address prefixed {@code whatsapp:} rather than a separate endpoint or auth scheme. Reuses
 * {@code agent.voice.twilio.account-sid}/{@code auth-token} but a distinct
 * {@code whatsapp-from-number}: a WhatsApp sender must be individually registered with Meta, and in
 * practice is rarely the same number a Twilio account uses for voice calls.
 *
 * <p>Sends only free-text. WhatsApp Business Platform policy (Meta's rule, applying identically
 * whether the sender is Twilio or Gupshup) requires a pre-approved content template for any
 * business-initiated message sent more than 24 hours after the customer's last inbound message —
 * real, unavoidable, and not attempted here; see {@link GupshupWhatsAppClient}'s own javadoc for the
 * same constraint on the India leg.
 */
@Component
public class TwilioWhatsAppClient {

    private final ObjectMapper objectMapper;
    private final AgentProperties properties;
    private final HttpClient httpClient;
    private final String baseUrl;

    @Autowired
    public TwilioWhatsAppClient(ObjectMapper objectMapper, AgentProperties properties) {
        this(objectMapper, properties, "https://api.twilio.com");
    }

    /** Package-private: lets tests point this at a real local {@code HttpServer} instead of the
     * real Twilio API, the same discipline every other HTTP client in this codebase follows. */
    TwilioWhatsAppClient(ObjectMapper objectMapper, AgentProperties properties, String baseUrl) {
        this.objectMapper = objectMapper;
        this.properties = properties;
        this.baseUrl = baseUrl;
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(10))
                .build();
    }

    public void send(WhatsAppMessage message) {
        AgentProperties.Twilio twilio = properties.getVoice().getTwilio();
        String endpoint = (baseUrl + "/2010-04-01/Accounts/%s/Messages.json").formatted(twilio.getAccountSid());
        String form = formBody(message, twilio);
        String credentials = Base64.getEncoder().encodeToString(
                (twilio.getAccountSid() + ":" + twilio.getAuthToken()).getBytes(StandardCharsets.UTF_8));

        HttpRequest request = HttpRequest.newBuilder(URI.create(endpoint))
                .timeout(Duration.ofSeconds(20))
                .header("Authorization", "Basic " + credentials)
                .header("Content-Type", "application/x-www-form-urlencoded")
                .POST(HttpRequest.BodyPublishers.ofString(form))
                .build();

        try {
            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() < 200 || response.statusCode() >= 300) {
                throw new WhatsAppApiException(response.statusCode(), errorMessage(response.statusCode(), response.body()));
            }
        } catch (IOException ex) {
            throw new IllegalStateException("Unable to call Twilio WhatsApp API", ex);
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Twilio WhatsApp API call interrupted", ex);
        }
    }

    private String formBody(WhatsAppMessage message, AgentProperties.Twilio twilio) {
        String base = "To=%s&From=%s".formatted(
                encode("whatsapp:" + message.toPhoneNumber()), encode("whatsapp:" + twilio.getWhatsappFromNumber()));
        return switch (message.messageType()) {
            case TEXT -> base + "&Body=" + encode(message.body());
            case MEDIA -> base + (message.body() == null || message.body().isBlank() ? "" : "&Body=" + encode(message.body()))
                    + "&MediaUrl=" + encode(requireValue(message.mediaUrl(), "mediaUrl"));
            case TEMPLATE -> {
                String contentSid = requireValue(message.templateName(), "templateName");
                String variables = writeVariables(message.templateVariables());
                yield base + "&ContentSid=" + encode(contentSid)
                        + (message.templateVariables().isEmpty() ? "" : "&ContentVariables=" + encode(variables));
            }
            case BUTTONS, LIST -> {
                // Unlike Gupshup, Twilio cannot send ad-hoc structured content — even inside an open
                // customer session, a quick-reply/list message must reference a pre-approved Content
                // Template (see this class's own javadoc). WhatsAppDeliveryService.resolveTemplate
                // makes supplying one optional-but-possible for exactly this reason; when none was
                // supplied, fail clearly here rather than attempting an unsupported payload Twilio
                // would just reject with a far less actionable error.
                if (message.templateName() == null || message.templateName().isBlank()) {
                    throw new IllegalArgumentException(
                            "Twilio WhatsApp requires a pre-approved Content Template (templateId/templateName) "
                                    + "for BUTTONS/LIST messages — register one and resend, or route this send "
                                    + "through a provider that supports ad-hoc structured content.");
                }
                String contentSid = message.templateName();
                String variables = writeVariables(message.templateVariables());
                yield base + "&ContentSid=" + encode(contentSid)
                        + (message.templateVariables().isEmpty() ? "" : "&ContentVariables=" + encode(variables));
            }
        };
    }

    private String writeVariables(java.util.Map<String, String> variables) {
        try {
            return objectMapper.writeValueAsString(variables);
        } catch (IOException exception) {
            throw new IllegalStateException("Unable to encode Twilio WhatsApp template variables", exception);
        }
    }

    private String requireValue(String value, String field) {
        if (value == null || value.isBlank()) throw new IllegalArgumentException(field + " is required for Twilio WhatsApp messages");
        return value;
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
                        ? "Twilio WhatsApp send failed: " + message
                        : "Twilio WhatsApp send failed: " + message + " (Twilio code " + code + ")";
            }
        } catch (IOException ignored) {
            // Fall through to a generic message; do not include raw provider responses in logs.
        }
        return "Twilio WhatsApp send failed with HTTP " + statusCode;
    }
}

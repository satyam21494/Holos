package com.holos.provider.whatsapp;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * Talks to Meta's WhatsApp Cloud API directly — {@code POST
 * /{apiVersion}/{phoneNumberId}/messages} on {@code graph.facebook.com}, Meta's own Graph API,
 * with no BSP (Gupshup, Twilio, or otherwise) in between. This is the same underlying platform
 * every BSP itself sits on top of — a BSP adds account management, template-approval tooling, and
 * (crucially) their own support SLA on top of this exact API, for a per-message/conversation
 * markup over Meta's own pricing. Going direct means owning business verification, template
 * submission, and Meta's own (famously slow) developer support yourself; see
 * {@code agent.provider.whatsapp: meta-direct} in {@code application.yml} for the tradeoff this
 * option exists to make explicit rather than silently deciding for a deployment.
 *
 * <p>Unlike {@link TwilioWhatsAppClient}, this client can send {@code BUTTONS}/{@code LIST}
 * ad hoc, the same as {@link GupshupWhatsAppClient} — WhatsApp's own platform allows interactive
 * (button/list) messages as ordinary session messages with no pre-approved template required;
 * Twilio's Content-API-only requirement for structured content is a Twilio product-design choice,
 * not a WhatsApp Business Platform rule. Going direct removes that specific Twilio limitation.
 *
 * <p>Disabled by default like every other real provider integration in this codebase
 * ({@code MockWhatsAppProviderPort} is the {@code matchIfMissing} default, and
 * {@code MarketRoutedWhatsAppProviderPort} is the Gupshup/Twilio option) — opt in with
 * {@code agent.provider.whatsapp=meta-direct} once a real Meta Business Manager phone number and
 * permanent access token are configured.
 */
@Component
@ConditionalOnProperty(name = "agent.provider.whatsapp", havingValue = "meta-direct")
@EnableConfigurationProperties(MetaWhatsAppCloudApiProperties.class)
public class MetaWhatsAppCloudApiClient implements WhatsAppProviderPort {

    private final ObjectMapper objectMapper;
    private final MetaWhatsAppCloudApiProperties properties;
    private final HttpClient httpClient;
    private final String baseUrl;

    @Autowired
    public MetaWhatsAppCloudApiClient(ObjectMapper objectMapper, MetaWhatsAppCloudApiProperties properties) {
        this(objectMapper, properties, "https://graph.facebook.com");
    }

    /** Package-private: lets tests point this at a real local {@code HttpServer} instead of the
     * real Graph API, the same discipline every other HTTP client in this codebase follows. */
    MetaWhatsAppCloudApiClient(ObjectMapper objectMapper, MetaWhatsAppCloudApiProperties properties, String baseUrl) {
        this.objectMapper = objectMapper;
        this.properties = properties;
        this.baseUrl = baseUrl;
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(10))
                .build();
    }

    @Override
    public void send(WhatsAppMessage message) {
        sendWithResult(message);
    }

    @Override
    public WhatsAppSendResult sendWithResult(WhatsAppMessage message) {
        String endpoint = "%s/%s/%s/messages".formatted(
                baseUrl, properties.getApiVersion(), requireConfigured(properties.getPhoneNumberId(), "phoneNumberId"));
        String accessToken = requireConfigured(properties.getAccessToken(), "accessToken");
        String body = requestBody(message).toString();

        HttpRequest request = HttpRequest.newBuilder(URI.create(endpoint))
                .timeout(Duration.ofSeconds(20))
                .header("Authorization", "Bearer " + accessToken)
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(body, StandardCharsets.UTF_8))
                .build();

        try {
            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() < 200 || response.statusCode() >= 300) {
                throw new WhatsAppApiException(response.statusCode(), errorMessage(response.statusCode(), response.body()));
            }
            return new WhatsAppSendResult(providerMessageId(response.body()), "ACCEPTED");
        } catch (IOException ex) {
            throw new IllegalStateException("Unable to call the WhatsApp Cloud API", ex);
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("WhatsApp Cloud API call interrupted", ex);
        }
    }

    private ObjectNode requestBody(WhatsAppMessage message) {
        ObjectNode root = objectMapper.createObjectNode();
        root.put("messaging_product", "whatsapp");
        root.put("recipient_type", "individual");
        root.put("to", message.toPhoneNumber());
        switch (message.messageType()) {
            case TEXT -> {
                root.put("type", "text");
                root.putObject("text").put("preview_url", false).put("body", message.body());
            }
            case MEDIA -> {
                String mediaType = mediaType(message.mediaMimeType());
                root.put("type", mediaType);
                ObjectNode media = root.putObject(mediaType).put("link", requireValue(message.mediaUrl(), "mediaUrl"));
                if (message.body() != null && !message.body().isBlank()) {
                    media.put("caption", message.body());
                }
            }
            case TEMPLATE -> {
                root.put("type", "template");
                ObjectNode template = root.putObject("template");
                template.put("name", requireValue(message.templateName(), "templateName"));
                template.putObject("language").put("code", languageCode(message.templateLanguage()));
                List<String> values = new ArrayList<>(message.templateVariables().values());
                if (!values.isEmpty()) {
                    ArrayNode components = template.putArray("components");
                    ObjectNode bodyComponent = components.addObject().put("type", "body");
                    ArrayNode parameters = bodyComponent.putArray("parameters");
                    values.forEach(value -> parameters.addObject().put("type", "text").put("text", value));
                }
            }
            case BUTTONS -> {
                root.put("type", "interactive");
                ObjectNode interactive = root.putObject("interactive").put("type", "button");
                interactive.putObject("body").put("text", message.body());
                ArrayNode buttons = interactive.putObject("action").putArray("buttons");
                for (WhatsAppButton button : message.buttons()) {
                    ObjectNode entry = buttons.addObject().put("type", "reply");
                    entry.putObject("reply").put("id", button.id()).put("title", button.title());
                }
            }
            case LIST -> {
                root.put("type", "interactive");
                ObjectNode interactive = root.putObject("interactive").put("type", "list");
                interactive.putObject("body").put("text", message.body());
                ObjectNode action = interactive.putObject("action");
                action.put("button", "Choose an option");
                ArrayNode sections = action.putArray("sections");
                for (WhatsAppListSection section : message.listSections()) {
                    ObjectNode sectionNode = sections.addObject().put("title", section.title());
                    ArrayNode rows = sectionNode.putArray("rows");
                    for (WhatsAppListItem item : section.items()) {
                        ObjectNode row = rows.addObject().put("id", item.id()).put("title", item.title());
                        if (item.description() != null && !item.description().isBlank()) {
                            row.put("description", item.description());
                        }
                    }
                }
            }
        }
        return root;
    }

    private String mediaType(String mimeType) {
        if (mimeType == null || mimeType.isBlank()) return "document";
        String normalized = mimeType.toLowerCase(Locale.ROOT);
        if (normalized.startsWith("image/")) return "image";
        if (normalized.startsWith("video/")) return "video";
        if (normalized.startsWith("audio/")) return "audio";
        return "document";
    }

    private String languageCode(String templateLanguage) {
        return templateLanguage == null || templateLanguage.isBlank() ? "en_US" : templateLanguage;
    }

    private String providerMessageId(String body) {
        try {
            JsonNode messages = objectMapper.readTree(body).path("messages");
            return messages.isArray() && !messages.isEmpty() ? messages.get(0).path("id").asText(null) : null;
        } catch (IOException ignored) {
            return null;
        }
    }

    private String requireValue(String value, String field) {
        if (value == null || value.isBlank()) throw new IllegalArgumentException(field + " is required for WhatsApp Cloud API messages");
        return value;
    }

    private String requireConfigured(String value, String field) {
        if (value == null || value.isBlank()) {
            throw new IllegalStateException(
                    "agent.meta-whatsapp." + field + " must be configured to use the WhatsApp Cloud API directly");
        }
        return value;
    }

    private String errorMessage(int statusCode, String body) {
        try {
            JsonNode error = objectMapper.readTree(body).path("error");
            String message = error.path("message").asText("");
            int code = error.path("code").asInt(-1);
            if (!message.isBlank()) {
                return code < 0
                        ? "WhatsApp Cloud API send failed: " + message
                        : "WhatsApp Cloud API send failed: " + message + " (Meta error code " + code + ")";
            }
        } catch (IOException ignored) {
            // Fall through to a generic message; do not include raw provider responses in logs.
        }
        return "WhatsApp Cloud API send failed with HTTP " + statusCode;
    }
}

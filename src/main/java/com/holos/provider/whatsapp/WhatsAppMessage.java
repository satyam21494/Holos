package com.holos.provider.whatsapp;

import java.util.List;
import java.util.Map;
import java.util.Objects;

/** Provider-neutral WhatsApp payload. Provider adapters translate this into their own API shape. */
public record WhatsAppMessage(
        String tenantId,
        String toPhoneNumber,
        String body,
        WhatsAppMessageType messageType,
        String templateName,
        String templateLanguage,
        Map<String, String> templateVariables,
        String mediaUrl,
        String mediaMimeType,
        List<WhatsAppButton> buttons,
        List<WhatsAppListSection> listSections
) {

    public WhatsAppMessage {
        Objects.requireNonNull(tenantId, "tenantId");
        Objects.requireNonNull(toPhoneNumber, "toPhoneNumber");
        Objects.requireNonNull(body, "body");
        messageType = messageType == null ? WhatsAppMessageType.TEXT : messageType;
        templateVariables = templateVariables == null ? Map.of() : Map.copyOf(templateVariables);
        buttons = buttons == null ? List.of() : List.copyOf(buttons);
        listSections = listSections == null ? List.of() : List.copyOf(listSections);
    }

    /** Compatibility constructor for existing omnichannel text sends. */
    public WhatsAppMessage(String tenantId, String toPhoneNumber, String body) {
        this(tenantId, toPhoneNumber, body, WhatsAppMessageType.TEXT, null, null,
                Map.of(), null, null, List.of(), List.of());
    }

    public static WhatsAppMessage template(
            String tenantId, String toPhoneNumber, String templateName, String language,
            Map<String, String> variables, String renderedBody
    ) {
        return new WhatsAppMessage(tenantId, toPhoneNumber, renderedBody, WhatsAppMessageType.TEMPLATE,
                templateName, language, variables, null, null, List.of(), List.of());
    }

    public static WhatsAppMessage text(String tenantId, String toPhoneNumber, String body) {
        return new WhatsAppMessage(tenantId, toPhoneNumber, body);
    }

    public static WhatsAppMessage media(
            String tenantId, String toPhoneNumber, String caption, String mediaUrl, String mediaMimeType
    ) {
        return new WhatsAppMessage(tenantId, toPhoneNumber, caption == null ? "" : caption,
                WhatsAppMessageType.MEDIA, null, null, Map.of(), mediaUrl, mediaMimeType, List.of(), List.of());
    }

    public static WhatsAppMessage buttons(
            String tenantId, String toPhoneNumber, String body, List<WhatsAppButton> buttons
    ) {
        return buttons(tenantId, toPhoneNumber, body, buttons, null, Map.of());
    }

    /**
     * {@code templateName} is a provider Content Template reference (a Twilio {@code ContentSid}),
     * required only by providers that cannot send ad-hoc structured content — Gupshup can send a
     * quick-reply/list message freeform and ignores this; Twilio cannot and requires a pre-approved
     * Content Template even for a message sent inside an open customer session, so this is how a
     * caller supplies one. Null when no such template exists yet, in which case a Twilio send fails
     * with a clear, actionable error rather than silently attempting an unsupported ad-hoc payload —
     * see {@link com.holos.provider.whatsapp.TwilioWhatsAppClient}'s own javadoc.
     */
    public static WhatsAppMessage buttons(
            String tenantId, String toPhoneNumber, String body, List<WhatsAppButton> buttons,
            String templateName, Map<String, String> templateVariables
    ) {
        return new WhatsAppMessage(tenantId, toPhoneNumber, body, WhatsAppMessageType.BUTTONS,
                templateName, null, templateVariables, null, null, buttons, List.of());
    }

    public static WhatsAppMessage list(
            String tenantId, String toPhoneNumber, String body, List<WhatsAppListSection> sections
    ) {
        return list(tenantId, toPhoneNumber, body, sections, null, Map.of());
    }

    /** See {@link #buttons(String, String, String, List, String, Map)} — identical reasoning applies
     * to list messages. */
    public static WhatsAppMessage list(
            String tenantId, String toPhoneNumber, String body, List<WhatsAppListSection> sections,
            String templateName, Map<String, String> templateVariables
    ) {
        return new WhatsAppMessage(tenantId, toPhoneNumber, body, WhatsAppMessageType.LIST,
                templateName, null, templateVariables, null, null, List.of(), sections);
    }
}

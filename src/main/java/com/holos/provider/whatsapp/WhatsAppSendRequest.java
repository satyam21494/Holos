package com.holos.provider.whatsapp;

import java.util.List;
import java.util.Map;

public record WhatsAppSendRequest(
        String toPhoneNumber,
        WhatsAppMessageType messageType,
        String body,
        String templateId,
        String templateName,
        String language,
        Map<String, String> variables,
        String mediaUrl,
        String mediaMimeType,
        List<WhatsAppButton> buttons,
        List<WhatsAppListSection> listSections,
        boolean sessionWindowOpen
) { }

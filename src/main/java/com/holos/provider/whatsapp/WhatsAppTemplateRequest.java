package com.holos.provider.whatsapp;

import java.util.List;

public record WhatsAppTemplateRequest(
        String name,
        String language,
        WhatsAppTemplateCategory category,
        String headerText,
        String bodyText,
        String footerText,
        String mediaUrl,
        List<WhatsAppButton> buttons,
        List<WhatsAppListSection> listSections,
        String providerTemplateId
) { }

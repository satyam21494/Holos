package com.holos.provider.whatsapp;

import java.util.List;

public record WhatsAppListSection(String title, List<WhatsAppListItem> items) {
    public WhatsAppListSection {
        if (title == null || title.isBlank() || title.length() > 24) {
            throw new IllegalArgumentException("WhatsApp list section title must be 1-24 characters");
        }
        if (items == null || items.isEmpty() || items.size() > 10) {
            throw new IllegalArgumentException("WhatsApp list sections must contain 1-10 items");
        }
        items = List.copyOf(items);
    }
}

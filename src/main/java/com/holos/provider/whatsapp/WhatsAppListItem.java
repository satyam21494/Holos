package com.holos.provider.whatsapp;

public record WhatsAppListItem(String id, String title, String description) {
    public WhatsAppListItem {
        if (id == null || id.isBlank() || id.length() > 200) {
            throw new IllegalArgumentException("WhatsApp list item id must be 1-200 characters");
        }
        if (title == null || title.isBlank() || title.length() > 24) {
            throw new IllegalArgumentException("WhatsApp list item title must be 1-24 characters");
        }
        if (description != null && description.length() > 72) {
            throw new IllegalArgumentException("WhatsApp list item description must be at most 72 characters");
        }
    }
}

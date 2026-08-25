package com.holos.provider.whatsapp;

import java.util.Objects;

public record WhatsAppButton(String id, String title) {
    public WhatsAppButton {
        if (id == null || id.isBlank() || id.length() > 200) {
            throw new IllegalArgumentException("WhatsApp button id must be 1-200 characters");
        }
        if (title == null || title.isBlank() || title.length() > 20) {
            throw new IllegalArgumentException("WhatsApp button title must be 1-20 characters");
        }
        Objects.requireNonNull(id);
        Objects.requireNonNull(title);
    }
}

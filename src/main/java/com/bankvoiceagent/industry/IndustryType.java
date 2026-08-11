package com.bankvoiceagent.industry;

import java.util.Arrays;
import java.util.Locale;

public enum IndustryType {
    CONSUMER_SERVICES("consumer-services", "Consumer services", "Appointments, support, dispatch, and payment conversations."),
    FINANCIAL_SERVICES("financial-services", "Financial services", "Account, payment, lending, and regulated service conversations."),
    HEALTHCARE("healthcare", "Healthcare", "Scheduling, patient support, and care-navigation conversations."),
    HOTELS("hotels", "Hotels", "Reservations, guest services, and stay-support conversations."),
    INSURANCE("insurance", "Insurance", "Policy, claims, coverage, and renewal conversations."),
    RESTAURANTS("restaurants", "Restaurants", "Reservations, ordering, delivery, and guest-support conversations."),
    RETAIL("retail", "Retail", "Orders, returns, delivery, product, and store-support conversations."),
    TELECOM("telecom", "Telecom", "Plan, billing, service, outage, and technical-support conversations."),
    UTILITIES("utilities", "Utilities", "Billing, service requests, outages, and field-service conversations.");

    private final String slug;
    private final String displayName;
    private final String description;

    IndustryType(String slug, String displayName, String description) {
        this.slug = slug;
        this.displayName = displayName;
        this.description = description;
    }

    public String slug() {
        return slug;
    }

    public String displayName() {
        return displayName;
    }

    public String description() {
        return description;
    }

    public static IndustryType from(String value) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("industry is required");
        }
        String normalized = value.trim().toLowerCase(Locale.ROOT);
        return Arrays.stream(values())
                .filter(type -> type.slug.equals(normalized) || type.name().equalsIgnoreCase(normalized))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Unsupported industry: " + value));
    }
}

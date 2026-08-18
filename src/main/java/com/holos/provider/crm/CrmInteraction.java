package com.holos.provider.crm;

import java.time.Instant;
import java.util.Objects;

/** The smallest real shape a customer interaction needs to sync to any of the four supported CRMs:
 * enough to upsert a contact/lead by phone number and log what happened against it. Deliberately
 * not a full call transcript or every field this codebase knows about a session — a CRM activity
 * note, not a data export. */
public record CrmInteraction(
        String tenantId,
        String customerPhoneNumber,
        String customerName,
        String summary,
        Instant occurredAt
) {

    public CrmInteraction {
        Objects.requireNonNull(tenantId, "tenantId");
        Objects.requireNonNull(customerPhoneNumber, "customerPhoneNumber");
        Objects.requireNonNull(summary, "summary");
        Objects.requireNonNull(occurredAt, "occurredAt");
    }
}

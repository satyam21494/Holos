package com.bankvoiceagent.industry.telecom;

import java.time.Instant;

/**
 * A trouble ticket, shaped on TMF621. {@code severity} and {@code expectedResolutionDate} are the
 * fields a customer actually asks about on a call.
 */
public record TroubleTicket(
        String ticketReference,
        TroubleTicketStatus status,
        String severity,
        String description,
        Instant expectedResolutionDate
) {
}

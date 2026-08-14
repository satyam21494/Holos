package com.bankvoiceagent.industry.telecom;

/**
 * Ticket state, using the TM Forum TMF621 Trouble Ticket status vocabulary rather than an invented
 * one, so an adapter over a real telecom OSS maps values directly.
 *
 * @see <a href="https://www.tmforum.org/resources/specification/tmf621-trouble-ticket-management-api-rest-specification-r19-0-0/">TMF621 Trouble Ticket Management API</a>
 */
public enum TroubleTicketStatus {
    ACKNOWLEDGED,
    REJECTED,
    PENDING,
    HELD,
    IN_PROGRESS,
    CANCELLED,
    CLOSED,
    RESOLVED
}

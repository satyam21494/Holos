package com.bankvoiceagent.integration;

public record TicketResult(boolean created, String ticketId, String message) {

    public static TicketResult created(String ticketId) {
        return new TicketResult(true, ticketId, "Ticket created.");
    }

    public static TicketResult failed(String message) {
        return new TicketResult(false, null, message);
    }
}

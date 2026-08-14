package com.bankvoiceagent.integration;

/**
 * Ticketing/case system boundary, used when a conversation needs follow-up that cannot complete on
 * the call.
 */
public interface TicketingPort {

    TicketResult createTicket(TicketRequest request);

    String providerName();
}

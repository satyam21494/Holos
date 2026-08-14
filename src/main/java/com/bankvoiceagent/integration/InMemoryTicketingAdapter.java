package com.bankvoiceagent.integration;

import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(name = "agent.integration.ticketing.provider", havingValue = "memory", matchIfMissing = true)
public class InMemoryTicketingAdapter implements TicketingPort {

    private final Map<String, TicketRequest> tickets = new ConcurrentHashMap<>();

    @Override
    public TicketResult createTicket(TicketRequest request) {
        if (request.tenantId() == null || request.tenantId().isBlank()) {
            return TicketResult.failed("A tenant is required to raise a ticket.");
        }
        String id = "tkt_" + UUID.randomUUID();
        tickets.put(id, request);
        return TicketResult.created(id);
    }

    @Override
    public String providerName() {
        return "memory";
    }

    public Optional<TicketRequest> ticket(String ticketId) {
        return Optional.ofNullable(tickets.get(ticketId));
    }
}

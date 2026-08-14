package com.bankvoiceagent.industry.telecom;

import java.time.Duration;
import java.time.Instant;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

/**
 * Default telecom adapter. A subscriber reference containing "outage" sits inside a known area
 * outage, so the duplicate-suppression branch can be exercised.
 */
@Component
@ConditionalOnProperty(name = "agent.telecom.provider", havingValue = "mock", matchIfMissing = true)
public class MockNetworkServiceClient implements NetworkServiceClient {

    private final Map<String, TroubleTicket> tickets = new ConcurrentHashMap<>();

    @Override
    public Optional<TroubleTicket> knownAreaOutage(String tenantId, String subscriberReference) {
        if (subscriberReference == null
                || !subscriberReference.toLowerCase(Locale.ROOT).contains("outage")) {
            return Optional.empty();
        }
        return Optional.of(new TroubleTicket(
                "TT-AREA-1001",
                TroubleTicketStatus.IN_PROGRESS,
                "major",
                "An area outage is affecting broadband in your exchange.",
                Instant.now().plus(Duration.ofHours(6))
        ));
    }

    @Override
    public Optional<TroubleTicket> findTicket(String tenantId, String ticketReference) {
        return Optional.ofNullable(tickets.get(key(tenantId, ticketReference)));
    }

    @Override
    public String raiseTicket(String tenantId, String subscriberReference, String description) {
        String reference = "TT-" + UUID.randomUUID();
        tickets.put(key(tenantId, reference), new TroubleTicket(
                reference,
                TroubleTicketStatus.ACKNOWLEDGED,
                "minor",
                description,
                Instant.now().plus(Duration.ofHours(48))
        ));
        return reference;
    }

    @Override
    public String providerName() {
        return "mock";
    }

    private String key(String tenantId, String value) {
        return tenantId + "|" + value;
    }
}

package com.holos.metering;

import com.holos.events.DomainEvent;
import com.holos.events.EventPublisher;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/**
 * The single entry point for recording usage. Everything that bills a tenant for anything should
 * call this rather than the ledger repository or {@link MeteringPort} directly.
 *
 * <p>Three things happen for every event, in order: it is persisted to the local, append-only
 * ledger (the source of truth regardless of provider configuration); it is published as a domain
 * event through the existing outbox ({@link EventPublisher}), so usage is auditable and replayable
 * through the same transactional-outbox path as every other domain fact rather than a parallel
 * mechanism; and it is forwarded to whatever external {@link MeteringPort} the tenant has
 * configured.
 *
 * <p>This is deliberately the resilience boundary: nothing thrown by ledger persistence, event
 * publication, or the metering port is allowed to escape {@link #record}. Usage recording is a
 * commercial concern, not a safety one, and a billing-side failure must never be the reason a call
 * cannot end cleanly.
 */
@Component
public class UsageRecorder {

    private static final Logger log = LoggerFactory.getLogger(UsageRecorder.class);

    public static final String USAGE_RECORDED_EVENT = "usage.recorded";

    private final UsageLedgerRepository ledgerRepository;
    private final EventPublisher eventPublisher;
    private final MeteringPort meteringPort;

    public UsageRecorder(
            UsageLedgerRepository ledgerRepository,
            EventPublisher eventPublisher,
            MeteringPort meteringPort
    ) {
        this.ledgerRepository = ledgerRepository;
        this.eventPublisher = eventPublisher;
        this.meteringPort = meteringPort;
    }

    public void record(UsageEvent event) {
        try {
            ledgerRepository.save(new UsageLedgerEntry(event));
            eventPublisher.publish(DomainEvent.forTenant(
                    USAGE_RECORDED_EVENT,
                    event.callId(),
                    event.tenantId(),
                    Map.of(
                            "component", event.component().name(),
                            "quantity", event.quantity().toPlainString(),
                            "unit", event.unit()
                    )
            ));
            meteringPort.record(event);
        } catch (Exception exception) {
            log.error(
                    "Failed to record usage tenantId={} callId={} component={}: {}",
                    event.tenantId(), event.callId(), event.component(), exception.getMessage(), exception
            );
        }
    }
}

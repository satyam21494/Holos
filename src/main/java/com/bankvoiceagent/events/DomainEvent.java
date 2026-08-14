package com.bankvoiceagent.events;

import com.bankvoiceagent.tenant.context.TenantContextHolder;
import java.time.Instant;
import java.util.Map;

public record DomainEvent(
        String type,
        String aggregateId,
        String tenantId,
        Instant occurredAt,
        Map<String, String> payload
) {

    /**
     * Creates an event carrying the tenant bound to the current request, when there is one. Callers
     * that already know the tenant should prefer {@link #forTenant} so audit evidence is never
     * dependent on ambient state.
     */
    public static DomainEvent now(String type, String aggregateId, Map<String, String> payload) {
        return new DomainEvent(
                type,
                aggregateId,
                TenantContextHolder.current().map(context -> context.tenantId()).orElse(null),
                Instant.now(),
                Map.copyOf(payload)
        );
    }

    public static DomainEvent forTenant(
            String type,
            String aggregateId,
            String tenantId,
            Map<String, String> payload
    ) {
        return new DomainEvent(type, aggregateId, tenantId, Instant.now(), Map.copyOf(payload));
    }
}

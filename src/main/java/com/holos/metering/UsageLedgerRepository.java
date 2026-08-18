package com.holos.metering;

import java.time.Instant;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface UsageLedgerRepository extends JpaRepository<UsageLedgerEntry, Long> {

    /**
     * Filtered by tenant and call together, so a call belonging to another tenant can never leak
     * its usage rows to a caller who only proved ownership of the call id string.
     */
    List<UsageLedgerEntry> findByTenantIdAndCallId(String tenantId, String callId);

    /** Every usage row for a tenant within a billing period, across every call. */
    List<UsageLedgerEntry> findByTenantIdAndOccurredAtBetween(String tenantId, Instant periodStart, Instant periodEnd);
}

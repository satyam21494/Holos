package com.bankvoiceagent.industry.telecom;

import java.util.Optional;

/**
 * Telecom OSS boundary, modelled on TM Forum Open APIs: trouble tickets (TMF621) for faults, plus
 * area-level outage state that a fault report should check before raising a duplicate.
 */
public interface NetworkServiceClient {

    /** Known area outage affecting this subscriber, if any. */
    Optional<TroubleTicket> knownAreaOutage(String tenantId, String subscriberReference);

    Optional<TroubleTicket> findTicket(String tenantId, String ticketReference);

    /** Raises a fault ticket; returns the OSS reference. */
    String raiseTicket(String tenantId, String subscriberReference, String description);

    String providerName();
}

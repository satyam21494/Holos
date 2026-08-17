package com.holos.events;

import java.util.List;

/**
 * The transport boundary {@link ClickHouseOutboxRelay} depends on rather than an HTTP client
 * directly — the same "the relay owns retry bookkeeping, the client owns the wire protocol" split
 * {@code PostCallAnalysisDeliveryRelay}/{@code WebhookToolInvoker} already establish. Lets the
 * relay's polling/marking-synced logic be tested against a mock without a real ClickHouse server.
 */
public interface ClickHouseSinkClient {

    /**
     * Inserts every row in one batch, all-or-nothing — ClickHouse itself processes a single
     * {@code INSERT ... FORMAT JSONEachRow} request as one block, so there is no meaningful partial
     * success to report back; a failure throws and the whole batch is retried together on the
     * relay's next scheduled poll.
     */
    void insert(List<CallEventRow> rows);
}

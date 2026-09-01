package com.holos.card;

public interface BankCardClient {

    String blockPrimaryCard(String customerId, String reason);

    /** The reversal path {@link #blockPrimaryCard} never had one -- lets platform staff correct a
     * false-positive block from the admin dashboard without a database edit. */
    void unblockPrimaryCard(String customerId);
}

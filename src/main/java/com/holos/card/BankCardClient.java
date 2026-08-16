package com.holos.card;

public interface BankCardClient {

    String blockPrimaryCard(String customerId, String reason);
}

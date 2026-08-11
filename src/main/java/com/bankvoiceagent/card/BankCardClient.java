package com.bankvoiceagent.card;

public interface BankCardClient {

    String blockPrimaryCard(String customerId, String reason);
}

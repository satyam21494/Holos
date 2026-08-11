package com.bankvoiceagent.card;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(name = "agent.bank-api.provider", havingValue = "mock", matchIfMissing = true)
public class MockBankCardClient implements BankCardClient {

    @Override
    public String blockPrimaryCard(String customerId, String reason) {
        return "**** **** **** 4242";
    }
}

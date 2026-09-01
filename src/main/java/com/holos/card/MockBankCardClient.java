package com.holos.card;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(name = "agent.bank-api.provider", havingValue = "mock", matchIfMissing = true)
public class MockBankCardClient implements BankCardClient {

    @Override
    public String blockPrimaryCard(String customerId, String reason) {
        return "**** **** **** 4242";
    }

    @Override
    public void unblockPrimaryCard(String customerId) {
        // No state to mutate against a mock core-banking backend -- the real work of tracking the
        // reversal lives in CardBlockCase itself, via CardBlockWorkflowService.unblockCard.
    }
}

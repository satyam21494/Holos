package com.bankvoiceagent.balance;

import java.math.BigDecimal;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(name = "agent.bank-api.provider", havingValue = "mock", matchIfMissing = true)
public class MockBankAccountClient implements BankAccountClient {

    @Override
    public AccountBalance getBalance(String customerId, String accountType) {
        return new AccountBalance(
                "****6789",
                new BigDecimal("128450.75"),
                new BigDecimal("130000.00"),
                "INR"
        );
    }
}

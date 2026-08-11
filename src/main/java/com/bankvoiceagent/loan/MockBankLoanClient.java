package com.bankvoiceagent.loan;

import java.math.BigDecimal;
import java.time.LocalDate;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(name = "agent.bank-api.provider", havingValue = "mock", matchIfMissing = true)
public class MockBankLoanClient implements BankLoanClient {

    @Override
    public LoanEmiSnapshot getEmiSnapshot(String customerId, String loanType) {
        return new LoanEmiSnapshot(
                "****2222",
                "Home Loan",
                new BigDecimal("2450000.00"),
                new BigDecimal("42150.00"),
                LocalDate.of(2026, 8, 5),
                "INR"
        );
    }
}

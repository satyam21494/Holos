package com.bankvoiceagent.loan;

public interface BankLoanClient {

    LoanEmiSnapshot getEmiSnapshot(String customerId, String loanType);
}

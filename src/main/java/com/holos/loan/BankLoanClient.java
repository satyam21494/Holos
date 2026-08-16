package com.holos.loan;

public interface BankLoanClient {

    LoanEmiSnapshot getEmiSnapshot(String customerId, String loanType);
}

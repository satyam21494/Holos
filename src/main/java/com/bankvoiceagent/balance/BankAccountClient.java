package com.bankvoiceagent.balance;

public interface BankAccountClient {

    AccountBalance getBalance(String customerId, String accountType);
}

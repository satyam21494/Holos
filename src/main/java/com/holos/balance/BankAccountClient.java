package com.holos.balance;

public interface BankAccountClient {

    AccountBalance getBalance(String customerId, String accountType);
}

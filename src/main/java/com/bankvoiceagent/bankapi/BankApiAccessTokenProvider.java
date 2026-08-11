package com.bankvoiceagent.bankapi;

public interface BankApiAccessTokenProvider {

    String getAccessToken();

    void invalidate();
}

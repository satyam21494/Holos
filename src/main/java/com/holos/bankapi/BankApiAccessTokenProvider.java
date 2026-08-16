package com.holos.bankapi;

public interface BankApiAccessTokenProvider {

    String getAccessToken();

    void invalidate();
}

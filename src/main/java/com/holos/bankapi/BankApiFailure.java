package com.holos.bankapi;

public enum BankApiFailure {
    CONFIGURATION,
    AUTHENTICATION,
    TIMEOUT,
    RATE_LIMITED,
    REJECTED,
    UNAVAILABLE,
    INVALID_RESPONSE
}

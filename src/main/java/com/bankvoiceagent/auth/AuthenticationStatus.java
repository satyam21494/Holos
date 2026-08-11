package com.bankvoiceagent.auth;

public enum AuthenticationStatus {
    OTP_REQUIRED,
    OTP_SENT,
    BIOMETRIC_REQUIRED,
    VERIFIED,
    FAILED,
    ESCALATED,
    EXPIRED
}

package com.bankvoiceagent.auth;

public interface OtpServiceClient {

    OtpChallenge sendOtp(String customerId, String purpose);

    boolean verifyOtp(String challengeId, String otpCode);
}

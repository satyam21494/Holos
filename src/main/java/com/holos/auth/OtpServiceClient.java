package com.holos.auth;

public interface OtpServiceClient {

    OtpChallenge sendOtp(String customerId, String purpose);

    boolean verifyOtp(String challengeId, String otpCode);
}

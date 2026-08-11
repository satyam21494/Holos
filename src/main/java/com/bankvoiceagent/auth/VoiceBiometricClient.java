package com.bankvoiceagent.auth;

public interface VoiceBiometricClient {

    VoiceBiometricResult verify(String customerId, String callSessionId, String assertionToken);
}

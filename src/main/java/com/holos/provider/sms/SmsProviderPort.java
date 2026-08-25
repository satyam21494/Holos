package com.holos.provider.sms;

public interface SmsProviderPort {

    void send(SmsMessage message);

    /** Compatibility-preserving result path used by the delivery ledger. */
    default SmsSendResult sendWithResult(SmsMessage message) {
        send(message);
        return new SmsSendResult(null, "ACCEPTED");
    }
}

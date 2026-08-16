package com.holos.provider.sms;

public interface SmsProviderPort {

    void send(SmsMessage message);
}

package com.holos.provider.sms;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

/**
 * Default {@link SmsProviderPort}: logs rather than sends. Real adapters (Exotel/Gupshup for India,
 * Twilio for Global) are Stage 7 work.
 */
@Component
@ConditionalOnProperty(name = "agent.provider.sms", havingValue = "mock", matchIfMissing = true)
public class MockSmsProviderPort implements SmsProviderPort {

    private static final Logger log = LoggerFactory.getLogger(MockSmsProviderPort.class);

    @Override
    public void send(SmsMessage message) {
        log.info(
                "SMS not sent (no provider configured) tenantId={} to={} bodyLength={}",
                message.tenantId(), message.toPhoneNumber(), message.body().length()
        );
    }
}

package com.holos.provider.whatsapp;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

/**
 * Default {@link WhatsAppProviderPort}: logs rather than sends. Real adapters (Gupshup official BSP
 * for India, Twilio WhatsApp Business API for Global) are Stage 7 work.
 */
@Component
@ConditionalOnProperty(name = "agent.provider.whatsapp", havingValue = "mock", matchIfMissing = true)
public class MockWhatsAppProviderPort implements WhatsAppProviderPort {

    private static final Logger log = LoggerFactory.getLogger(MockWhatsAppProviderPort.class);

    @Override
    public void send(WhatsAppMessage message) {
        log.info(
                "WhatsApp message not sent (no provider configured) tenantId={} to={} type={} bodyLength={}",
                message.tenantId(), message.toPhoneNumber(), message.messageType(), message.body().length()
        );
    }
}

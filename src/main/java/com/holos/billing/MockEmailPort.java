package com.holos.billing;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

/** Default {@link EmailPort}: logs only, sends nothing real. The same "don't fabricate a
 * provider-side confirmation" discipline every other mock adapter in this codebase follows -- no
 * message id is invented, because none exists. */
@Component
@ConditionalOnProperty(name = "agent.provider.email", havingValue = "mock", matchIfMissing = true)
public class MockEmailPort implements EmailPort {

    private static final Logger log = LoggerFactory.getLogger(MockEmailPort.class);

    @Override
    public void send(String to, String subject, String bodyText, EmailAttachment attachment) {
        log.info("Mock email: no real email sent to={} subject={} attachment={}",
                to, subject, attachment == null ? "none" : attachment.filename());
    }
}

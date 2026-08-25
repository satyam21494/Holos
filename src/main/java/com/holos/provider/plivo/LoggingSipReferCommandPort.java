package com.holos.provider.plivo;

import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

/** Safe default until a SIP dialog owner is deployed. Never logs the full REFER body or target. */
@Component
@ConditionalOnProperty(name = "agent.voice.plivo.refer-transport", havingValue = "logging", matchIfMissing = true)
public class LoggingSipReferCommandPort implements SipReferCommandPort {
    private static final Logger log = LoggerFactory.getLogger(LoggingSipReferCommandPort.class);
    @Override public PlivoSipReferResult send(PlivoSipReferCommand command) {
        String reference = "sip_refer_" + UUID.randomUUID();
        log.info("SIP REFER queued reference={} session={} callId={}", reference, command.sessionId(), command.callId());
        return PlivoSipReferResult.accepted(reference);
    }
}

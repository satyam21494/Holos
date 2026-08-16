package com.holos.provider.dtmf;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

/**
 * Default {@link DtmfInjectionPort}: logs rather than plays a real tone. A real adapter needs a
 * telephony provider that can inject audio into an already-bridged call (Exotel/Twilio's
 * play-digits APIs) — Stage 7 work, the same class of decision as every other real provider adapter
 * in this codebase.
 */
@Component
@ConditionalOnProperty(name = "agent.provider.dtmf", havingValue = "mock", matchIfMissing = true)
public class MockDtmfInjectionPort implements DtmfInjectionPort {

    private static final Logger log = LoggerFactory.getLogger(MockDtmfInjectionPort.class);

    @Override
    public void inject(DtmfInjectionRequest request) {
        log.info(
                "DTMF not injected (no provider configured) tenantId={} sessionId={} digitCount={}",
                request.tenantId(), request.sessionId(), request.digits().length()
        );
    }
}

package com.holos.metering;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

/**
 * Default {@link MeteringPort}: records that forwarding would have happened, without an external
 * billing platform configured. The local ledger ({@link UsageLedgerEntry}) is still written
 * regardless — this only stands in for the provider a tenant has not set up yet.
 */
@Component
@ConditionalOnProperty(name = "agent.metering.provider", havingValue = "mock", matchIfMissing = true)
public class MockMeteringPort implements MeteringPort {

    private static final Logger log = LoggerFactory.getLogger(MockMeteringPort.class);

    @Override
    public void record(UsageEvent event) {
        log.info(
                "Usage recorded locally only (no metering provider configured) tenantId={} callId={} "
                        + "component={} quantity={} unit={}",
                event.tenantId(), event.callId(), event.component(), event.quantity(), event.unit()
        );
    }
}

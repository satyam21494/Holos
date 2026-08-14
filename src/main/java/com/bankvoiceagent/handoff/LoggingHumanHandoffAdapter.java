package com.bankvoiceagent.handoff;

import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

/**
 * Default adapter: records that a handoff was raised and accepts it, so the platform runs
 * end-to-end without a telephony or CCaaS integration configured.
 *
 * <p>Logs identifiers and state only — never the transcript or summary body, which would put
 * conversation content into log storage that has different retention and access rules than the
 * session store.
 */
@Component
@ConditionalOnProperty(
        name = "agent.handoff.provider",
        havingValue = "logging",
        matchIfMissing = true
)
public class LoggingHumanHandoffAdapter implements HumanHandoffPort {

    private static final Logger log = LoggerFactory.getLogger(LoggingHumanHandoffAdapter.class);

    @Override
    public HandoffResult transfer(HandoffRequest request) {
        HandoffSummary summary = request.summary();
        String reference = "handoff_" + UUID.randomUUID();
        log.info(
                "Human handoff raised reference={} tenant={} session={} channel={} reason={} verification={} intent={}",
                reference,
                summary.tenantId(),
                summary.sessionId(),
                request.channel(),
                summary.escalationReason(),
                summary.verification(),
                summary.detectedIntent()
        );
        return HandoffResult.accepted(reference, "A specialist has been notified.");
    }

    @Override
    public String providerName() {
        return "logging";
    }
}

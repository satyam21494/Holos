package com.bankvoiceagent.realtime;

import com.bankvoiceagent.domain.CallSession;
import com.bankvoiceagent.observability.OperationalMetrics;
import java.time.Duration;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(name = "agent.realtime.provider", havingValue = "mock", matchIfMissing = true)
public class MockRealtimeSessionClient implements RealtimeSessionClient {

    private static final Logger log = LoggerFactory.getLogger(MockRealtimeSessionClient.class);

    private final OperationalMetrics operationalMetrics;

    @Autowired
    public MockRealtimeSessionClient(OperationalMetrics operationalMetrics) {
        this.operationalMetrics = operationalMetrics;
    }

    public MockRealtimeSessionClient() {
        this.operationalMetrics = null;
    }

    @Override
    public void startSession(CallSession session, String systemInstructions) {
        recordSuccess();
        log.info("Started mock realtime session id={} caller={}", session.getSessionId(), session.getCallerPhoneNumber());
        log.debug("Mock realtime instructions: {}", systemInstructions);
    }

    @Override
    public void sendAgentText(CallSession session, String text) {
        recordSuccess();
        log.info("Mock agent response session={} text={}", session.getSessionId(), text);
    }

    @Override
    public void endSession(CallSession session) {
        recordSuccess();
        log.info("Ended mock realtime session id={}", session.getSessionId());
    }

    private void recordSuccess() {
        if (operationalMetrics != null) {
            operationalMetrics.recordAiProvider(Duration.ZERO, "success");
        }
    }
}

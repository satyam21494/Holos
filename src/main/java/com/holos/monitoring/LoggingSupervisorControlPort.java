package com.holos.monitoring;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/** Safe default until a tenant connects a CCaaS/SIP coaching adapter. */
@Component
public class LoggingSupervisorControlPort implements SupervisorControlPort {
    private static final Logger log = LoggerFactory.getLogger(LoggingSupervisorControlPort.class);
    @Override public SupervisorControlResult send(String tenantId, String sessionId, String operatorUser,
                                                   String targetUser, SupervisorActionType actionType, String message) {
        log.info("Supervisor {} queued tenant={} session={} target={} messageLength={}", actionType, tenantId,
                sessionId, targetUser, message == null ? 0 : message.length());
        return new SupervisorControlResult(true, "control_" + java.util.UUID.randomUUID(), "Supervisor instruction accepted");
    }
    @Override public String providerName() { return "holos-control-plane"; }
}

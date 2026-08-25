package com.holos.monitoring;

/** Provider boundary for a supervisor whisper or coaching instruction. */
public interface SupervisorControlPort {
    SupervisorControlResult send(String tenantId, String sessionId, String operatorUser, String targetUser,
                                 SupervisorActionType actionType, String message);
    String providerName();
}

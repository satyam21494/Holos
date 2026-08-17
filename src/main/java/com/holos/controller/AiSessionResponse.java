package com.holos.controller;

import com.holos.auth.AuthenticationMethod;
import com.holos.auth.AuthenticationStatus;
import com.holos.domain.CallIntent;
import com.holos.domain.CallSession;
import com.holos.domain.CustomerVerification;

public record AiSessionResponse(
        String sessionId,
        String tenantId,
        String channel,
        String customerId,
        String authenticationSessionId,
        AuthenticationStatus authenticationStatus,
        AuthenticationMethod requiredAuthenticationMethod,
        CustomerVerification verification,
        CallIntent currentIntent,
        String memorySummary
) {

    static AiSessionResponse from(CallSession session) {
        return new AiSessionResponse(
                session.getSessionId(),
                session.getTenantId(),
                session.getChannel(),
                session.getCustomerId(),
                session.getAuthenticationSessionId(),
                session.getAuthenticationStatus(),
                session.getRequiredAuthenticationMethod(),
                session.getVerification(),
                session.getCurrentIntent(),
                session.memorySummary()
        );
    }
}

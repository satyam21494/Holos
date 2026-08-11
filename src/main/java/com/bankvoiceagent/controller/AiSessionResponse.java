package com.bankvoiceagent.controller;

import com.bankvoiceagent.auth.AuthenticationMethod;
import com.bankvoiceagent.auth.AuthenticationStatus;
import com.bankvoiceagent.domain.CallIntent;
import com.bankvoiceagent.domain.CallSession;
import com.bankvoiceagent.domain.CustomerVerification;

public record AiSessionResponse(
        String sessionId,
        String tenantId,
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

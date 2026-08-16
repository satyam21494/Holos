package com.holos.service;

import static org.assertj.core.api.Assertions.assertThat;

import com.holos.auth.AuthenticationMethod;
import com.holos.auth.AuthenticationStatus;
import com.holos.auth.CustomerAuthenticationView;
import com.holos.auth.KycStatus;
import com.holos.auth.RiskLevel;
import com.holos.domain.CallIntent;
import com.holos.domain.CallSession;
import com.holos.domain.EscalationReason;
import java.time.Instant;
import org.junit.jupiter.api.Test;

class PolicyGuardrailServiceTest {

    private final PolicyGuardrailService guardrails = new PolicyGuardrailService();

    @Test
    void doesNotEscalateInitialUnverifiedAccountData() {
        CallSession session = new CallSession("call-1", "+15551234567");

        EscalationReason reason = guardrails.escalationReason(session, CallIntent.BALANCE_INQUIRY, "what is my balance");

        assertThat(reason).isNull();
    }

    @Test
    void escalatesRepeatedVerificationFailure() {
        CallSession session = new CallSession("call-1", "+15551234567");
        session.updateAuthentication(new CustomerAuthenticationView(
                "auth-call-1",
                "call-1",
                "cust-5551234567",
                KycStatus.VERIFIED,
                RiskLevel.LOW,
                AuthenticationMethod.OTP,
                null,
                AuthenticationStatus.FAILED,
                "******4567",
                2,
                0,
                Instant.now().plusSeconds(600)
        ));

        EscalationReason reason = guardrails.escalationReason(
                session,
                CallIntent.BALANCE_INQUIRY,
                "what is my balance"
        );

        assertThat(reason).isEqualTo(EscalationReason.VERIFICATION_FAILED);
    }

    @Test
    void escalatesFraudReports() {
        CallSession session = new CallSession("call-1", "+15551234567");

        EscalationReason reason = guardrails.escalationReason(session, CallIntent.FRAUD_REPORT, "I see unauthorized charges");

        assertThat(reason).isEqualTo(EscalationReason.FRAUD_OR_DISPUTE);
    }
}

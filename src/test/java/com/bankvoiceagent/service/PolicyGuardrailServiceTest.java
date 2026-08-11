package com.bankvoiceagent.service;

import static org.assertj.core.api.Assertions.assertThat;

import com.bankvoiceagent.auth.AuthenticationMethod;
import com.bankvoiceagent.auth.AuthenticationStatus;
import com.bankvoiceagent.auth.CustomerAuthenticationView;
import com.bankvoiceagent.auth.KycStatus;
import com.bankvoiceagent.auth.RiskLevel;
import com.bankvoiceagent.domain.CallIntent;
import com.bankvoiceagent.domain.CallSession;
import com.bankvoiceagent.domain.EscalationReason;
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

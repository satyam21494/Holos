package com.holos.flagging;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.holos.domain.CallFlagReason;
import com.holos.domain.CallSession;
import com.holos.domain.SentimentSignal;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@Transactional
class CallFlagPolicyServiceTest {

    private static final String TENANT_A = "acme-bank";
    private static final String TENANT_B = "other-bank";

    @Autowired
    private CallFlagPolicyService service;

    @Test
    void aTenantWithNoPolicyConfiguredNeverFlags() {
        CallSession session = new CallSession("call-1", "+15551234567", TENANT_A);
        session.updateSentiment(SentimentSignal.DISTRESSED);

        service.evaluate(session);

        assertThat(session.isFlaggedForReview()).isFalse();
    }

    @Test
    void flagsOnceTheConfiguredThresholdIsReached() {
        service.configure(TENANT_A, SentimentSignal.FRUSTRATED);
        CallSession session = new CallSession("call-1", "+15551234567", TENANT_A);
        session.updateSentiment(SentimentSignal.FRUSTRATED);

        service.evaluate(session);

        assertThat(session.isFlaggedForReview()).isTrue();
        assertThat(session.getFlagReason()).isEqualTo(CallFlagReason.SENTIMENT_THRESHOLD_REACHED);
    }

    @Test
    void aSeverityBelowTheConfiguredThresholdDoesNotFlag() {
        service.configure(TENANT_A, SentimentSignal.DISTRESSED);
        CallSession session = new CallSession("call-1", "+15551234567", TENANT_A);
        session.updateSentiment(SentimentSignal.FRUSTRATED);

        service.evaluate(session);

        assertThat(session.isFlaggedForReview()).isFalse();
    }

    @Test
    void aTenantsPolicyDoesNotAffectAnotherTenantsCall() {
        service.configure(TENANT_A, SentimentSignal.FRUSTRATED);
        CallSession session = new CallSession("call-1", "+15551234567", TENANT_B);
        session.updateSentiment(SentimentSignal.DISTRESSED);

        service.evaluate(session);

        assertThat(session.isFlaggedForReview()).isFalse();
    }

    @Test
    void reconfiguringReplacesThePreviousThreshold() {
        service.configure(TENANT_A, SentimentSignal.DISTRESSED);
        service.configure(TENANT_A, SentimentSignal.FRUSTRATED);

        assertThat(service.resolveTriggerSentiment(TENANT_A)).contains(SentimentSignal.FRUSTRATED);
    }

    @Test
    void configuringNeutralAsTheThresholdIsRejected() {
        assertThatThrownBy(() -> service.configure(TENANT_A, SentimentSignal.NEUTRAL))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("NEUTRAL");
    }

    @Test
    void configuringANullThresholdIsRejected() {
        assertThatThrownBy(() -> service.configure(TENANT_A, null))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void resolvingAnUnconfiguredTenantReturnsEmpty() {
        Optional<SentimentSignal> resolved = service.resolveTriggerSentiment("never-configured-tenant");

        assertThat(resolved).isEmpty();
    }
}

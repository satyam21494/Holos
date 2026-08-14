package com.bankvoiceagent.handoff;

import static org.assertj.core.api.Assertions.assertThat;

import com.bankvoiceagent.auth.AuthenticationMethod;
import com.bankvoiceagent.auth.AuthenticationStatus;
import com.bankvoiceagent.auth.CustomerAuthenticationView;
import com.bankvoiceagent.auth.KycStatus;
import com.bankvoiceagent.auth.RiskLevel;
import com.bankvoiceagent.domain.CallIntent;
import com.bankvoiceagent.domain.CallSession;
import com.bankvoiceagent.domain.CustomerVerification;
import com.bankvoiceagent.domain.EscalationReason;
import com.bankvoiceagent.events.DomainEvent;
import com.bankvoiceagent.events.EventPublisher;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class HumanHandoffServiceTest {

    private List<DomainEvent> published;
    private EventPublisher publisher;

    @BeforeEach
    void setUp() {
        published = new ArrayList<>();
        publisher = published::add;
    }

    @Test
    void carriesVerificationStateIntentAndWorkflowProgressSoTheCustomerNeedNotRepeatThemselves() {
        CallSession session = verifiedSession();
        session.setCurrentIntent(CallIntent.LOAN_STATUS);
        session.recordToolResult("loan_emi_inquiry", "loan_9001");

        HandoffSummary summary = service(new AcceptingPort()).summarize(session);

        assertThat(summary.verification()).isEqualTo(CustomerVerification.VERIFIED);
        assertThat(summary.verifiedMethod()).isEqualTo(AuthenticationMethod.OTP);
        assertThat(summary.detectedIntent()).isEqualTo(CallIntent.LOAN_STATUS);
        assertThat(summary.workflowProgress()).contains("loan_emi_inquiry (loan_9001)");
    }

    @Test
    void masksTheCallerNumber() {
        HandoffSummary summary = service(new AcceptingPort()).summarize(verifiedSession());

        assertThat(summary.maskedCaller()).endsWith("4567").doesNotContain("15551234567");
    }

    @Test
    void doesNotClaimAVerifiedMethodWhenVerificationNeverSucceeded() {
        CallSession session = new CallSession("call-1", "+15551234567", "acme-bank");
        session.updateAuthentication(authentication(AuthenticationStatus.OTP_SENT, 1));

        HandoffSummary summary = service(new AcceptingPort()).summarize(session);

        assertThat(summary.verifiedMethod()).isNull();
        assertThat(summary.verification()).isNotEqualTo(CustomerVerification.VERIFIED);
        assertThat(summary.verificationAttempts()).isEqualTo(1);
    }

    @Test
    void sharesOnlyTheRedactedTranscriptTail() {
        CallSession session = verifiedSession();
        for (int i = 0; i < 30; i++) {
            session.appendRedactedTranscript("customer", "line " + i);
        }

        HandoffSummary summary = service(new AcceptingPort()).summarize(session);

        assertThat(summary.recentTranscript()).hasSize(12);
        assertThat(summary.recentTranscript().get(11)).contains("line 29");
    }

    @Test
    void auditEventsCarryTenantAndOutcomeButNeverTheTranscript() {
        CallSession session = verifiedSession();
        session.appendRedactedTranscript("customer", "my account has a problem");
        session.requireEscalation(EscalationReason.CUSTOMER_REQUESTED_AGENT);

        service(new AcceptingPort()).handOff(session, HandoffChannel.PSTN, "+18005550000");

        assertThat(published).extracting(DomainEvent::type)
                .containsExactly("HumanHandoffRequested", "HumanHandoffCompleted");
        assertThat(published).allSatisfy(event -> {
            assertThat(event.tenantId()).isEqualTo("acme-bank");
            assertThat(event.payload().values()).noneMatch(value -> value.contains("my account has a problem"));
        });
    }

    @Test
    void aProviderThatThrowsDoesNotTakeTheCallDown() {
        HandoffResult result = service(new ThrowingPort())
                .handOff(verifiedSession(), HandoffChannel.SIP, "sip:agents@example.test");

        assertThat(result.accepted()).isFalse();
        assertThat(result.message()).contains("could not be placed");
        assertThat(published).extracting(DomainEvent::type)
                .containsExactly("HumanHandoffRequested", "HumanHandoffFailed");
    }

    @Test
    void aRejectedTransferIsRecordedAsFailedRatherThanCompleted() {
        HandoffResult result = service(new RejectingPort())
                .handOff(verifiedSession(), HandoffChannel.CCAAS, "queue-42");

        assertThat(result.accepted()).isFalse();
        assertThat(published).extracting(DomainEvent::type).contains("HumanHandoffFailed");
    }

    @Test
    void reportsAPendingConfirmationSoTheHumanKnowsWhatWasAboutToHappen() {
        CallSession session = verifiedSession();
        session.awaitConfirmation(CallIntent.CARD_BLOCK, "block my card");

        HandoffSummary summary = service(new AcceptingPort()).summarize(session);

        assertThat(summary.workflowProgress())
                .anySatisfy(entry -> assertThat(entry).contains("awaiting customer confirmation for CARD_BLOCK"));
    }

    private HumanHandoffService service(HumanHandoffPort port) {
        return new HumanHandoffService(port, publisher);
    }

    private CallSession verifiedSession() {
        CallSession session = new CallSession("call-1", "+15551234567", "acme-bank");
        session.updateAuthentication(authentication(AuthenticationStatus.VERIFIED, 0));
        return session;
    }

    private CustomerAuthenticationView authentication(AuthenticationStatus status, int failedAttempts) {
        return new CustomerAuthenticationView(
                "auth-1",
                "call-1",
                "cust-1",
                KycStatus.VERIFIED,
                RiskLevel.LOW,
                AuthenticationMethod.OTP,
                status == AuthenticationStatus.VERIFIED ? AuthenticationMethod.OTP : null,
                status,
                null,
                failedAttempts,
                3,
                Instant.now().plusSeconds(600)
        );
    }

    private static final class AcceptingPort implements HumanHandoffPort {
        @Override
        public HandoffResult transfer(HandoffRequest request) {
            return HandoffResult.accepted("ref-1", "connected");
        }

        @Override
        public String providerName() {
            return "accepting";
        }
    }

    private static final class RejectingPort implements HumanHandoffPort {
        @Override
        public HandoffResult transfer(HandoffRequest request) {
            return HandoffResult.rejected("no agents available");
        }

        @Override
        public String providerName() {
            return "rejecting";
        }
    }

    private static final class ThrowingPort implements HumanHandoffPort {
        @Override
        public HandoffResult transfer(HandoffRequest request) {
            throw new IllegalStateException("provider exploded");
        }

        @Override
        public String providerName() {
            return "throwing";
        }
    }
}

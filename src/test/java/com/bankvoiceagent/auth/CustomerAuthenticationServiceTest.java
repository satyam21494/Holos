package com.bankvoiceagent.auth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.bankvoiceagent.config.CustomerAuthProperties;
import com.bankvoiceagent.events.DomainEvent;
import com.bankvoiceagent.events.EventPublisher;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.Test;

class CustomerAuthenticationServiceTest {

    @Test
    void lowRiskCustomerCompletesOtpWithoutLeakingCodeIntoAuditEvents() {
        TestContext context = context(RiskLevel.LOW, true);

        CustomerAuthenticationView started = context.service().start(
                "call-low-risk",
                "+919876543210",
                "known-device",
                "TWILIO"
        );
        CustomerAuthenticationView challenged = context.service().requestOtp(
                started.authenticationId(),
                "BALANCE_INQUIRY"
        );
        CustomerAuthenticationView verified = context.service().verifyOtp(
                started.authenticationId(),
                "654321"
        );

        assertThat(started.status()).isEqualTo(AuthenticationStatus.OTP_REQUIRED);
        assertThat(challenged.status()).isEqualTo(AuthenticationStatus.OTP_SENT);
        assertThat(verified.status()).isEqualTo(AuthenticationStatus.VERIFIED);
        assertThat(verified.verifiedMethod()).isEqualTo(AuthenticationMethod.OTP);
        assertThat(context.service().isVerified(
                started.authenticationId(),
                "cust_1001",
                "call-low-risk"
        )).isTrue();
        assertThat(context.service().isVerified(
                started.authenticationId(),
                "cust_1001",
                "different-call"
        )).isFalse();
        assertThat(context.events())
                .extracting(event -> event.payload().toString())
                .allSatisfy(payload -> assertThat(payload)
                        .doesNotContain("654321")
                        .doesNotContain("+919876543210"));
    }

    @Test
    void mediumRiskUsesVoiceBiometricStepUp() {
        TestContext context = context(RiskLevel.MEDIUM, true);

        CustomerAuthenticationView started = context.service().start(
                "call-medium-risk",
                "+919876543210",
                "new-device",
                "BROWSER"
        );
        CustomerAuthenticationView verified = context.service().verifyVoiceBiometric(
                started.authenticationId(),
                "signed-voice-assertion"
        );

        assertThat(started.status()).isEqualTo(AuthenticationStatus.BIOMETRIC_REQUIRED);
        assertThat(started.requiredMethod()).isEqualTo(AuthenticationMethod.VOICE_BIOMETRIC);
        assertThat(verified.status()).isEqualTo(AuthenticationStatus.VERIFIED);
        assertThat(verified.verifiedMethod()).isEqualTo(AuthenticationMethod.VOICE_BIOMETRIC);
        assertThat(context.events())
                .extracting(event -> event.payload().toString())
                .allSatisfy(payload -> assertThat(payload)
                        .doesNotContain("signed-voice-assertion"));
    }

    @Test
    void highRiskCustomerIsEscalatedWithoutIssuingOtp() {
        TestContext context = context(RiskLevel.HIGH, true);

        CustomerAuthenticationView started = context.service().start(
                "call-high-risk",
                "+919876543210",
                "compromised-device",
                "TWILIO"
        );

        assertThat(started.status()).isEqualTo(AuthenticationStatus.ESCALATED);
        assertThat(started.requiredMethod()).isEqualTo(AuthenticationMethod.HUMAN);
        verify(context.otpClient(), never()).sendOtp(any(), any());
        assertThat(context.events())
                .extracting(DomainEvent::type)
                .contains("CustomerAuthenticationEscalated");
    }

    @Test
    void inactiveOrUnverifiedCustomerIsEscalated() {
        TestContext context = context(RiskLevel.LOW, false);

        CustomerAuthenticationView started = context.service().start(
                "call-kyc-failed",
                "+919876543210",
                "known-device",
                "TWILIO"
        );

        assertThat(started.status()).isEqualTo(AuthenticationStatus.ESCALATED);
        assertThat(started.kycStatus()).isEqualTo(KycStatus.RESTRICTED);
    }

    private TestContext context(RiskLevel riskLevel, boolean trustedIdentity) {
        CustomerAuthenticationRepository repository = mock(CustomerAuthenticationRepository.class);
        CustomerIdentityClient identityClient = mock(CustomerIdentityClient.class);
        DeviceRiskClient riskClient = mock(DeviceRiskClient.class);
        OtpServiceClient otpClient = mock(OtpServiceClient.class);
        VoiceBiometricClient biometricClient = mock(VoiceBiometricClient.class);
        EventPublisher eventPublisher = mock(EventPublisher.class);
        CustomerAuthProperties properties = new CustomerAuthProperties();
        AtomicReference<CustomerAuthenticationSession> stored = new AtomicReference<>();
        List<DomainEvent> events = new ArrayList<>();

        when(repository.findByCallSessionId(any())).thenAnswer(invocation -> {
            CustomerAuthenticationSession session = stored.get();
            return session != null
                    && session.getCallSessionId().equals(invocation.getArgument(0))
                    ? Optional.of(session)
                    : Optional.empty();
        });
        when(repository.findByAuthenticationId(any())).thenAnswer(invocation -> {
            CustomerAuthenticationSession session = stored.get();
            return session != null
                    && session.getAuthenticationId().equals(invocation.getArgument(0))
                    ? Optional.of(session)
                    : Optional.empty();
        });
        when(repository.save(any())).thenAnswer(invocation -> {
            CustomerAuthenticationSession session = invocation.getArgument(0);
            stored.set(session);
            return session;
        });
        when(identityClient.lookupByCaller(any())).thenReturn(new CustomerIdentity(
                "cust_1001",
                trustedIdentity ? KycStatus.VERIFIED : KycStatus.RESTRICTED,
                "******3210",
                trustedIdentity
        ));
        when(riskClient.assess(any(), any(), any(), any()))
                .thenReturn(new RiskAssessment(riskLevel, "TEST_RISK"));
        when(otpClient.sendOtp(any(), any())).thenReturn(new OtpChallenge(
                "otp_1001",
                "******3210",
                Instant.now().plusSeconds(180)
        ));
        when(otpClient.verifyOtp("otp_1001", "654321")).thenReturn(true);
        when(biometricClient.verify(any(), any(), any()))
                .thenReturn(new VoiceBiometricResult(true, "MATCH"));
        org.mockito.Mockito.doAnswer(invocation -> {
            events.add(invocation.getArgument(0));
            return null;
        }).when(eventPublisher).publish(any());

        StepUpAuthenticationPolicy policy = new StepUpAuthenticationPolicy(properties);
        CustomerAuthenticationService service = new CustomerAuthenticationService(
                repository,
                identityClient,
                riskClient,
                otpClient,
                biometricClient,
                policy,
                properties,
                eventPublisher
        );
        return new TestContext(service, otpClient, events);
    }

    private record TestContext(
            CustomerAuthenticationService service,
            OtpServiceClient otpClient,
            List<DomainEvent> events
    ) {
    }
}

package com.holos.otp;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.holos.events.EventPublisher;
import com.holos.provider.sms.SmsApiException;
import com.holos.provider.sms.SmsMessage;
import com.holos.provider.sms.SmsProviderPort;
import com.holos.provider.sms.SmsSendResult;
import com.holos.provider.whatsapp.WhatsAppApiException;
import com.holos.provider.whatsapp.WhatsAppMessage;
import com.holos.provider.whatsapp.WhatsAppProviderPort;
import com.holos.provider.whatsapp.WhatsAppSendResult;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class MultiChannelOtpServiceTest {
    private static final String TENANT = "tenant-otp";

    @Mock private MultiChannelOtpChallengeRepository challengeRepository;
    @Mock private OtpDeliveryAttemptRepository deliveryRepository;
    @Mock private OtpFraudShieldService fraudShield;
    @Mock private SmsProviderPort smsProvider;
    @Mock private WhatsAppProviderPort whatsappProvider;
    @Mock private EventPublisher eventPublisher;

    private MultiChannelOtpProperties properties;
    private MultiChannelOtpService service;
    private AtomicReference<MultiChannelOtpChallenge> savedChallenge;

    @BeforeEach
    void setUp() {
        properties = new MultiChannelOtpProperties();
        properties.setChallengeTtl(Duration.ofMinutes(3));
        properties.setMaxAttempts(2);
        properties.setAutofillOrigin("https://holos.co.in");
        properties.setPepper("test-pepper");
        savedChallenge = new AtomicReference<>();
        when(challengeRepository.save(any(MultiChannelOtpChallenge.class))).thenAnswer(invocation -> {
            MultiChannelOtpChallenge challenge = invocation.getArgument(0);
            savedChallenge.set(challenge);
            return challenge;
        });
        when(deliveryRepository.save(any(OtpDeliveryAttempt.class))).thenAnswer(invocation -> invocation.getArgument(0));
        lenient().when(deliveryRepository.findByChallengeIdOrderByCreatedAtAsc(anyString())).thenReturn(List.of());
        lenient().when(fraudShield.checkIssue(eq(TENANT), anyString(), any(OtpChannel.class)))
                .thenReturn(new OtpFraudShieldService.Decision(true, "within_limits"));
        lenient().when(smsProvider.sendWithResult(any(SmsMessage.class))).thenReturn(new SmsSendResult("sms-1", "ACCEPTED"));
        lenient().when(whatsappProvider.sendWithResult(any(WhatsAppMessage.class))).thenReturn(new WhatsAppSendResult("wa-1", "ACCEPTED"));
        service = new MultiChannelOtpService(challengeRepository, deliveryRepository, fraudShield,
                smsProvider, whatsappProvider, () -> "654321", properties, eventPublisher);
    }

    @Test
    void fansOutOneHashedChallengeToSmsAndWhatsAppWithoutReturningTheSecret() {
        OtpChallengeView view = service.issue(TENANT, new OtpChallengeRequest(
                "customer-1", "session-1", "card_block", "+919800000001", "+919800000001",
                List.of(OtpChannel.SMS, OtpChannel.WHATSAPP)));

        assertThat(view.status()).isEqualTo(OtpChallengeStatus.SENT);
        assertThat(view.maskedDestination()).contains("••••").doesNotContain("654321");
        assertThat(view.autofill().enabled()).isTrue();
        assertThat(view.autofill().smsOrigin()).isEqualTo("https://holos.co.in");
        assertThat(view.toString()).doesNotContain("654321");
        verify(smsProvider).sendWithResult(any(SmsMessage.class));
        verify(whatsappProvider).sendWithResult(any(WhatsAppMessage.class));
    }

    @Test
    void blocksTheChallengeWhenFraudShieldBlocksEveryChannel() {
        when(fraudShield.checkIssue(eq(TENANT), anyString(), any(OtpChannel.class)))
                .thenReturn(new OtpFraudShieldService.Decision(false, "destination_velocity_limit"));

        OtpChallengeView view = service.issue(TENANT, new OtpChallengeRequest(
                "customer-1", null, "login", "+919800000001", "+919800000001", List.of(OtpChannel.SMS)));

        assertThat(view.status()).isEqualTo(OtpChallengeStatus.BLOCKED);
        verify(smsProvider, never()).sendWithResult(any(SmsMessage.class));
        verify(whatsappProvider, never()).sendWithResult(any(WhatsAppMessage.class));
    }

    @Test
    void verifiesTheCodeAndLocksAfterRepeatedInvalidAttempts() {
        OtpChallengeView issued = service.issue(TENANT, new OtpChallengeRequest(
                "customer-1", null, "login", "+919800000001", null, List.of(OtpChannel.SMS)));
        when(challengeRepository.findByChallengeIdAndTenantId(issued.challengeId(), TENANT))
                .thenReturn(Optional.of(savedChallenge.get()));

        OtpChallengeView firstFailure = service.verify(TENANT, issued.challengeId(), "000000");
        assertThat(firstFailure.status()).isEqualTo(OtpChallengeStatus.SENT);
        OtpChallengeView locked = service.verify(TENANT, issued.challengeId(), "000000");
        assertThat(locked.status()).isEqualTo(OtpChallengeStatus.LOCKED);
        verify(eventPublisher, atLeastOnce()).publish(any());
    }

    // F5 (docs/production-launch-roadmap.md): a real provider failure mid-call, not a status-code
    // assertion on the provider client in isolation (that's CoreBankingHttpGatewayChaosTest's job
    // for the bank API) -- these two prove the actual customer-facing outcome when a channel is
    // down during OTP delivery, since that's what the previous version of this file never tested.

    @Test
    void degradesToPartiallySentAndStaysVerifiableWhenTheSmsProviderIsDownButWhatsAppIsUp() {
        when(smsProvider.sendWithResult(any(SmsMessage.class)))
                .thenThrow(new SmsApiException(503, "Exotel is returning 503s"));

        OtpChallengeView view = service.issue(TENANT, new OtpChallengeRequest(
                "customer-1", "session-1", "card_block", "+919800000001", "+919800000001",
                List.of(OtpChannel.SMS, OtpChannel.WHATSAPP)));

        // The whole point: one channel provider being down mid-call doesn't fail the challenge --
        // the code still reached the customer via WhatsApp, so they can still verify with it.
        assertThat(view.status()).isEqualTo(OtpChallengeStatus.PARTIALLY_SENT);
        assertThat(savedChallenge.get().canVerify()).isTrue();
        verify(whatsappProvider).sendWithResult(any(WhatsAppMessage.class));

        ArgumentCaptor<OtpDeliveryAttempt> attempts = ArgumentCaptor.forClass(OtpDeliveryAttempt.class);
        verify(deliveryRepository, atLeastOnce()).save(attempts.capture());
        assertThat(attempts.getAllValues())
                .filteredOn(attempt -> attempt.getChannel() == OtpChannel.SMS)
                .last()
                .satisfies(attempt -> {
                    assertThat(attempt.getStatus()).isEqualTo(OtpDeliveryStatus.FAILED);
                    assertThat(attempt.getErrorMessage()).contains("Exotel is returning 503s");
                });
    }

    @Test
    void failsCleanlyWithNoUncaughtExceptionWhenEveryChannelProviderIsDown() {
        when(smsProvider.sendWithResult(any(SmsMessage.class)))
                .thenThrow(new SmsApiException(500, "Exotel down"));
        when(whatsappProvider.sendWithResult(any(WhatsAppMessage.class)))
                .thenThrow(new WhatsAppApiException(500, "Gupshup down"));

        // The real question this answers: does a total provider outage mid-call surface as a
        // clean, actionable "delivery failed" state the caller can escalate on, or as an
        // uncaught exception that would take the whole call down with it? service.issue itself
        // must not throw -- that's the assertion, not just the returned status below.
        OtpChallengeView view = service.issue(TENANT, new OtpChallengeRequest(
                "customer-1", "session-1", "card_block", "+919800000001", "+919800000001",
                List.of(OtpChannel.SMS, OtpChannel.WHATSAPP)));

        assertThat(view.status()).isEqualTo(OtpChallengeStatus.FAILED);
        assertThat(savedChallenge.get().canVerify()).isFalse();
    }
}

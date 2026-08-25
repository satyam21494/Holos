package com.holos.provider.sms;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.holos.events.EventPublisher;
import com.holos.provider.telephony.DltRegistrationStatus;
import com.holos.provider.telephony.TenantDltRegistration;
import com.holos.provider.telephony.TenantDltRegistrationRepository;
import com.holos.tenant.market.MarketProfile;
import com.holos.tenant.market.TenantMarketProfileProvider;
import java.util.Optional;
import org.junit.jupiter.api.Test;

/**
 * The M6 regression test: this direct SMS send path previously never checked whether the tenant's
 * India DLT registration had reached {@code ACTIVE} before sending — see the finding in
 * {@code docs/post-pr60-production-readiness-review.md}.
 */
class SmsDeliveryServiceTest {

    private static final String TENANT = "acme-india";
    private static final SmsMessage MESSAGE = new SmsMessage(TENANT, "+919000000000", "Your OTP is 123456");

    private final SmsProviderPort provider = mock(SmsProviderPort.class);
    private final SmsDeliveryRepository deliveries = mock(SmsDeliveryRepository.class);
    private final SmsFraudShieldService shield = mock(SmsFraudShieldService.class);
    private final EventPublisher events = mock(EventPublisher.class);
    private final TenantMarketProfileProvider marketProfileProvider = mock(TenantMarketProfileProvider.class);
    private final TenantDltRegistrationRepository dltRegistrations = mock(TenantDltRegistrationRepository.class);
    private final SmsDeliveryService service = new SmsDeliveryService(
            provider, deliveries, shield, events, marketProfileProvider, dltRegistrations);

    private void allowedByFraudShield() {
        when(shield.check(TENANT, MESSAGE.toPhoneNumber(), MESSAGE.body()))
                .thenReturn(new SmsFraudShieldService.Decision(true, "within_limits", "fp-1"));
        when(deliveries.save(any(SmsDelivery.class))).thenAnswer(invocation -> invocation.getArgument(0));
    }

    @Test
    void anIndiaTenantWithNoDltRegistrationAtAllIsBlockedBeforeAnySendAttempt() {
        allowedByFraudShield();
        when(marketProfileProvider.marketProfileFor(TENANT)).thenReturn(MarketProfile.INDIA);
        when(dltRegistrations.findByTenantId(TENANT)).thenReturn(Optional.empty());

        SmsDelivery result = service.send(TENANT, MESSAGE, "OTP", null);

        assertThat(result.getStatus()).isEqualTo(SmsDeliveryStatus.BLOCKED);
        assertThat(result.getErrorMessage()).isEqualTo("dlt_registration_not_active");
        verify(provider, never()).sendWithResult(any());
        verify(provider, never()).send(any());
    }

    @Test
    void anIndiaTenantWithAnIncompleteDltRegistrationIsBlocked() {
        allowedByFraudShield();
        when(marketProfileProvider.marketProfileFor(TENANT)).thenReturn(MarketProfile.INDIA);
        TenantDltRegistration inProgress = mock(TenantDltRegistration.class);
        when(inProgress.getStatus()).thenReturn(DltRegistrationStatus.TEMPLATE_APPROVED);
        when(dltRegistrations.findByTenantId(TENANT)).thenReturn(Optional.of(inProgress));

        SmsDelivery result = service.send(TENANT, MESSAGE, "OTP", null);

        assertThat(result.getStatus()).isEqualTo(SmsDeliveryStatus.BLOCKED);
        verify(provider, never()).sendWithResult(any());
    }

    @Test
    void anIndiaTenantWithAnActiveDltRegistrationSendsNormally() {
        allowedByFraudShield();
        when(marketProfileProvider.marketProfileFor(TENANT)).thenReturn(MarketProfile.INDIA);
        TenantDltRegistration active = mock(TenantDltRegistration.class);
        when(active.getStatus()).thenReturn(DltRegistrationStatus.ACTIVE);
        when(dltRegistrations.findByTenantId(TENANT)).thenReturn(Optional.of(active));
        when(provider.sendWithResult(MESSAGE)).thenReturn(new SmsSendResult("prov-1", "ACCEPTED"));

        SmsDelivery result = service.send(TENANT, MESSAGE, "OTP", null);

        assertThat(result.getStatus()).isEqualTo(SmsDeliveryStatus.ACCEPTED);
        verify(provider).sendWithResult(MESSAGE);
    }

    @Test
    void aGlobalMarketTenantBypassesTheDltGateEntirely() {
        allowedByFraudShield();
        when(marketProfileProvider.marketProfileFor(TENANT)).thenReturn(MarketProfile.GLOBAL);
        when(provider.sendWithResult(MESSAGE)).thenReturn(new SmsSendResult("prov-1", "ACCEPTED"));

        SmsDelivery result = service.send(TENANT, MESSAGE, "OTP", null);

        assertThat(result.getStatus()).isEqualTo(SmsDeliveryStatus.ACCEPTED);
        verify(provider).sendWithResult(MESSAGE);
        verify(dltRegistrations, never()).findByTenantId(any());
    }
}

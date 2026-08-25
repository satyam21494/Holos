package com.holos.provider.sms;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.holos.events.EventPublisher;
import java.time.Instant;
import org.junit.jupiter.api.Test;

class SmsFraudShieldServiceTest {

    private final SmsDeliveryRepository deliveries = mock(SmsDeliveryRepository.class);
    private final SmsFraudEventRepository riskEvents = mock(SmsFraudEventRepository.class);
    private final EventPublisher publisher = mock(EventPublisher.class);

    @Test
    void blocksARecipientThatHasExceededTheHourlyVelocityLimit() {
        when(deliveries.countByTenantIdAndToPhoneNumberAndCreatedAtAfter(eq("tenant-a"), eq("+15550001"), any(Instant.class)))
                .thenReturn(5L);
        SmsFraudShieldService service = new SmsFraudShieldService(deliveries, riskEvents, publisher, 5, 120, 3);

        SmsFraudShieldService.Decision decision = service.check("tenant-a", "+15550001", "Your code is 1234");

        assertThat(decision.allowed()).isFalse();
        assertThat(decision.reason()).isEqualTo("recipient_velocity_limit");
        verify(riskEvents).save(any(SmsFraudEvent.class));
    }

    @Test
    void allowsAMessageWhenAllVelocityLimitsAreBelowTheirThresholds() {
        SmsFraudShieldService service = new SmsFraudShieldService(deliveries, riskEvents, publisher, 5, 120, 3);

        SmsFraudShieldService.Decision decision = service.check("tenant-a", "+15550001", "Your order is ready");

        assertThat(decision.allowed()).isTrue();
        assertThat(decision.fingerprint()).hasSize(64);
        verify(riskEvents).save(any(SmsFraudEvent.class));
    }
}

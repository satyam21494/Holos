package com.holos.otp;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.mockito.ArgumentMatchers.eq;

import com.holos.events.DomainEvent;
import com.holos.events.EventPublisher;
import java.time.Instant;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class OtpFraudShieldServiceTest {
    @Mock private MultiChannelOtpChallengeRepository challenges;
    @Mock private OtpFraudEventRepository fraudEvents;
    @Mock private EventPublisher publisher;

    @Test
    void blocksDestinationVelocityAndRecordsDecisionWithoutLeakingDestination() {
        MultiChannelOtpProperties properties = new MultiChannelOtpProperties();
        properties.setMaxChallengesPerDestinationHour(2);
        properties.setMaxChallengesPerTenantMinute(100);
        when(challenges.countByTenantIdAndDestinationHashAndCreatedAtAfter(eq("tenant-a"), eq("hash"), any(Instant.class)))
                .thenReturn(2L);

        OtpFraudShieldService service = new OtpFraudShieldService(challenges, fraudEvents, publisher, properties);
        OtpFraudShieldService.Decision decision = service.checkIssue("tenant-a", "hash", OtpChannel.WHATSAPP);

        assertThat(decision.allowed()).isFalse();
        assertThat(decision.reason()).isEqualTo("destination_velocity_limit");
        verify(fraudEvents).save(any(OtpFraudEvent.class));
        verify(publisher).publish(any(DomainEvent.class));
    }
}

package com.holos.otp;

import com.holos.events.DomainEvent;
import com.holos.events.EventPublisher;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Map;
import org.springframework.stereotype.Service;

@Service
public class OtpFraudShieldService {
    private final MultiChannelOtpChallengeRepository challenges;
    private final OtpFraudEventRepository events;
    private final EventPublisher publisher;
    private final MultiChannelOtpProperties properties;

    public OtpFraudShieldService(MultiChannelOtpChallengeRepository challenges, OtpFraudEventRepository events,
                                 EventPublisher publisher, MultiChannelOtpProperties properties) {
        this.challenges = challenges; this.events = events; this.publisher = publisher; this.properties = properties;
    }

    public Decision checkIssue(String tenantId, String destinationHash, OtpChannel channel) {
        Instant hour = Instant.now().minus(1, ChronoUnit.HOURS);
        Instant minute = Instant.now().minus(1, ChronoUnit.MINUTES);
        String reason = null;
        if (challenges.countByTenantIdAndDestinationHashAndCreatedAtAfter(tenantId, destinationHash, hour)
                >= properties.getMaxChallengesPerDestinationHour()) reason = "destination_velocity_limit";
        else if (challenges.countByTenantIdAndCreatedAtAfter(tenantId, minute)
                >= properties.getMaxChallengesPerTenantMinute()) reason = "tenant_velocity_limit";
        boolean allowed = reason == null;
        String resolvedReason = allowed ? "within_limits" : reason;
        events.save(new OtpFraudEvent(tenantId, destinationHash, channel, allowed ? "ALLOW" : "BLOCK", resolvedReason));
        publisher.publish(DomainEvent.forTenant(allowed ? "OtpRiskAllowed" : "OtpRiskBlocked", tenantId, tenantId,
                Map.of("channel", channel.name(), "reason", resolvedReason)));
        return new Decision(allowed, resolvedReason);
    }

    public record Decision(boolean allowed, String reason) { }
}

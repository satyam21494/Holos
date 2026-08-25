package com.holos.provider.sms;

import com.holos.events.DomainEvent;
import com.holos.events.EventPublisher;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.HexFormat;
import java.util.Map;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

@Service
public class SmsFraudShieldService {
    private final SmsDeliveryRepository deliveries; private final SmsFraudEventRepository events; private final EventPublisher publisher;
    private final long maxPerRecipientHour; private final long maxPerTenantMinute; private final long maxSameMessageHour;
    public SmsFraudShieldService(SmsDeliveryRepository deliveries, SmsFraudEventRepository events, EventPublisher publisher,
                                 @Value("${holos.sms.fraud.max-per-recipient-hour:5}") long maxPerRecipientHour,
                                 @Value("${holos.sms.fraud.max-per-tenant-minute:120}") long maxPerTenantMinute,
                                 @Value("${holos.sms.fraud.max-same-message-hour:3}") long maxSameMessageHour) {
        this.deliveries = deliveries; this.events = events; this.publisher = publisher; this.maxPerRecipientHour = maxPerRecipientHour; this.maxPerTenantMinute = maxPerTenantMinute; this.maxSameMessageHour = maxSameMessageHour;
    }
    public Decision check(String tenantId, String toPhoneNumber, String body) {
        String fingerprint = fingerprint(body);
        Instant hour = Instant.now().minus(1, ChronoUnit.HOURS); Instant minute = Instant.now().minus(1, ChronoUnit.MINUTES);
        String reason = null;
        if (deliveries.countByTenantIdAndToPhoneNumberAndCreatedAtAfter(tenantId, toPhoneNumber, hour) >= maxPerRecipientHour) reason = "recipient_velocity_limit";
        else if (deliveries.countByTenantIdAndCreatedAtAfter(tenantId, minute) >= maxPerTenantMinute) reason = "tenant_velocity_limit";
        else if (deliveries.countByTenantIdAndBodyHashAndCreatedAtAfter(tenantId, fingerprint, hour) >= maxSameMessageHour) reason = "duplicate_message_limit";
        boolean allowed = reason == null;
        events.save(new SmsFraudEvent(tenantId, toPhoneNumber, allowed ? "ALLOW" : "BLOCK", allowed ? "within_limits" : reason, fingerprint));
        publisher.publish(DomainEvent.forTenant(allowed ? "SmsRiskAllowed" : "SmsRiskBlocked", tenantId, tenantId, Map.of("recipient", toPhoneNumber, "reason", allowed ? "within_limits" : reason)));
        return new Decision(allowed, allowed ? "within_limits" : reason, fingerprint);
    }
    private String fingerprint(String body) { try { return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(body.getBytes(StandardCharsets.UTF_8))); } catch (Exception exception) { throw new IllegalStateException("Unable to fingerprint SMS", exception); } }
    public record Decision(boolean allowed, String reason, String fingerprint) { }
}

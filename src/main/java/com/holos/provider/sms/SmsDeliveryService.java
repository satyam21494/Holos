package com.holos.provider.sms;

import com.holos.events.DomainEvent;
import com.holos.events.EventPublisher;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class SmsDeliveryService {
    private final SmsProviderPort provider; private final SmsDeliveryRepository deliveries; private final SmsFraudShieldService shield; private final EventPublisher events;
    public SmsDeliveryService(SmsProviderPort provider, SmsDeliveryRepository deliveries, SmsFraudShieldService shield, EventPublisher events) { this.provider = provider; this.deliveries = deliveries; this.shield = shield; this.events = events; }
    public List<SmsDelivery> list(String tenantId) { return deliveries.findByTenantIdOrderByCreatedAtDesc(tenantId); }
    @Transactional public SmsDelivery send(String tenantId, SmsMessage message, String messageType, String campaignId) {
        SmsFraudShieldService.Decision decision = shield.check(tenantId, message.toPhoneNumber(), message.body());
        SmsDelivery delivery = new SmsDelivery(tenantId, message.toPhoneNumber(), decision.fingerprint(), "routed", messageType, campaignId);
        if (!decision.allowed()) { delivery.blocked(decision.reason()); return deliveries.save(delivery); }
        delivery = deliveries.save(delivery);
        try {
            SmsSendResult result = provider.sendWithResult(message);
            delivery.accepted(result.providerMessageId(), normalizeStatus(result.providerStatus()));
        } catch (RuntimeException exception) {
            delivery.failed("PROVIDER_ERROR", exception.getMessage());
        }
        SmsDelivery saved = deliveries.save(delivery);
        events.publish(DomainEvent.forTenant("SmsDeliveryCreated", saved.getDeliveryId(), tenantId, Map.of("status", saved.getStatus().name(), "messageType", messageType == null ? "" : messageType)));
        return saved;
    }
    @Transactional public SmsDelivery receipt(String tenantId, String deliveryId, String providerMessageId, String provider, String status, String errorCode, String errorMessage) {
        SmsDelivery delivery;
        if (deliveryId != null) {
            delivery = tenantId == null ? deliveries.findById(deliveryId).orElse(null) : deliveries.findByDeliveryIdAndTenantId(deliveryId, tenantId).orElse(null);
        } else if (providerMessageId != null) {
            delivery = tenantId == null ? deliveries.findFirstByProviderMessageId(providerMessageId).orElse(null)
                    : deliveries.findFirstByTenantIdAndProviderMessageId(tenantId, providerMessageId).orElse(null);
        } else {
            delivery = null;
        }
        if (delivery == null) return null;
        delivery.receipt(normalizeStatus(status), errorCode, errorMessage);
        SmsDelivery saved = deliveries.save(delivery);
        events.publish(DomainEvent.forTenant("SmsDeliveryUpdated", saved.getDeliveryId(), saved.getTenantId(),
                Map.of("status", saved.getStatus().name(), "provider", provider == null ? "unknown" : provider)));
        return saved;
    }
    public SmsDelivery receipt(String deliveryId, String providerMessageId, String provider, String status, String errorCode, String errorMessage) {
        return receipt(null, deliveryId, providerMessageId, provider, status, errorCode, errorMessage);
    }
    private SmsDeliveryStatus normalizeStatus(String status) {
        if (status == null) return SmsDeliveryStatus.ACCEPTED;
        return switch (status.toUpperCase(Locale.ROOT)) { case "DELIVERED", "SUCCESS" -> SmsDeliveryStatus.DELIVERED; case "FAILED" -> SmsDeliveryStatus.FAILED; case "UNDELIVERED" -> SmsDeliveryStatus.UNDELIVERED; case "BLOCKED" -> SmsDeliveryStatus.BLOCKED; default -> SmsDeliveryStatus.ACCEPTED; };
    }
}

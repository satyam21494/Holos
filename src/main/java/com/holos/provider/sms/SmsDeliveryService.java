package com.holos.provider.sms;

import com.holos.events.DomainEvent;
import com.holos.events.EventPublisher;
import com.holos.provider.telephony.DltRegistrationStatus;
import com.holos.provider.telephony.TenantDltRegistrationRepository;
import com.holos.tenant.market.MarketProfile;
import com.holos.tenant.market.TenantMarketProfileProvider;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class SmsDeliveryService {
    private final SmsProviderPort provider; private final SmsDeliveryRepository deliveries; private final SmsFraudShieldService shield; private final EventPublisher events;
    private final TenantMarketProfileProvider marketProfileProvider; private final TenantDltRegistrationRepository dltRegistrations;
    public SmsDeliveryService(
            SmsProviderPort provider, SmsDeliveryRepository deliveries, SmsFraudShieldService shield, EventPublisher events,
            TenantMarketProfileProvider marketProfileProvider, TenantDltRegistrationRepository dltRegistrations
    ) {
        this.provider = provider; this.deliveries = deliveries; this.shield = shield; this.events = events;
        this.marketProfileProvider = marketProfileProvider; this.dltRegistrations = dltRegistrations;
    }
    public List<SmsDelivery> list(String tenantId) { return deliveries.findByTenantIdOrderByCreatedAtDesc(tenantId); }
    @Transactional public SmsDelivery send(String tenantId, SmsMessage message, String messageType, String campaignId) {
        SmsFraudShieldService.Decision decision = shield.check(tenantId, message.toPhoneNumber(), message.body());
        SmsDelivery delivery = new SmsDelivery(tenantId, message.toPhoneNumber(), decision.fingerprint(), "routed", messageType, campaignId);
        if (!decision.allowed()) { delivery.blocked(decision.reason()); return deliveries.save(delivery); }
        if (!dltRegistrationActiveWhereRequired(tenantId)) { delivery.blocked("dlt_registration_not_active"); return deliveries.save(delivery); }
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
    /**
     * India's DLT regime applies only to {@link MarketProfile#INDIA} tenants — a
     * {@link MarketProfile#GLOBAL} tenant sending through Twilio has no DLT concept at all, so this
     * gate is a no-op for them. For an India tenant, a message is only allowed through once their
     * registration reaches {@link DltRegistrationStatus#ACTIVE} — the same terminal status
     * {@code OnboardingService} already uses to decide whether the "register for DLT" checklist step
     * is done. This closes the M6 finding: this direct send path previously had no compliance gate
     * at all, unlike the checklist-gated onboarding flow.
     */
    private boolean dltRegistrationActiveWhereRequired(String tenantId) {
        if (marketProfileProvider.marketProfileFor(tenantId) != MarketProfile.INDIA) {
            return true;
        }
        return dltRegistrations.findByTenantId(tenantId)
                .map(registration -> registration.getStatus() == DltRegistrationStatus.ACTIVE)
                .orElse(false);
    }

    private SmsDeliveryStatus normalizeStatus(String status) {
        if (status == null) return SmsDeliveryStatus.ACCEPTED;
        return switch (status.toUpperCase(Locale.ROOT)) { case "DELIVERED", "SUCCESS" -> SmsDeliveryStatus.DELIVERED; case "FAILED" -> SmsDeliveryStatus.FAILED; case "UNDELIVERED" -> SmsDeliveryStatus.UNDELIVERED; case "BLOCKED" -> SmsDeliveryStatus.BLOCKED; default -> SmsDeliveryStatus.ACCEPTED; };
    }
}

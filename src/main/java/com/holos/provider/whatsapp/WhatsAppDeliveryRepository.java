package com.holos.provider.whatsapp;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface WhatsAppDeliveryRepository extends JpaRepository<WhatsAppDelivery, String> {
    List<WhatsAppDelivery> findByTenantIdOrderByCreatedAtDesc(String tenantId);
    Optional<WhatsAppDelivery> findByDeliveryIdAndTenantId(String deliveryId, String tenantId);
    Optional<WhatsAppDelivery> findFirstByTenantIdAndProviderMessageId(String tenantId, String providerMessageId);
}

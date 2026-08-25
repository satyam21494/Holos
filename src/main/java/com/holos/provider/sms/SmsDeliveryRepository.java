package com.holos.provider.sms;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
public interface SmsDeliveryRepository extends JpaRepository<SmsDelivery, String> {
    List<SmsDelivery> findByTenantIdOrderByCreatedAtDesc(String tenantId);
    Optional<SmsDelivery> findByDeliveryIdAndTenantId(String deliveryId, String tenantId);
    Optional<SmsDelivery> findFirstByTenantIdAndProviderMessageId(String tenantId, String providerMessageId);
    Optional<SmsDelivery> findFirstByProviderMessageId(String providerMessageId);
    long countByTenantIdAndToPhoneNumberAndCreatedAtAfter(String tenantId, String toPhoneNumber, Instant after);
    long countByTenantIdAndCreatedAtAfter(String tenantId, Instant after);
    long countByTenantIdAndBodyHashAndCreatedAtAfter(String tenantId, String bodyHash, Instant after);
}

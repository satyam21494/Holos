package com.holos.webhook;

import jakarta.persistence.LockModeType;
import java.util.List;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface WebhookDeliveryRepository extends JpaRepository<WebhookDelivery, Long> {

    /** The delivery queue's own claim query — the same pessimistic-write-locked-batch shape
     * {@code OutboxEventRepository}'s own claim queries already established, so two concurrent
     * relay polls can never double-send the same delivery. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select delivery from WebhookDelivery delivery where delivery.status = "
            + "com.holos.webhook.WebhookDeliveryStatus.PENDING order by delivery.createdAt asc")
    List<WebhookDelivery> lockPendingBatch(Pageable pageable);

    List<WebhookDelivery> findBySubscriptionId(@Param("subscriptionId") Long subscriptionId);

    @Query("select delivery from WebhookDelivery delivery join WebhookSubscription subscription "
            + "on subscription.id = delivery.subscriptionId where subscription.tenantId = :tenantId "
            + "order by delivery.createdAt desc")
    List<WebhookDelivery> findByTenantIdOrderByCreatedAtDesc(@Param("tenantId") String tenantId);
}

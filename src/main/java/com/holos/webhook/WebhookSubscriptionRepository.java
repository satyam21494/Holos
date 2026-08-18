package com.holos.webhook;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface WebhookSubscriptionRepository extends JpaRepository<WebhookSubscription, Long> {

    List<WebhookSubscription> findByTenantId(String tenantId);

    Optional<WebhookSubscription> findByIdAndTenantId(Long id, String tenantId);

    List<WebhookSubscription> findByTenantIdAndEnabledTrue(String tenantId);
}

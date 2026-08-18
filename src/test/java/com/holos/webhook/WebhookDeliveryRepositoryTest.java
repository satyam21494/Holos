package com.holos.webhook;

import static org.assertj.core.api.Assertions.assertThat;

import com.holos.events.OutboxEvent;
import com.holos.events.OutboxEventRepository;
import java.time.Instant;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.domain.PageRequest;
import org.springframework.transaction.annotation.Transactional;

/** Exercises {@link WebhookDeliveryRepository#lockPendingBatch}'s real JPQL against a real
 * database — the enum-literal comparison in the query string is exactly the kind of typo an
 * in-memory mock would never catch, the same reasoning {@code CampaignTargetRepositoryTest}
 * already established for its own claim query. Real parent rows throughout, not fabricated ids:
 * {@code webhook_delivery} carries real foreign keys to both {@code webhook_subscription} and
 * {@code outbox_events}. */
@SpringBootTest
@Transactional
class WebhookDeliveryRepositoryTest {

    @Autowired
    private WebhookDeliveryRepository repository;

    @Autowired
    private WebhookSubscriptionRepository subscriptionRepository;

    @Autowired
    private OutboxEventRepository outboxEventRepository;

    @Test
    void claimsOnlyPendingDeliveriesInCreationOrder() {
        Long subscriptionId = aSubscription();
        Long event1 = anOutboxEvent();
        Long event2 = anOutboxEvent();
        Long event3 = anOutboxEvent();

        WebhookDelivery pending1 = repository.save(new WebhookDelivery(subscriptionId, event1));
        WebhookDelivery pending2 = repository.save(new WebhookDelivery(subscriptionId, event2));
        WebhookDelivery delivered = repository.save(new WebhookDelivery(subscriptionId, event3));
        delivered.markDelivered();
        repository.save(delivered);

        var batch = repository.lockPendingBatch(PageRequest.of(0, 10));

        assertThat(batch).extracting(WebhookDelivery::getId).containsExactly(pending1.getId(), pending2.getId());
    }

    @Test
    void aClaimSizeSmallerThanTheQueueOnlyReturnsThatManyRows() {
        Long subscriptionId = aSubscription();
        repository.save(new WebhookDelivery(subscriptionId, anOutboxEvent()));
        repository.save(new WebhookDelivery(subscriptionId, anOutboxEvent()));
        repository.save(new WebhookDelivery(subscriptionId, anOutboxEvent()));

        var batch = repository.lockPendingBatch(PageRequest.of(0, 2));

        assertThat(batch).hasSize(2);
    }

    private Long aSubscription() {
        return subscriptionRepository.save(new WebhookSubscription(
                "webhook-delivery-repo-test", "https://example.com/hook", null, "secret")).getId();
    }

    private Long anOutboxEvent() {
        return outboxEventRepository.save(new OutboxEvent(
                "WebhookDeliveryRepositoryTestEvent", "agg-1", "webhook-delivery-repo-test", Instant.now(), "{}")).getId();
    }
}

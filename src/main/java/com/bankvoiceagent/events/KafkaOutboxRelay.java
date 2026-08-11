package com.bankvoiceagent.events;

import com.bankvoiceagent.config.OutboxRelayProperties;
import java.util.List;
import java.util.concurrent.TimeUnit;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.data.domain.PageRequest;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@ConditionalOnProperty(prefix = "agent.outbox-relay", name = "enabled", havingValue = "true")
public class KafkaOutboxRelay {

    private static final Logger log = LoggerFactory.getLogger(KafkaOutboxRelay.class);

    private final OutboxEventRepository repository;
    private final KafkaTemplate<String, String> kafkaTemplate;
    private final OutboxRelayProperties properties;

    public KafkaOutboxRelay(
            OutboxEventRepository repository,
            KafkaTemplate<String, String> kafkaTemplate,
            OutboxRelayProperties properties
    ) {
        this.repository = repository;
        this.kafkaTemplate = kafkaTemplate;
        this.properties = properties;
    }

    @Scheduled(fixedDelayString = "${agent.outbox-relay.fixed-delay}")
    @Transactional
    public void publishPendingEvents() {
        List<OutboxEvent> events = repository.lockBatchByStatus(
                OutboxEventStatus.PENDING,
                PageRequest.of(0, properties.getBatchSize())
        );
        for (OutboxEvent event : events) {
            publish(event);
        }
    }

    private void publish(OutboxEvent event) {
        try {
            kafkaTemplate.send(properties.getTopic(), event.getAggregateId(), event.getPayloadJson())
                    .get(properties.getPublishTimeout().toMillis(), TimeUnit.MILLISECONDS);
            event.markPublished();
            repository.save(event);
            log.info(
                    "Outbox event published eventId={} type={} topic={}",
                    event.getEventId(),
                    event.getType(),
                    properties.getTopic()
            );
        } catch (Exception exception) {
            event.markFailed(exception.getMessage(), properties.getMaxAttempts());
            repository.save(event);
            log.warn(
                    "Outbox event publish failed eventId={} type={} attempts={} status={}",
                    event.getEventId(),
                    event.getType(),
                    event.getPublishAttempts(),
                    event.getStatus()
            );
        }
    }
}

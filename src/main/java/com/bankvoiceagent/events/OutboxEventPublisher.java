package com.bankvoiceagent.events;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

@Component
public class OutboxEventPublisher implements EventPublisher {

    private static final Logger log = LoggerFactory.getLogger(OutboxEventPublisher.class);

    private final OutboxEventRepository repository;
    private final ObjectMapper objectMapper;

    public OutboxEventPublisher(OutboxEventRepository repository, ObjectMapper objectMapper) {
        this.repository = repository;
        this.objectMapper = objectMapper;
    }

    @Override
    public void publish(DomainEvent event) {
        OutboxEvent outboxEvent = repository.save(new OutboxEvent(
                event.type(),
                event.aggregateId(),
                event.tenantId(),
                event.occurredAt(),
                payloadJson(event)
        ));
        log.info(
                "Outbox event persisted eventId={} type={} aggregateId={}",
                outboxEvent.getEventId(),
                outboxEvent.getType(),
                outboxEvent.getAggregateId()
        );
    }

    private String payloadJson(DomainEvent event) {
        try {
            return objectMapper.writeValueAsString(event.payload());
        } catch (JsonProcessingException exception) {
            throw new IllegalStateException("Unable to serialize domain event payload.", exception);
        }
    }
}

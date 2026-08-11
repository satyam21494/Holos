package com.bankvoiceagent.events;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class LoggingEventPublisher implements EventPublisher {

    private static final Logger log = LoggerFactory.getLogger(LoggingEventPublisher.class);

    @Override
    public void publish(DomainEvent event) {
        log.info("Domain event type={} aggregateId={} payload={}", event.type(), event.aggregateId(), event.payload());
    }
}

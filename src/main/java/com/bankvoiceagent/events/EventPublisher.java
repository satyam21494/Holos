package com.bankvoiceagent.events;

public interface EventPublisher {

    void publish(DomainEvent event);
}

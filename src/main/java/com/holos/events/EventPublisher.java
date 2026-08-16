package com.holos.events;

public interface EventPublisher {

    void publish(DomainEvent event);
}

package com.bankvoiceagent.events;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest
class OutboxEventPublisherTest {

    @Autowired
    private OutboxEventPublisher publisher;

    @Autowired
    private OutboxEventRepository repository;

    @BeforeEach
    void setUp() {
        repository.deleteAll();
    }

    @Test
    void persistsDomainEventsAsPendingOutboxEvents() {
        publisher.publish(DomainEvent.now(
                "CustomerAuthenticated",
                "cust_1001",
                Map.of("channel", "voice")
        ));

        assertThat(repository.findByStatusOrderByCreatedAtAsc(OutboxEventStatus.PENDING))
                .hasSize(1)
                .first()
                .satisfies(event -> {
                    assertThat(event.getType()).isEqualTo("CustomerAuthenticated");
                    assertThat(event.getAggregateId()).isEqualTo("cust_1001");
                    assertThat(event.getPayloadJson()).contains("voice");
                });
    }
}

package com.bankvoiceagent.events;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.bankvoiceagent.config.OutboxRelayProperties;
import java.time.Instant;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.Pageable;
import org.springframework.kafka.core.KafkaTemplate;

class KafkaOutboxRelayTest {

    @Test
    void publishesPendingOutboxEventsAndMarksPublished() {
        OutboxEventRepository repository = mock(OutboxEventRepository.class);
        KafkaTemplate<String, String> kafkaTemplate = mock(KafkaTemplate.class);
        OutboxRelayProperties properties = new OutboxRelayProperties();
        OutboxEvent event = new OutboxEvent(
                "CardBlocked",
                "cb-1",
                Instant.now(),
                "{\"caseId\":\"cb-1\"}"
        );

        when(repository.lockBatchByStatus(eq(OutboxEventStatus.PENDING), any(Pageable.class)))
                .thenReturn(List.of(event));
        when(kafkaTemplate.send(properties.getTopic(), "cb-1", "{\"caseId\":\"cb-1\"}"))
                .thenReturn(CompletableFuture.completedFuture(null));

        new KafkaOutboxRelay(repository, kafkaTemplate, properties).publishPendingEvents();

        assertThat(event.getStatus()).isEqualTo(OutboxEventStatus.PUBLISHED);
        assertThat(event.getPublishedAt()).isNotNull();
        verify(repository).save(event);
    }

    @Test
    void marksOutboxEventFailedAfterMaxAttempts() {
        OutboxEventRepository repository = mock(OutboxEventRepository.class);
        KafkaTemplate<String, String> kafkaTemplate = mock(KafkaTemplate.class);
        OutboxRelayProperties properties = new OutboxRelayProperties();
        properties.setMaxAttempts(1);
        OutboxEvent event = new OutboxEvent(
                "BalanceInquiryCompleted",
                "bal-1",
                Instant.now(),
                "{\"inquiryId\":\"bal-1\"}"
        );

        when(repository.lockBatchByStatus(eq(OutboxEventStatus.PENDING), any(Pageable.class)))
                .thenReturn(List.of(event));
        when(kafkaTemplate.send(properties.getTopic(), "bal-1", "{\"inquiryId\":\"bal-1\"}"))
                .thenReturn(CompletableFuture.failedFuture(new IllegalStateException("kafka unavailable")));

        new KafkaOutboxRelay(repository, kafkaTemplate, properties).publishPendingEvents();

        assertThat(event.getStatus()).isEqualTo(OutboxEventStatus.FAILED);
        assertThat(event.getPublishAttempts()).isEqualTo(1);
        assertThat(event.getFailureReason()).contains("kafka unavailable");
        verify(repository).save(event);
    }
}

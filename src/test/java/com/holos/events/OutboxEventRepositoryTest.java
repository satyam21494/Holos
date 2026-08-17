package com.holos.events;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.domain.PageRequest;
import org.springframework.transaction.annotation.Transactional;

/**
 * Exercises the real persistence path for {@link OutboxEventRepository#lockBatchUnsyncedToClickHouse}
 * — an in-memory fake would never catch a JPQL typo in the {@code @Query} itself. Uses a synthetic
 * event type unique to this test rather than the real {@code "CallCompleted"} string: many other
 * {@code @SpringBootTest} classes in this suite run real calls end-to-end and commit real
 * {@code CallCompleted} outbox rows outside any transaction this test could roll back, so asserting
 * against the real type would make this test's result depend on how much of the rest of the suite
 * already ran — a synthetic type sidesteps that entirely.
 */
@SpringBootTest
@Transactional
class OutboxEventRepositoryTest {

    private static final String TEST_TYPE = "OutboxEventRepositoryTestEvent";

    @Autowired
    private OutboxEventRepository repository;

    @Test
    void returnsOnlyUnsyncedEventsOfAMatchingType() {
        OutboxEvent matching = repository.save(
                new OutboxEvent(TEST_TYPE, "call-1", "acme-bank", Instant.now(), "{}"));
        repository.save(new OutboxEvent("SomeOtherEventType", "cb-1", "acme-bank", Instant.now(), "{}"));
        OutboxEvent alreadySynced = repository.save(
                new OutboxEvent(TEST_TYPE, "call-2", "acme-bank", Instant.now(), "{}"));
        alreadySynced.markClickHouseSynced(Instant.now());
        repository.save(alreadySynced);

        var batch = repository.lockBatchUnsyncedToClickHouse(
                Set.of(TEST_TYPE), PageRequest.of(0, 10));

        assertThat(batch).extracting(OutboxEvent::getEventId).containsExactly(matching.getEventId());
    }

    @Test
    void anEmptyTypeSetMatchesNothing() {
        repository.save(new OutboxEvent(TEST_TYPE, "call-1", "acme-bank", Instant.now(), "{}"));

        var batch = repository.lockBatchUnsyncedToClickHouse(Set.of(), PageRequest.of(0, 10));

        assertThat(batch).isEmpty();
    }
}

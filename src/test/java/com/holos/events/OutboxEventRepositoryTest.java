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

    /** {@code lockBatchUnfannedOutForWebhooks} has no type filter to scope this test the way the
     * ClickHouse tests above do with a synthetic type, since the real query genuinely considers
     * every event type — so this asserts the test's own event is present in the batch, not that
     * it's the only row, sidestepping pollution from every other test in this suite that also
     * commits real outbox rows outside this test's own rolled-back transaction. */
    @Test
    void unfannedOutForWebhooksIncludesANewlySavedEventAndExcludesAnAlreadyFannedOutOne() {
        OutboxEvent notYetFannedOut = repository.save(
                new OutboxEvent(TEST_TYPE, "webhook-fanout-1", "acme-bank", Instant.now(), "{}"));
        OutboxEvent alreadyFannedOut = repository.save(
                new OutboxEvent(TEST_TYPE, "webhook-fanout-2", "acme-bank", Instant.now(), "{}"));
        alreadyFannedOut.markWebhookFannedOut(Instant.now());
        repository.save(alreadyFannedOut);

        // A large page, not a small one: the query orders by createdAt ascending with no type
        // filter, and this suite's other tests commit real, un-fanned-out outbox rows outside this
        // test's own rolled-back transaction throughout a run -- a small page could miss this
        // test's own (newest) rows entirely behind older ones.
        var batch = repository.lockBatchUnfannedOutForWebhooks(PageRequest.of(0, 100_000));

        assertThat(batch).extracting(OutboxEvent::getEventId).contains(notYetFannedOut.getEventId());
        assertThat(batch).extracting(OutboxEvent::getEventId).doesNotContain(alreadyFannedOut.getEventId());
    }
}

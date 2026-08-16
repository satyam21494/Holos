package com.holos.metering;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.holos.events.DomainEvent;
import com.holos.events.EventPublisher;
import java.math.BigDecimal;
import java.time.Instant;
import org.junit.jupiter.api.Test;

/**
 * {@link UsageRecorder} is the resilience boundary for billing: whatever happens inside it, a live
 * call must never be the thing that fails. Every test here proves either the three writes happen
 * together, or that a failure in any one of them stays contained.
 */
class UsageRecorderTest {

    private static final String TENANT = "metro-power";
    private static final String CALL = "call-1";

    @Test
    void aRecordedEventIsWrittenToTheLocalLedger() {
        UsageLedgerRepository ledger = mock(UsageLedgerRepository.class);
        UsageRecorder recorder = new UsageRecorder(ledger, event -> { }, event -> { });

        recorder.record(reading(BigDecimal.valueOf(3.5)));

        verify(ledger, times(1)).save(any(UsageLedgerEntry.class));
    }

    @Test
    void aRecordedEventIsPublishedThroughTheExistingOutboxNotANewMechanism() {
        EventPublisher publisher = mock(EventPublisher.class);
        UsageRecorder recorder = new UsageRecorder(mock(UsageLedgerRepository.class), publisher, event -> { });

        recorder.record(reading(BigDecimal.valueOf(2)));

        verify(publisher).publish(org.mockito.ArgumentMatchers.argThat(
                (DomainEvent event) -> event.type().equals(UsageRecorder.USAGE_RECORDED_EVENT)
                        && event.tenantId().equals(TENANT)
                        && event.aggregateId().equals(CALL)
                        && event.payload().get("component").equals("VOICE_INFRA")
        ));
    }

    @Test
    void aRecordedEventIsForwardedToTheConfiguredMeteringPort() {
        MeteringPort port = mock(MeteringPort.class);
        UsageRecorder recorder = new UsageRecorder(mock(UsageLedgerRepository.class), event -> { }, port);

        UsageEvent event = reading(BigDecimal.ONE);
        recorder.record(event);

        verify(port).record(event);
    }

    @Test
    void aLedgerFailureDoesNotPropagate() {
        UsageLedgerRepository ledger = mock(UsageLedgerRepository.class);
        doThrow(new RuntimeException("db down")).when(ledger).save(any());
        UsageRecorder recorder = new UsageRecorder(ledger, event -> { }, event -> { });

        // Must not throw: a metering-side outage is never the reason a call fails to end.
        recorder.record(reading(BigDecimal.ONE));
    }

    @Test
    void aMeteringPortFailureDoesNotPropagate() {
        MeteringPort port = mock(MeteringPort.class);
        doThrow(new RuntimeException("provider unreachable")).when(port).record(any());
        UsageRecorder recorder = new UsageRecorder(mock(UsageLedgerRepository.class), event -> { }, port);

        recorder.record(reading(BigDecimal.ONE));
    }

    @Test
    void aFailingEventPublisherStillLeavesTheLedgerWritten() {
        // Publication order matters for what survives a partial failure: the local ledger — the
        // actual source of truth for billing — must not depend on the outbox succeeding.
        UsageLedgerRepository ledger = mock(UsageLedgerRepository.class);
        EventPublisher publisher = mock(EventPublisher.class);
        doThrow(new RuntimeException("outbox unavailable")).when(publisher).publish(any());
        UsageRecorder recorder = new UsageRecorder(ledger, publisher, event -> { });

        recorder.record(reading(BigDecimal.ONE));

        verify(ledger, times(1)).save(any(UsageLedgerEntry.class));
    }

    @Test
    void aNegativeQuantityIsRejectedAtConstruction() {
        assertThatThrownBy(() -> UsageEvent.minutes(
                TENANT, CALL, UsageComponent.VOICE_INFRA, BigDecimal.valueOf(-1), Instant.now()))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void minutesConvenienceFactorySetsTheUnit() {
        UsageEvent event = UsageEvent.minutes(TENANT, CALL, UsageComponent.STT, BigDecimal.TEN, Instant.now());

        assertThat(event.unit()).isEqualTo("min");
        assertThat(event.component()).isEqualTo(UsageComponent.STT);
    }

    private UsageEvent reading(BigDecimal quantity) {
        return UsageEvent.minutes(TENANT, CALL, UsageComponent.VOICE_INFRA, quantity, Instant.now());
    }
}

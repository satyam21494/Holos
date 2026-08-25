package com.holos.telephony.stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.holos.events.DomainEvent;
import com.holos.events.EventPublisher;
import com.holos.voice.VoiceProvider;
import java.time.Instant;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.beans.factory.ObjectProvider;

@ExtendWith(MockitoExtension.class)
class TelephonyStreamLifecycleServiceTest {

    private static final String TENANT = "stream-lifecycle-tenant";
    private static final Instant START = Instant.parse("2026-08-25T10:00:00Z");

    @Mock
    private TelephonyStreamLifecycleRepository repository;

    @Mock
    private EventPublisher eventPublisher;

    private TelephonyStreamLifecycleService service;

    @BeforeEach
    void setUp() {
        @SuppressWarnings("unchecked")
        ObjectProvider<TelephonyStreamLifecycleService> self = mock(ObjectProvider.class);
        service = new TelephonyStreamLifecycleService(repository, eventPublisher, self);
        // Outside a real Spring context there is no proxy to resolve — self-reference back to the
        // same plain instance under test. That's fine for proving the retry-on-race *logic* below
        // (catch, retry once, fold onto the winner's row); genuine fresh-transaction isolation on
        // the retry is a property of the real Spring proxy, not something a plain-object unit test
        // can observe either way.
        org.mockito.Mockito.lenient().when(self.getObject()).thenReturn(service);
        org.mockito.Mockito.lenient().when(repository.save(any(TelephonyStreamLifecycle.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
    }

    @Test
    void recordsStartStopDurationAndReasonAsOneIdempotentLifecycle() {
        when(repository.findByTenantIdAndProviderEventId(TENANT, "provider-start-1"))
                .thenReturn(Optional.empty());
        when(repository.findByTenantIdAndProviderAndStreamId(TENANT, VoiceProvider.TWILIO, "MZ1"))
                .thenReturn(Optional.empty());
        TelephonyStreamLifecycle started = service.started(
                TENANT, "CA1", VoiceProvider.TWILIO, "MZ1", START, "provider-start-1");

        when(repository.findByTenantIdAndProviderEventId(TENANT, "provider-stop-1"))
                .thenReturn(Optional.empty());
        when(repository.findByTenantIdAndProviderAndStreamId(TENANT, VoiceProvider.TWILIO, "MZ1"))
                .thenReturn(Optional.of(started));
        TelephonyStreamLifecycle stopped = service.stopped(
                TENANT, "CA1", VoiceProvider.TWILIO, "MZ1", null,
                "provider requested close", START.plusSeconds(142), "provider-stop-1");

        assertThat(stopped.getStatus()).isEqualTo(StreamLifecycleStatus.STOPPED);
        assertThat(stopped.getStartedAt()).isEqualTo(START);
        assertThat(stopped.getEndedAt()).isEqualTo(START.plusSeconds(142));
        assertThat(stopped.getDurationMillis()).isEqualTo(142_000L);
        assertThat(stopped.getReason()).isEqualTo("provider requested close");
        assertThat(stopped.getCallbackCount()).isEqualTo(2);

        ArgumentCaptor<DomainEvent> events = ArgumentCaptor.forClass(DomainEvent.class);
        verify(eventPublisher, org.mockito.Mockito.times(2)).publish(events.capture());
        assertThat(events.getAllValues()).extracting(DomainEvent::type)
                .containsExactly("VoiceStreamStarted", "VoiceStreamStopped");
    }

    @Test
    void duplicateProviderCallbackDoesNotPublishASecondLifecycleEvent() {
        when(repository.findByTenantIdAndProviderEventId(TENANT, "same-event"))
                .thenReturn(Optional.empty());
        when(repository.findByTenantIdAndProviderAndStreamId(TENANT, VoiceProvider.EXOTEL, "stream-1"))
                .thenReturn(Optional.empty());

        TelephonyStreamLifecycle lifecycle = service.started(
                TENANT, "call-1", VoiceProvider.EXOTEL, "stream-1", START, "same-event");
        when(repository.findByTenantIdAndProviderEventId(TENANT, "same-event"))
                .thenReturn(Optional.of(lifecycle));

        TelephonyStreamLifecycle duplicate = service.started(
                TENANT, "call-1", VoiceProvider.EXOTEL, "stream-1", START.plusSeconds(1), "same-event");

        assertThat(duplicate).isSameAs(lifecycle);
        verify(eventPublisher, org.mockito.Mockito.times(1)).publish(any(DomainEvent.class));
    }

    @Test
    void failedCallbackRetainsFailureReasonAndExplicitDuration() {
        when(repository.findByTenantIdAndProviderEventId(TENANT, "failure-1"))
                .thenReturn(Optional.empty());
        when(repository.findByTenantIdAndProviderAndStreamId(TENANT, VoiceProvider.TWILIO, "MZ2"))
                .thenReturn(Optional.empty());

        TelephonyStreamLifecycle failed = service.failed(
                TENANT, "CA2", VoiceProvider.TWILIO, "MZ2", 8_500L,
                "upstream media timeout", START.plusMillis(8_500), "failure-1");

        assertThat(failed.getStatus()).isEqualTo(StreamLifecycleStatus.FAILED);
        assertThat(failed.getDurationMillis()).isEqualTo(8_500L);
        assertThat(failed.getStartedAt()).isEqualTo(START);
        assertThat(failed.getReason()).isEqualTo("upstream media timeout");
    }

    /**
     * The L1 regression test: two concurrent callbacks for the same brand-new stream both see
     * "no existing row" and both attempt to insert one; the loser's insert hits the unique
     * constraint. Simulated here by making the first {@code save} throw and the second
     * {@code findByTenantIdAndProviderAndStreamId} call (the retry's fresh lookup) return the
     * winner's row — the retry must fold onto it rather than propagating the exception.
     */
    @Test
    void aRaceLostOnTheFirstInsertRetriesOnceAndFoldsOntoTheWinningRow() {
        when(repository.findByTenantIdAndProviderEventId(TENANT, "race-event"))
                .thenReturn(Optional.empty());
        when(repository.findByTenantIdAndProviderAndStreamId(TENANT, VoiceProvider.TWILIO, "MZ-race"))
                .thenReturn(Optional.empty())
                .thenReturn(Optional.empty());
        TelephonyStreamLifecycle winner = new TelephonyStreamLifecycle(
                TENANT, "CA-race", VoiceProvider.TWILIO, "MZ-race", StreamLifecycleStatus.STARTED,
                START, null, null, "other-callers-event");
        when(repository.save(any(TelephonyStreamLifecycle.class)))
                .thenThrow(new org.springframework.dao.DataIntegrityViolationException("unique violation"))
                .thenAnswer(invocation -> invocation.getArgument(0));
        // The retry re-runs the whole lookup from scratch; by then the winner's row is visible.
        when(repository.findByTenantIdAndProviderAndStreamId(TENANT, VoiceProvider.TWILIO, "MZ-race"))
                .thenReturn(Optional.empty())
                .thenReturn(Optional.of(winner));

        TelephonyStreamLifecycle result = service.started(
                TENANT, "CA-race", VoiceProvider.TWILIO, "MZ-race", START, "race-event");

        assertThat(result).isSameAs(winner);
        assertThat(result.getCallbackCount()).isEqualTo(2);
    }

    /** The L2 regression test: {@code providerCallback} had zero coverage even though it's the
     * "trust the stream, not a client-supplied tenant id" entry point future inbound-webhook
     * controllers are meant to use. */
    @Test
    void providerCallbackResolvesTheRealTenantFromTheKnownStreamRatherThanTrustingTheCaller() {
        TelephonyStreamLifecycle known = new TelephonyStreamLifecycle(
                TENANT, "CA-known", VoiceProvider.EXOTEL, "stream-known", StreamLifecycleStatus.STARTED,
                START, null, null, "first-event");
        when(repository.findByProviderAndStreamId(VoiceProvider.EXOTEL, "stream-known"))
                .thenReturn(Optional.of(known));
        when(repository.findByTenantIdAndProviderEventId(TENANT, "second-event"))
                .thenReturn(Optional.empty());
        when(repository.findByTenantIdAndProviderAndStreamId(TENANT, VoiceProvider.EXOTEL, "stream-known"))
                .thenReturn(Optional.of(known));

        RecordStreamLifecycleCallbackRequest request = new RecordStreamLifecycleCallbackRequest(
                VoiceProvider.EXOTEL, StreamLifecycleStatus.STOPPED, "CA-known", "stream-known",
                1_000L, "closed", START.plusSeconds(1), "second-event");

        TelephonyStreamLifecycle result = service.providerCallback(request);

        assertThat(result.getTenantId()).isEqualTo(TENANT);
        assertThat(result.getStatus()).isEqualTo(StreamLifecycleStatus.STOPPED);
    }

    @Test
    void providerCallbackForAnUnknownStreamFailsRatherThanGuessingATenant() {
        when(repository.findByProviderAndStreamId(VoiceProvider.EXOTEL, "unknown-stream"))
                .thenReturn(Optional.empty());
        when(repository.findTopByProviderAndSessionIdOrderByUpdatedAtDesc(VoiceProvider.EXOTEL, "CA-unknown"))
                .thenReturn(Optional.empty());

        RecordStreamLifecycleCallbackRequest request = new RecordStreamLifecycleCallbackRequest(
                VoiceProvider.EXOTEL, StreamLifecycleStatus.STOPPED, "CA-unknown", "unknown-stream",
                null, null, START, "some-event");

        org.assertj.core.api.Assertions.assertThatThrownBy(() -> service.providerCallback(request))
                .isInstanceOf(IllegalArgumentException.class);
    }

    /** The L3 regression test: {@code applyCallback}'s return value must actually gate publishing —
     * a terminal stream asked to move to a *different* status must not publish (the callback was
     * rejected), and a same-status resend on a non-terminal stream must not publish either (nothing
     * actually changed), even though {@code applyCallback} "applies" it (bumping callbackCount). */
    @Test
    void aRejectedCallbackOnATerminalStreamDoesNotPublish() {
        when(repository.findByTenantIdAndProviderEventId(TENANT, "terminal-event"))
                .thenReturn(Optional.empty());
        TelephonyStreamLifecycle terminal = new TelephonyStreamLifecycle(
                TENANT, "CA-term", VoiceProvider.TWILIO, "MZ-term", StreamLifecycleStatus.FAILED,
                START, 500L, "already failed", "first-event");
        when(repository.findByTenantIdAndProviderAndStreamId(TENANT, VoiceProvider.TWILIO, "MZ-term"))
                .thenReturn(Optional.of(terminal));

        TelephonyStreamLifecycle result = service.stopped(
                TENANT, "CA-term", VoiceProvider.TWILIO, "MZ-term", 900L, "late stop",
                START.plusSeconds(5), "terminal-event");

        assertThat(result.getStatus()).isEqualTo(StreamLifecycleStatus.FAILED);
        verify(eventPublisher, org.mockito.Mockito.never()).publish(any(DomainEvent.class));
    }

    @Test
    void aSameStatusResendUpdatesMetadataButDoesNotRepublish() {
        when(repository.findByTenantIdAndProviderEventId(TENANT, "resend-event"))
                .thenReturn(Optional.empty());
        TelephonyStreamLifecycle inProgress = new TelephonyStreamLifecycle(
                TENANT, "CA-resend", VoiceProvider.TWILIO, "MZ-resend", StreamLifecycleStatus.STARTED,
                START, null, null, "first-event");
        when(repository.findByTenantIdAndProviderAndStreamId(TENANT, VoiceProvider.TWILIO, "MZ-resend"))
                .thenReturn(Optional.of(inProgress));

        TelephonyStreamLifecycle result = service.started(
                TENANT, "CA-resend", VoiceProvider.TWILIO, "MZ-resend", START.plusSeconds(1), "resend-event");

        assertThat(result.getCallbackCount()).isEqualTo(2);
        verify(eventPublisher, org.mockito.Mockito.never()).publish(any(DomainEvent.class));
    }
}

package com.holos.telephony.stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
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
        service = new TelephonyStreamLifecycleService(repository, eventPublisher);
        when(repository.save(any(TelephonyStreamLifecycle.class)))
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
}

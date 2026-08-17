package com.holos.events;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anySet;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.holos.config.ClickHouseRelayProperties;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.Pageable;

class ClickHouseOutboxRelayTest {

    @Test
    void syncsAClaimedBatchAndMarksEverySyncedRow() {
        OutboxEventRepository repository = mock(OutboxEventRepository.class);
        ClickHouseSinkClient sinkClient = mock(ClickHouseSinkClient.class);
        ClickHouseRelayProperties properties = new ClickHouseRelayProperties();
        OutboxEvent event = new OutboxEvent(
                "CallCompleted", "call-1", "acme-bank", Instant.now(), "{\"durationSeconds\":\"42\"}"
        );

        when(repository.lockBatchUnsyncedToClickHouse(anySet(), any(Pageable.class)))
                .thenReturn(List.of(event));

        new ClickHouseOutboxRelay(repository, sinkClient, properties).syncPendingEvents();

        assertThat(event.getClickhouseSyncedAt()).isNotNull();
        verify(sinkClient).insert(List.of(CallEventRow.from(event)));
        verify(repository).saveAll(List.of(event));
    }

    @Test
    void leavesTheBatchUnsyncedWhenTheSinkThrows() {
        OutboxEventRepository repository = mock(OutboxEventRepository.class);
        ClickHouseSinkClient sinkClient = mock(ClickHouseSinkClient.class);
        ClickHouseRelayProperties properties = new ClickHouseRelayProperties();
        OutboxEvent event = new OutboxEvent(
                "CallCompleted", "call-1", "acme-bank", Instant.now(), "{}"
        );

        when(repository.lockBatchUnsyncedToClickHouse(anySet(), any(Pageable.class)))
                .thenReturn(List.of(event));
        doThrow(new ClickHouseSinkException("ClickHouse unreachable")).when(sinkClient).insert(any());

        new ClickHouseOutboxRelay(repository, sinkClient, properties).syncPendingEvents();

        assertThat(event.getClickhouseSyncedAt()).isNull();
        verify(repository, never()).saveAll(any());
    }

    @Test
    void anEmptyBatchNeverCallsTheSinkClient() {
        OutboxEventRepository repository = mock(OutboxEventRepository.class);
        ClickHouseSinkClient sinkClient = mock(ClickHouseSinkClient.class);
        ClickHouseRelayProperties properties = new ClickHouseRelayProperties();

        when(repository.lockBatchUnsyncedToClickHouse(anySet(), any(Pageable.class))).thenReturn(List.of());

        new ClickHouseOutboxRelay(repository, sinkClient, properties).syncPendingEvents();

        verify(sinkClient, never()).insert(any());
    }
}

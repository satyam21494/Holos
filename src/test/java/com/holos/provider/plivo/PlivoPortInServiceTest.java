package com.holos.provider.plivo;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.List;
import org.junit.jupiter.api.Test;

class PlivoPortInServiceTest {
    @Test
    void createsAReadyForSubmissionOrderWithoutPersistingThePin() {
        PlivoPortInOrderRepository repository = mock(PlivoPortInOrderRepository.class);
        when(repository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));
        PlivoPortInOrder order = new PlivoPortInService(repository).create("tenant-1", new CreatePlivoPortInRequest(
                "US", List.of("+14155550100"), "s3://loa/loa.pdf", "s3://invoice/invoice.pdf", "carrier-ref", "1234", null));
        assertThat(order.getStatus()).isEqualTo(PlivoPortInStatus.READY_FOR_SUBMISSION);
        assertThat(order.isPinPresent()).isTrue();
        assertThat(order.getNumbersCsv()).isEqualTo("+14155550100");
    }
}

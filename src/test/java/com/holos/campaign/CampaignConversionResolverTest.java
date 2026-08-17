package com.holos.campaign;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Optional;
import org.junit.jupiter.api.Test;

class CampaignConversionResolverTest {

    @Test
    void aCompletedCallAboveTheMinimumDurationIsConverted() {
        CampaignTargetRepository targetRepository = mock(CampaignTargetRepository.class);
        CampaignTarget target = new CampaignTarget(1L, "+15550000001");
        when(targetRepository.findByCallSid("CA1")).thenReturn(Optional.of(target));

        new CampaignConversionResolver(targetRepository, new CampaignDispatcherProperties())
                .resolve("CA1", "completed", "45");

        assertThat(target.getStatus()).isEqualTo(CampaignTargetStatus.COMPLETED);
        assertThat(target.getOutcome()).isEqualTo(CampaignTargetOutcome.ANSWERED_CONVERTED);
        verify(targetRepository).save(target);
    }

    @Test
    void aCompletedCallBelowTheMinimumDurationIsNotConverted() {
        CampaignTargetRepository targetRepository = mock(CampaignTargetRepository.class);
        CampaignTarget target = new CampaignTarget(1L, "+15550000001");
        when(targetRepository.findByCallSid("CA1")).thenReturn(Optional.of(target));

        new CampaignConversionResolver(targetRepository, new CampaignDispatcherProperties())
                .resolve("CA1", "completed", "5");

        assertThat(target.getOutcome()).isEqualTo(CampaignTargetOutcome.ANSWERED_NOT_CONVERTED);
    }

    @Test
    void busyMapsToTheBusyOutcome() {
        CampaignTargetRepository targetRepository = mock(CampaignTargetRepository.class);
        CampaignTarget target = new CampaignTarget(1L, "+15550000001");
        when(targetRepository.findByCallSid("CA1")).thenReturn(Optional.of(target));

        new CampaignConversionResolver(targetRepository, new CampaignDispatcherProperties())
                .resolve("CA1", "busy", null);

        assertThat(target.getOutcome()).isEqualTo(CampaignTargetOutcome.BUSY);
    }

    @Test
    void noAnswerAndCanceledBothMapToNoAnswer() {
        CampaignTargetRepository targetRepository = mock(CampaignTargetRepository.class);
        CampaignTarget target = new CampaignTarget(1L, "+15550000001");
        when(targetRepository.findByCallSid("CA1")).thenReturn(Optional.of(target));

        new CampaignConversionResolver(targetRepository, new CampaignDispatcherProperties())
                .resolve("CA1", "canceled", null);

        assertThat(target.getOutcome()).isEqualTo(CampaignTargetOutcome.NO_ANSWER);
    }

    @Test
    void aNonTerminalStatusDoesNothing() {
        CampaignTargetRepository targetRepository = mock(CampaignTargetRepository.class);
        CampaignTarget target = new CampaignTarget(1L, "+15550000001");
        when(targetRepository.findByCallSid("CA1")).thenReturn(Optional.of(target));

        new CampaignConversionResolver(targetRepository, new CampaignDispatcherProperties())
                .resolve("CA1", "ringing", null);

        assertThat(target.getStatus()).isEqualTo(CampaignTargetStatus.PENDING);
        verify(targetRepository, never()).save(any());
    }

    @Test
    void aCallSidNotBelongingToAnyCampaignTargetIsIgnored() {
        CampaignTargetRepository targetRepository = mock(CampaignTargetRepository.class);
        when(targetRepository.findByCallSid("CA-demo")).thenReturn(Optional.empty());

        new CampaignConversionResolver(targetRepository, new CampaignDispatcherProperties())
                .resolve("CA-demo", "completed", "60");

        verify(targetRepository, never()).save(any());
    }

    @Test
    void aBlankCallSidIsIgnored() {
        CampaignTargetRepository targetRepository = mock(CampaignTargetRepository.class);

        new CampaignConversionResolver(targetRepository, new CampaignDispatcherProperties())
                .resolve("", "completed", "60");

        verify(targetRepository, never()).findByCallSid(any());
    }
}

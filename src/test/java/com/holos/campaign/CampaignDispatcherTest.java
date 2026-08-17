package com.holos.campaign;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.holos.config.AgentProperties;
import com.holos.voice.TwilioOutboundCallClient;
import com.holos.voice.TwilioOutboundCallCommand;
import com.holos.voice.TwilioOutboundCallResult;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.data.domain.Pageable;

class CampaignDispatcherTest {

    @Test
    void dialsPendingTargetsUpToTheCampaignsRemainingHeadroomAndMarksThemCalling() {
        CampaignRepository campaignRepository = mock(CampaignRepository.class);
        CampaignTargetRepository targetRepository = mock(CampaignTargetRepository.class);
        TwilioOutboundCallClient client = mock(TwilioOutboundCallClient.class);

        Campaign campaign = new Campaign("acme-bank", "spring-promo", 2);
        setId(campaign, 1L);
        when(campaignRepository.findByStatus(CampaignStatus.RUNNING)).thenReturn(List.of(campaign));
        when(targetRepository.countByCampaignIdAndStatus(1L, CampaignTargetStatus.CALLING)).thenReturn(0L);

        CampaignTarget target1 = new CampaignTarget(1L, "+15550000001");
        CampaignTarget target2 = new CampaignTarget(1L, "+15550000002");
        when(targetRepository.lockPendingBatch(org.mockito.ArgumentMatchers.eq(1L), any(Pageable.class)))
                .thenReturn(List.of(target1, target2));
        when(client.createCall(any())).thenReturn(new TwilioOutboundCallResult("CA-new", "queued"));

        CampaignDispatcher dispatcher = new CampaignDispatcher(
                campaignRepository, targetRepository, client, properties(), dispatcherProperties());

        dispatcher.dispatchPendingCalls();

        assertThat(target1.getStatus()).isEqualTo(CampaignTargetStatus.CALLING);
        assertThat(target1.getCallSid()).isEqualTo("CA-new");
        verify(client, times(2)).createCall(any());
        verify(targetRepository, times(2)).save(any());
    }

    @Test
    void marksATargetFailedWhenTheOutboundCallThrows() {
        CampaignRepository campaignRepository = mock(CampaignRepository.class);
        CampaignTargetRepository targetRepository = mock(CampaignTargetRepository.class);
        TwilioOutboundCallClient client = mock(TwilioOutboundCallClient.class);

        Campaign campaign = new Campaign("acme-bank", "spring-promo", 5);
        setId(campaign, 1L);
        when(campaignRepository.findByStatus(CampaignStatus.RUNNING)).thenReturn(List.of(campaign));
        when(targetRepository.countByCampaignIdAndStatus(1L, CampaignTargetStatus.CALLING)).thenReturn(0L);

        CampaignTarget target = new CampaignTarget(1L, "+15550000001");
        when(targetRepository.lockPendingBatch(org.mockito.ArgumentMatchers.eq(1L), any(Pageable.class)))
                .thenReturn(List.of(target));
        when(client.createCall(any())).thenThrow(new IllegalStateException("carrier declined"));

        CampaignDispatcher dispatcher = new CampaignDispatcher(
                campaignRepository, targetRepository, client, properties(), dispatcherProperties());

        dispatcher.dispatchPendingCalls();

        assertThat(target.getStatus()).isEqualTo(CampaignTargetStatus.FAILED);
        assertThat(target.getOutcome()).isEqualTo(CampaignTargetOutcome.FAILED);
        assertThat(target.getAttemptCount()).isEqualTo(1);
    }

    @Test
    void skipsACampaignThatAlreadyHasNoConcurrencyHeadroom() {
        CampaignRepository campaignRepository = mock(CampaignRepository.class);
        CampaignTargetRepository targetRepository = mock(CampaignTargetRepository.class);
        TwilioOutboundCallClient client = mock(TwilioOutboundCallClient.class);

        Campaign campaign = new Campaign("acme-bank", "spring-promo", 2);
        setId(campaign, 1L);
        when(campaignRepository.findByStatus(CampaignStatus.RUNNING)).thenReturn(List.of(campaign));
        when(targetRepository.countByCampaignIdAndStatus(1L, CampaignTargetStatus.CALLING)).thenReturn(2L);

        CampaignDispatcher dispatcher = new CampaignDispatcher(
                campaignRepository, targetRepository, client, properties(), dispatcherProperties());

        dispatcher.dispatchPendingCalls();

        verify(targetRepository, never()).lockPendingBatch(any(), any());
        verify(client, never()).createCall(any());
    }

    @Test
    void completesACampaignWithNothingLeftPendingOrCalling() {
        CampaignRepository campaignRepository = mock(CampaignRepository.class);
        CampaignTargetRepository targetRepository = mock(CampaignTargetRepository.class);
        TwilioOutboundCallClient client = mock(TwilioOutboundCallClient.class);

        Campaign campaign = new Campaign("acme-bank", "spring-promo", 5);
        setId(campaign, 1L);
        when(campaignRepository.findByStatus(CampaignStatus.RUNNING)).thenReturn(List.of(campaign));
        when(targetRepository.countByCampaignIdAndStatus(1L, CampaignTargetStatus.CALLING)).thenReturn(0L);
        when(targetRepository.lockPendingBatch(org.mockito.ArgumentMatchers.eq(1L), any(Pageable.class)))
                .thenReturn(List.of());

        CampaignDispatcher dispatcher = new CampaignDispatcher(
                campaignRepository, targetRepository, client, properties(), dispatcherProperties());

        dispatcher.dispatchPendingCalls();

        assertThat(campaign.getStatus()).isEqualTo(CampaignStatus.COMPLETED);
        verify(campaignRepository).save(campaign);
    }

    @Test
    void reusesTheSameInboundAndStatusCallbackUrlsTheDemoCallFlowUses() {
        CampaignRepository campaignRepository = mock(CampaignRepository.class);
        CampaignTargetRepository targetRepository = mock(CampaignTargetRepository.class);
        TwilioOutboundCallClient client = mock(TwilioOutboundCallClient.class);

        Campaign campaign = new Campaign("acme-bank", "spring-promo", 1);
        setId(campaign, 1L);
        when(campaignRepository.findByStatus(CampaignStatus.RUNNING)).thenReturn(List.of(campaign));
        when(targetRepository.countByCampaignIdAndStatus(1L, CampaignTargetStatus.CALLING)).thenReturn(0L);
        CampaignTarget target = new CampaignTarget(1L, "+15550000001");
        when(targetRepository.lockPendingBatch(org.mockito.ArgumentMatchers.eq(1L), any(Pageable.class)))
                .thenReturn(List.of(target));
        when(client.createCall(any())).thenReturn(new TwilioOutboundCallResult("CA-new", "queued"));

        CampaignDispatcher dispatcher = new CampaignDispatcher(
                campaignRepository, targetRepository, client, properties(), dispatcherProperties());

        dispatcher.dispatchPendingCalls();

        ArgumentCaptor<TwilioOutboundCallCommand> captor = ArgumentCaptor.forClass(TwilioOutboundCallCommand.class);
        verify(client).createCall(captor.capture());
        assertThat(captor.getValue().webhookUrl()).isEqualTo("https://demo.example.com/voice/twilio/inbound");
        assertThat(captor.getValue().statusCallbackUrl()).isEqualTo("https://demo.example.com/voice/twilio/status");
        assertThat(captor.getValue().toNumber()).isEqualTo("+15550000001");
    }

    private AgentProperties properties() {
        AgentProperties properties = new AgentProperties();
        properties.setPublicBaseUrl("https://demo.example.com");
        AgentProperties.Twilio twilio = properties.getVoice().getTwilio();
        twilio.setAccountSid("AC123");
        twilio.setAuthToken("secret-token");
        twilio.setFromNumber("+15550001111");
        return properties;
    }

    private CampaignDispatcherProperties dispatcherProperties() {
        return new CampaignDispatcherProperties();
    }

    private void setId(Campaign campaign, Long id) {
        try {
            var field = Campaign.class.getDeclaredField("id");
            field.setAccessible(true);
            field.set(campaign, id);
        } catch (ReflectiveOperationException e) {
            throw new RuntimeException(e);
        }
    }
}

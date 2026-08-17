package com.holos.campaign;

import com.holos.config.AgentProperties;
import com.holos.voice.TwilioOutboundCallClient;
import com.holos.voice.TwilioOutboundCallCommand;
import com.holos.voice.TwilioOutboundCallResult;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Concurrency management for batch calling: for every {@link CampaignStatus#RUNNING} campaign,
 * claims up to that campaign's own remaining concurrency headroom
 * ({@code maxConcurrentCalls - currently CALLING targets}) from the dial queue and places real
 * outbound calls through the existing {@link TwilioOutboundCallClient} — the same client and the
 * same webhook shape {@code TwilioDemoCallService} already uses, so an answered campaign call flows
 * into the real conversation engine exactly like a demo call or an inbound call does, not a
 * separate, parallel call-handling path.
 *
 * <p>Disabled by default, the same reasoning as {@code NumberProvisioningController}: this places
 * real outbound calls the moment it runs, a real cost-incurring action against a live provider
 * account, not something that should be one misconfigured environment variable away from running.
 */
@Component
@ConditionalOnProperty(prefix = "agent.campaign-dispatcher", name = "enabled", havingValue = "true")
public class CampaignDispatcher {

    private static final Logger log = LoggerFactory.getLogger(CampaignDispatcher.class);

    private final CampaignRepository campaignRepository;
    private final CampaignTargetRepository targetRepository;
    private final TwilioOutboundCallClient outboundCallClient;
    private final AgentProperties properties;
    private final CampaignDispatcherProperties dispatcherProperties;

    public CampaignDispatcher(
            CampaignRepository campaignRepository,
            CampaignTargetRepository targetRepository,
            TwilioOutboundCallClient outboundCallClient,
            AgentProperties properties,
            CampaignDispatcherProperties dispatcherProperties
    ) {
        this.campaignRepository = campaignRepository;
        this.targetRepository = targetRepository;
        this.outboundCallClient = outboundCallClient;
        this.properties = properties;
        this.dispatcherProperties = dispatcherProperties;
    }

    @Scheduled(fixedDelayString = "${agent.campaign-dispatcher.fixed-delay}")
    @Transactional
    public void dispatchPendingCalls() {
        for (Campaign campaign : campaignRepository.findByStatus(CampaignStatus.RUNNING)) {
            dispatchFor(campaign);
        }
    }

    private void dispatchFor(Campaign campaign) {
        long inFlight = targetRepository.countByCampaignIdAndStatus(campaign.getId(), CampaignTargetStatus.CALLING);
        int headroom = campaign.getMaxConcurrentCalls() - (int) inFlight;
        if (headroom <= 0) {
            return;
        }

        int claimSize = Math.min(headroom, dispatcherProperties.getClaimBatchSize());
        Pageable page = PageRequest.of(0, claimSize);
        List<CampaignTarget> claimed = targetRepository.lockPendingBatch(campaign.getId(), page);
        if (claimed.isEmpty()) {
            maybeComplete(campaign);
            return;
        }

        AgentProperties.Twilio twilio = properties.getVoice().getTwilio();
        String inboundUrl = properties.getPublicBaseUrl() + twilio.getInboundPath();
        String statusCallbackUrl = properties.getPublicBaseUrl() + twilio.getStatusCallbackPath();

        for (CampaignTarget target : claimed) {
            try {
                TwilioOutboundCallResult result = outboundCallClient.createCall(new TwilioOutboundCallCommand(
                        twilio.getAccountSid(), twilio.getAuthToken(), twilio.getFromNumber(),
                        target.getPhoneNumber(), inboundUrl, statusCallbackUrl));
                target.markCalling(result.callSid());
            } catch (RuntimeException exception) {
                log.warn("Failed to dial campaign target {} for campaign {}: {}",
                        target.getPhoneNumber(), campaign.getId(), exception.getMessage());
                target.markDialFailed();
            }
            targetRepository.save(target);
        }
    }

    /** A campaign with nothing left PENDING and nothing still CALLING has finished dialing — marks
     * it COMPLETED so the dispatcher stops scanning it every poll. Does not depend on every
     * target's final outcome having arrived yet; the status webhook still resolves those
     * independently once Twilio reports them. */
    private void maybeComplete(Campaign campaign) {
        long stillCalling = targetRepository.countByCampaignIdAndStatus(campaign.getId(), CampaignTargetStatus.CALLING);
        if (stillCalling == 0) {
            campaign.complete();
            campaignRepository.save(campaign);
        }
    }
}

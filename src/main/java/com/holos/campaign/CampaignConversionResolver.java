package com.holos.campaign;

import java.util.Optional;
import org.springframework.stereotype.Component;

/**
 * Resolves a {@link CampaignTarget} once Twilio's status webhook reports a terminal call state.
 * "Converted" is a judgment this codebase makes, not a field Twilio reports: a completed call is
 * only counted as {@link CampaignTargetOutcome#ANSWERED_CONVERTED} once its duration clears
 * {@link CampaignDispatcherProperties#getConvertedMinDurationSeconds()} — the working assumption
 * being that a call answered and hung up in a few seconds was not a real engagement.
 */
@Component
public class CampaignConversionResolver {

    private final CampaignTargetRepository targetRepository;
    private final CampaignDispatcherProperties dispatcherProperties;

    public CampaignConversionResolver(
            CampaignTargetRepository targetRepository,
            CampaignDispatcherProperties dispatcherProperties
    ) {
        this.targetRepository = targetRepository;
        this.dispatcherProperties = dispatcherProperties;
    }

    /** No-op for CallSids that don't belong to a campaign target (a demo call or a direct
     * inbound call, for instance) and for non-terminal statuses (queued, ringing, in-progress) —
     * only a call Twilio considers finished can be resolved to a final outcome. */
    public void resolve(String callSid, String callStatus, String callDurationSeconds) {
        if (callSid == null || callSid.isBlank()) {
            return;
        }
        Optional<CampaignTarget> maybeTarget = targetRepository.findByCallSid(callSid);
        if (maybeTarget.isEmpty()) {
            return;
        }
        CampaignTargetOutcome outcome = outcomeFor(callStatus, callDurationSeconds);
        if (outcome == null) {
            return;
        }
        CampaignTarget target = maybeTarget.get();
        target.resolve(outcome);
        targetRepository.save(target);
    }

    private CampaignTargetOutcome outcomeFor(String callStatus, String callDurationSeconds) {
        if (callStatus == null) {
            return null;
        }
        return switch (callStatus.toLowerCase(java.util.Locale.ROOT)) {
            case "completed" -> durationSeconds(callDurationSeconds) >= dispatcherProperties.getConvertedMinDurationSeconds()
                    ? CampaignTargetOutcome.ANSWERED_CONVERTED
                    : CampaignTargetOutcome.ANSWERED_NOT_CONVERTED;
            case "busy" -> CampaignTargetOutcome.BUSY;
            case "no-answer", "canceled" -> CampaignTargetOutcome.NO_ANSWER;
            case "failed" -> CampaignTargetOutcome.FAILED;
            default -> null;
        };
    }

    private long durationSeconds(String callDurationSeconds) {
        if (callDurationSeconds == null || callDurationSeconds.isBlank()) {
            return 0;
        }
        try {
            return Long.parseLong(callDurationSeconds.trim());
        } catch (NumberFormatException exception) {
            return 0;
        }
    }
}

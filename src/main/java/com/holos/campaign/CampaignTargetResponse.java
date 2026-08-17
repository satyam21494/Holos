package com.holos.campaign;

public record CampaignTargetResponse(
        Long id,
        String phoneNumber,
        CampaignTargetStatus status,
        String callSid,
        CampaignTargetOutcome outcome,
        int attemptCount
) {

    public static CampaignTargetResponse from(CampaignTarget target) {
        return new CampaignTargetResponse(
                target.getId(),
                target.getPhoneNumber(),
                target.getStatus(),
                target.getCallSid(),
                target.getOutcome(),
                target.getAttemptCount()
        );
    }
}
